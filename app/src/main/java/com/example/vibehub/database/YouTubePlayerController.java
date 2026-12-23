package com.example.vibehub.database;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Pengontrol pemutar YouTube berbasis WebView untuk Mode Barista & Pengunjung.
 * - Mode utama: YouTube IFrame Player API.
 * - Fallback otomatis: jika video diblokir embed (kode 101 / 150 / 152 / 153),
 *   otomatis beralih ke halaman m.youtube.com/watch?v=<id> dan mengontrol elemen HTML5 <video>.
 */
public class YouTubePlayerController {

    public interface Listener {
        void onPlayingStateChanged(boolean isPlaying);
        void onProgress(int currentSec, int durationSec);
        void onEnded();
        void onError(int errorCode);
    }

    private final WebView webView;
    private final Listener listener;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private boolean isReady = false;
    private boolean isPlaying = false;
    private boolean isMuted = false;
    private boolean isDestroyed = false;

    // Mode fallback halaman watch m.youtube.com saat embed diblokir label/YouTube
    private boolean isWatchFallbackMode = false;
    private boolean watchAutoPlay = false;
    private int watchStartSeconds = 0;

    @Nullable
    private String currentVideoId = null;
    @Nullable
    private String pendingVideoId = null;
    private int pendingStartSeconds = 0;
    private boolean pendingAutoPlay = false;

