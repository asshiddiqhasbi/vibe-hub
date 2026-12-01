package com.example.vibehub;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Binder;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;
import androidx.media.app.NotificationCompat.MediaStyle;

import java.util.ArrayList;
import java.util.List;

/**
 * Foreground Service pemutar audio kafe pada Mode Barista.
 * Mendukung pemutaran streaming via MediaPlayer maupun mode simulasi demo lokal.
 */
public class BaristaAudioService extends Service {

    public static final String ACTION_PLAY = "com.example.vibehub.ACTION_PLAY";
    public static final String ACTION_TOGGLE = "com.example.vibehub.ACTION_TOGGLE";
    public static final String ACTION_NEXT = "com.example.vibehub.ACTION_NEXT";
    public static final String ACTION_STOP = "com.example.vibehub.ACTION_STOP";

    public static final String EXTRA_TITLE = "extra_title";
    public static final String EXTRA_ARTIST = "extra_artist";
    public static final String EXTRA_DURATION = "extra_duration";
    public static final String EXTRA_AUDIO_URL = "extra_audio_url";

    private static final String CHANNEL_ID = "vibehub_host_playback";
    private static final int NOTIF_ID = 101;

    public interface ServiceListener {
        void onStateChanged(boolean isPlaying, int elapsedSeconds, int durationSeconds);
        void onTrackCompleted();
    }

    public class LocalBinder extends Binder {
        public BaristaAudioService getService() {
            return BaristaAudioService.this;
        }
    }

    private final IBinder binder = new LocalBinder();
    private final List<ServiceListener> listeners = new ArrayList<>();

    private MediaPlayer mediaPlayer;
    private boolean usingRealStream = false;
    private boolean isPlaying = false;

    private String currentTitle = "VibeHub Host";
    private String currentArtist = "Menunggu antrean...";
    private int durationSeconds = 240;
    private int elapsedSeconds = 0;

