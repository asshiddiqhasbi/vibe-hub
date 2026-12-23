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
 * Pengontrol pemutar YouTube IFrame berbasis WebView yang aman terhadap Error 153 (Referer/Origin)
 * dan mendukung autoplay, cue (tanpa autoplay), seek, serta mute untuk Mode Barista & Pengunjung.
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
        Context ctx = webView.getContext();
        String origin = "https://" + ctx.getPackageName();
        String baseUrl = origin + "/";

        // Harus VISIBLE agar Chromium & YouTube IFrame API tidak memblokir pemutaran media
        webView.setVisibility(View.VISIBLE);
        webView.setBackgroundColor(Color.TRANSPARENT);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);

        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient());
        webView.addJavascriptInterface(new Bridge(), "AndroidYT");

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

    public void loadVideo(@NonNull String videoId, int startSeconds, boolean autoPlay) {
        if (isDestroyed) return;
        String safeId = sanitizeId(videoId);
        currentVideoId = safeId;
        int safeStart = Math.max(0, startSeconds);
        if (isReady) {
            pendingVideoId = null;
            evalJs("loadTrack('" + safeId + "', " + safeStart + ", " + autoPlay + ", " + isMuted + ");");
            if (!autoPlay) {
                isPlaying = false;
            }
        } else {
            pendingVideoId = safeId;
            pendingStartSeconds = safeStart;
            pendingAutoPlay = autoPlay;
        }
    }

    public void play() {
        if (isDestroyed) return;
        if (isReady) {
            evalJs("setMuted(" + isMuted + "); playTrack();");
        } else if (pendingVideoId != null) {
            pendingAutoPlay = true;
        }
    }

    public void pause() {
        if (isDestroyed) return;
        isPlaying = false;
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
        if (isReady) {
            evalJs("stopTrack();");
        }
    }

    public void seekTo(int seconds) {
        if (isDestroyed) return;
        int safeSec = Math.max(0, seconds);
        if (isReady) {
            evalJs("seekTrack(" + safeSec + ");");
        } else {
            pendingStartSeconds = safeSec;
        }
    }

    public void setMuted(boolean muted) {
        this.isMuted = muted;
        if (isReady && !isDestroyed) {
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
                if (isDestroyed) return;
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
                listener.onError(code);
            });
        }
    }
}