    @SuppressLint("SetJavaScriptEnabled")
    public YouTubePlayerController(@NonNull WebView webView, @NonNull Listener listener) {
        this.webView = webView;
        this.listener = listener;
        setupWebView();
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void setupWebView() {
        webView.setVisibility(View.VISIBLE);
        webView.setBackgroundColor(Color.TRANSPARENT);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setUserAgentString(
                "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
        );

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                if (!isDestroyed && isWatchFallbackMode && url != null && url.contains("youtube.com/watch")) {
                    injectWatchPageBridge(watchStartSeconds, watchAutoPlay, isMuted);
                }
            }
        });
        webView.setWebChromeClient(new WebChromeClient());
        webView.addJavascriptInterface(new Bridge(), "AndroidYT");

        loadIFramePlayerShell();
    }

    private void loadIFramePlayerShell() {
        Context ctx = webView.getContext();
        String origin = "https://" + ctx.getPackageName();
        String baseUrl = origin + "/";
        isWatchFallbackMode = false;
        isReady = false;

        String html = "<!DOCTYPE html><html><head>"
                + "<meta name='viewport' content='width=device-width, initial-scale=1.0'>"
                + "<meta name='referrer' content='strict-origin-when-cross-origin' />"
                + "<style>html,body,#player{margin:0;padding:0;width:100%;height:100%;background:#000;overflow:hidden;}</style>"
                + "</head><body>"
                + "<div id='player'></div>"
                + "<script src='https://www.youtube.com/iframe_api'></script>"
                + "<script>"
                + "var player, timer;"
                + "function onYouTubeIframeAPIReady() {"
                + "  player = new YT.Player('player', {"
                + "    height: '100%', width: '100%',"
                + "    host: 'https://www.youtube.com',"
                + "    playerVars: {"
                + "      autoplay: 0, controls: 0, playsinline: 1, rel: 0, fs: 0,"
                + "      iv_load_policy: 3, enablejsapi: 1, origin: '" + origin + "'"
                + "    },"
                + "    events: {"
                + "      onReady: function(e) {"
                + "        try {"
                + "          var ifr = e.target.getIframe();"
                + "          if (ifr) {"
                + "            ifr.setAttribute('allow', 'autoplay; encrypted-media; picture-in-picture');"
                + "            ifr.setAttribute('referrerpolicy', 'strict-origin-when-cross-origin');"
                + "          }"
                + "        } catch (err) {}"
                + "        AndroidYT.onReady();"
                + "      },"
                + "      onStateChange: function(e) {"
                + "        AndroidYT.onStateChange(e.data);"
                + "        if (e.data === 1) startTimer(); else stopTimer();"
                + "      },"
                + "      onError: function(e) { AndroidYT.onError(e.data); }"
                + "    }"
                + "  });"
                + "}"
                + "function startTimer() {"
                + "  stopTimer();"
                + "  timer = setInterval(function() {"
                + "    if (player && player.getCurrentTime) {"
                + "      AndroidYT.onProgress(Math.floor(player.getCurrentTime() || 0), Math.floor(player.getDuration() || 0));"
                + "    }"
                + "  }, 1000);"
                + "}"
                + "function stopTimer() { if (timer) { clearInterval(timer); timer = null; } }"
                + "function loadTrack(id, startSec, shouldPlay, muted) {"
                + "  if (!player) return;"
                + "  if (muted && player.mute) player.mute(); else if (!muted && player.unMute) player.unMute();"
                + "  if (shouldPlay && player.loadVideoById) {"
                + "    player.loadVideoById({ videoId: id, startSeconds: startSec || 0 });"
                + "  } else if (player.cueVideoById) {"
                + "    player.cueVideoById({ videoId: id, startSeconds: startSec || 0 });"
                + "  }"
                + "}"
                + "function playTrack() { if (player && player.playVideo) { player.playVideo(); } }"
                + "function pauseTrack() { if (player && player.pauseVideo) { player.pauseVideo(); } }"
                + "function stopTrack() { stopTimer(); if (player && player.stopVideo) { player.stopVideo(); } }"
                + "function seekTrack(sec) { if (player && player.seekTo) { player.seekTo(sec, true); } }"
                + "function setMuted(m) { if (!player) return; if (m && player.mute) player.mute(); else if (!m && player.unMute) player.unMute(); }"
                + "</script></body></html>";

        webView.loadDataWithBaseURL(baseUrl, html, "text/html", "UTF-8", null);
    }

    private void switchToWatchFallback(@NonNull String videoId, int startSec, boolean autoPlay) {
        if (isDestroyed) return;
        isWatchFallbackMode = true;
        isReady = false;
        currentVideoId = videoId;
        watchStartSeconds = Math.max(0, startSec);
        watchAutoPlay = autoPlay;
        String url = "https://m.youtube.com/watch?v=" + videoId + "&t=" + watchStartSeconds + "s";
        webView.loadUrl(url);
    }

    private void injectWatchPageBridge(int startSec, boolean shouldPlay, boolean muted) {
        String js = "(function(){"
                + "if (window.__vhHooked) return;"
                + "window.__vhHooked = true;"
                + "window.__vhDesiredPlay = " + shouldPlay + ";"
                + "window.__vhMuted = " + muted + ";"
                + "window.__vhStartSec = " + startSec + ";"
                + "window.__vhSeekApplied = false;"
                + "window.__vhEndedFired = false;"
                + "function getVideo(){ return document.querySelector('video'); }"
                + "window.__vhPlay = function(){"
                + "  window.__vhDesiredPlay = true;"
                + "  var v = getVideo();"
                + "  if (v) { v.muted = window.__vhMuted; v.play().catch(function(){}); }"
                + "};"
                + "window.__vhPause = function(){"
                + "  window.__vhDesiredPlay = false;"
                + "  var v = getVideo();"
                + "  if (v) { v.pause(); }"
                + "};"
                + "window.__vhStop = function(){"
                + "  window.__vhDesiredPlay = false;"
                + "  var v = getVideo();"
                + "  if (v) { v.pause(); v.currentTime = 0; }"
                + "};"
                + "window.__vhSeek = function(sec){"
                + "  var v = getVideo();"
                + "  if (v) { v.currentTime = sec; }"
                + "};"
                + "window.__vhSetMute = function(m){"
                + "  window.__vhMuted = m;"
                + "  var v = getVideo();"
                + "  if (v) { v.muted = m; }"
                + "};"
                + "var tries = 0;"
                + "var poll = setInterval(function(){"
                + "  tries++;"
                + "  var v = getVideo();"
                + "  if (!v) { if (tries > 40) clearInterval(poll); return; }"
                + "  clearInterval(poll);"
                + "  v.muted = window.__vhMuted;"
                + "  if (window.__vhStartSec > 0 && !window.__vhSeekApplied) {"
                + "    window.__vhSeekApplied = true;"
                + "    try { v.currentTime = window.__vhStartSec; } catch(e) {}"
                + "  }"
                + "  v.addEventListener('play', function(){ window.__vhEndedFired = false; AndroidYT.onStateChange(1); });"
                + "  v.addEventListener('pause', function(){ if (!v.ended) AndroidYT.onStateChange(2); });"
                + "  v.addEventListener('ended', function(){"
                + "    if (!window.__vhEndedFired) { window.__vhEndedFired = true; AndroidYT.onStateChange(0); }"
                + "  });"
                + "  setInterval(function(){"
                + "    var curV = getVideo();"
                + "    if (curV && !curV.paused && !curV.ended) {"
                + "      var dur = isFinite(curV.duration) ? Math.floor(curV.duration) : 0;"
                + "      AndroidYT.onProgress(Math.floor(curV.currentTime || 0), dur);"
                + "    }"
                + "  }, 1000);"
                + "  if (window.__vhDesiredPlay) {"
                + "    v.play().catch(function(){"
                + "      var btn = document.querySelector('.ytp-large-play-button, button[aria-label=\"Play\"]');"
                + "      if (btn) btn.click();"
                + "    });"
                + "  } else {"
                + "    v.pause();"
                + "  }"
                + "}, 350);"
                + "})();";
        evalJs(js);
    }

    public void loadVideo(@NonNull String videoId, int startSeconds, boolean autoPlay) {
        if (isDestroyed) return;
        String safeId = sanitizeId(videoId);
        currentVideoId = safeId;
        int safeStart = Math.max(0, startSeconds);
        pendingStartSeconds = safeStart;
        pendingAutoPlay = autoPlay;

        if (isWatchFallbackMode) {
            switchToWatchFallback(safeId, safeStart, autoPlay);
            return;
        }

        if (isReady) {
            pendingVideoId = null;
            evalJs("loadTrack('" + safeId + "', " + safeStart + ", " + autoPlay + ", " + isMuted + ");");
            if (!autoPlay) {
                isPlaying = false;
            }
        } else {
            pendingVideoId = safeId;
        }
    }

    public void play() {
        if (isDestroyed) return;
        if (isWatchFallbackMode) {
            watchAutoPlay = true;
            evalJs("if(window.__vhSetMute) window.__vhSetMute(" + isMuted + "); if(window.__vhPlay) window.__vhPlay();");
            return;
        }
        if (isReady) {
            evalJs("setMuted(" + isMuted + "); playTrack();");
        } else if (pendingVideoId != null) {
            pendingAutoPlay = true;
        }
    }

    public void pause() {
        if (isDestroyed) return;
        isPlaying = false;
        if (isWatchFallbackMode) {
            watchAutoPlay = false;
            evalJs("if(window.__vhPause) window.__vhPause();");
            return;
        }
        if (isReady) {
            evalJs("pauseTrack();");
        } else {
            pendingAutoPlay = false;
        }
    }

    public void stop() {
        if (isDestroyed) return;
        isPlaying = false;
        currentVideoId = null;
        pendingVideoId = null;
        pendingAutoPlay = false;
        watchAutoPlay = false;
        if (isWatchFallbackMode) {
            evalJs("if(window.__vhStop) window.__vhStop();");
            return;
        }
        if (isReady) {
            evalJs("stopTrack();");
        }
    }

    public void seekTo(int seconds) {
        if (isDestroyed) return;
        int safeSec = Math.max(0, seconds);
        if (isWatchFallbackMode) {
            watchStartSeconds = safeSec;
            evalJs("if(window.__vhSeek) window.__vhSeek(" + safeSec + ");");
            return;
        }
        if (isReady) {
            evalJs("seekTrack(" + safeSec + ");");
        } else {
            pendingStartSeconds = safeSec;
        }
    }

    public void setMuted(boolean muted) {
        this.isMuted = muted;
        if (isDestroyed) return;
        if (isWatchFallbackMode) {
            evalJs("if(window.__vhSetMute) window.__vhSetMute(" + muted + ");");
            return;
        }
        if (isReady) {
            evalJs("setMuted(" + muted + ");");
        }
    }

    public boolean isPlaying() {
        return isPlaying;
    }

    @Nullable
    public String getCurrentVideoId() {
        return currentVideoId;
    }

    public void destroy() {
        isDestroyed = true;
        isPlaying = false;
        webView.loadUrl("about:blank");
        webView.destroy();
    }

    private void evalJs(String js) {
        if (isDestroyed) return;
        mainHandler.post(() -> {
            if (!isDestroyed) {
                webView.evaluateJavascript(js, null);
            }
        });
    }

    private String sanitizeId(String id) {
        return id.replace("'", "").replace("\"", "").trim();
    }

    private class Bridge {
        @JavascriptInterface
        public void onReady() {
            mainHandler.post(() -> {
                if (isDestroyed || isWatchFallbackMode) return;
                isReady = true;
                if (pendingVideoId != null) {
                    String vid = pendingVideoId;
                    int start = pendingStartSeconds;
                    boolean autoPlay = pendingAutoPlay;
                    pendingVideoId = null;
                    evalJs("loadTrack('" + vid + "', " + start + ", " + autoPlay + ", " + isMuted + ");");
                }
            });
        }

        @JavascriptInterface
        public void onStateChange(int state) {
            mainHandler.post(() -> {
                if (isDestroyed) return;
                if (state == 1) {
                    isPlaying = true;
                    listener.onPlayingStateChanged(true);
                } else if (state == 2) {
                    isPlaying = false;
                    listener.onPlayingStateChanged(false);
                } else if (state == 0) {
                    isPlaying = false;
                    listener.onEnded();
                }
            });
        }

        @JavascriptInterface
        public void onProgress(int currentSec, int durationSec) {
            mainHandler.post(() -> {
                if (isDestroyed) return;
                listener.onProgress(currentSec, durationSec);
            });
        }

        @JavascriptInterface
        public void onError(int code) {
            mainHandler.post(() -> {
                if (isDestroyed) return;
                isPlaying = false;
                // Jika embed ditolak (kode 101, 150, 152, 153), otomatis beralih ke watch-page fallback
                boolean isEmbedRestriction = (code == 101 || code == 150 || code == 152 || code == 153);
                if (isEmbedRestriction && !isWatchFallbackMode && currentVideoId != null && !currentVideoId.isEmpty()) {
                    switchToWatchFallback(currentVideoId, pendingStartSeconds, true);
                    return;
                }
                listener.onError(code);
            });
        }
    }
}