    private final Handler tickerHandler = new Handler(Looper.getMainLooper());
    private final Runnable tickerRunnable = new Runnable() {
        @Override
        public void run() {
            if (isPlaying) {
                if (usingRealStream && mediaPlayer != null) {
                    try {
                        if (mediaPlayer.isPlaying()) {
                            elapsedSeconds = mediaPlayer.getCurrentPosition() / 1000;
                            int mpDur = mediaPlayer.getDuration() / 1000;
                            if (mpDur > 0) durationSeconds = mpDur;
                        }
                    } catch (IllegalStateException ignored) {}
                } else {
                    elapsedSeconds++;
                    if (elapsedSeconds >= durationSeconds && durationSeconds > 0) {
                        elapsedSeconds = 0;
                        notifyTrackCompleted();
                        return;
                    }
                }
                notifyListeners();
            }
            tickerHandler.postDelayed(this, 1000);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Pemutar Audio Barista VibeHub",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setShowBadge(false);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(channel);
        }
        tickerHandler.postDelayed(tickerRunnable, 1000);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && intent.getAction() != null) {
            switch (intent.getAction()) {
                case ACTION_PLAY:
                    String title = intent.getStringExtra(EXTRA_TITLE);
                    String artist = intent.getStringExtra(EXTRA_ARTIST);
                    int dur = intent.getIntExtra(EXTRA_DURATION, 240);
                    String url = intent.getStringExtra(EXTRA_AUDIO_URL);
                    playTrack(title, artist, dur, url);
                    break;
                case ACTION_TOGGLE:
                    togglePlayPause();
                    break;
                case ACTION_NEXT:
                    notifyTrackCompleted();
                    break;
                case ACTION_STOP:
                    stopPlaybackAndService();
                    break;
            }
        }
        return START_NOT_STICKY;
    }

    public void playTrack(String title, String artist, int durationSec, @Nullable String audioUrl) {
        currentTitle = title != null ? title : "Lagu Kafe";
        currentArtist = artist != null ? artist : "Artis";
        durationSeconds = durationSec > 0 ? durationSec : 240;
        elapsedSeconds = 0;

        releaseMediaPlayer();

        if (audioUrl != null && !audioUrl.trim().isEmpty()) {
            usingRealStream = true;
            try {
                mediaPlayer = new MediaPlayer();
                mediaPlayer.setWakeMode(getApplicationContext(), PowerManager.PARTIAL_WAKE_LOCK);
                mediaPlayer.setAudioAttributes(new AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build());
                mediaPlayer.setDataSource(audioUrl);
                mediaPlayer.setOnPreparedListener(mp -> {
                    mp.start();
                    isPlaying = true;
                    updateForegroundNotification();
                    notifyListeners();
                });
                mediaPlayer.setOnCompletionListener(mp -> {
                    isPlaying = false;
                    notifyTrackCompleted();
                });
                mediaPlayer.setOnErrorListener((mp, what, extra) -> {
                    usingRealStream = false;
                    isPlaying = true;
                    updateForegroundNotification();
                    notifyListeners();
                    return true;
                });
                mediaPlayer.prepareAsync();
            } catch (Exception e) {
                usingRealStream = false;
                isPlaying = true;
            }
        } else {
            usingRealStream = false;
            isPlaying = true;
        }

        updateForegroundNotification();
        notifyListeners();
    }

    public void togglePlayPause() {
        isPlaying = !isPlaying;
        if (usingRealStream && mediaPlayer != null) {
            try {
                if (isPlaying) mediaPlayer.start();
                else mediaPlayer.pause();
            } catch (IllegalStateException ignored) {}
        }
        updateForegroundNotification();
        notifyListeners();
    }

    public void seekToSeconds(int seconds) {
        elapsedSeconds = Math.max(0, Math.min(seconds, durationSeconds));
        if (usingRealStream && mediaPlayer != null) {
            try {
                mediaPlayer.seekTo(elapsedSeconds * 1000);
            } catch (IllegalStateException ignored) {}
        }
        notifyListeners();
    }

    public boolean isPlaying() {
        return isPlaying;
    }

    public int getElapsedSeconds() {
        return elapsedSeconds;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    private void updateForegroundNotification() {
        Notification notif = buildNotification();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                    this,
                    NOTIF_ID,
                    notif,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            );
        } else {
            startForeground(NOTIF_ID, notif);
        }
    }

    private Notification buildNotification() {
        Intent openIntent = new Intent(this, BaristaActivity.class);
        PendingIntent contentIntent = PendingIntent.getActivity(
                this, 0, openIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        PendingIntent toggleIntent = PendingIntent.getService(
                this, 1,
                new Intent(this, BaristaAudioService.class).setAction(ACTION_TOGGLE),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        PendingIntent nextIntent = PendingIntent.getService(
                this, 2,
                new Intent(this, BaristaAudioService.class).setAction(ACTION_NEXT),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        int toggleIcon = isPlaying ? R.drawable.ic_pause : R.drawable.ic_play;
        String toggleLabel = isPlaying ? "Jeda" : "Putar";

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_headset)
                .setContentTitle(currentTitle)
                .setContentText(currentArtist + " • VibeHub Host")
                .setContentIntent(contentIntent)
                .setOngoing(isPlaying)
                .addAction(toggleIcon, toggleLabel, toggleIntent)
                .addAction(R.drawable.ic_skip_next, "Berikutnya", nextIntent)
                .setStyle(new MediaStyle().setShowActionsInCompactView(0, 1))
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
    }

    private void stopPlaybackAndService() {
        isPlaying = false;
        releaseMediaPlayer();
        stopForeground(true);
        stopSelf();
    }

    private void releaseMediaPlayer() {
        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying()) mediaPlayer.stop();
                mediaPlayer.release();
            } catch (Exception ignored) {}
            mediaPlayer = null;
        }
    }

    public void addListener(ServiceListener listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void removeListener(ServiceListener listener) {
        listeners.remove(listener);
    }

    private void notifyListeners() {
        for (ServiceListener l : listeners) {
            l.onStateChanged(isPlaying, elapsedSeconds, durationSeconds);
        }
    }

    private void notifyTrackCompleted() {
        for (ServiceListener l : listeners) {
            l.onTrackCompleted();
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        tickerHandler.removeCallbacks(tickerRunnable);
        releaseMediaPlayer();
    }
}
