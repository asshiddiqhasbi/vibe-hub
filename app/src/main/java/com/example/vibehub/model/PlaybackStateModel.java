package com.example.vibehub.model;

/**
 * Model status pemutaran realtime dari Mode Barista untuk disinkronkan ke seluruh Mode Pengunjung.
 */
public class PlaybackStateModel {
    private String trackKey;
    private boolean playing;
    private int positionSeconds;
    private int durationSeconds;
    private long updatedAt;

    public PlaybackStateModel() {
    }

    public PlaybackStateModel(String trackKey, boolean playing, int positionSeconds, int durationSeconds, long updatedAt) {
        this.trackKey = trackKey;
        this.playing = playing;
        this.positionSeconds = positionSeconds;
        this.durationSeconds = durationSeconds;
        this.updatedAt = updatedAt;
    }

    public String getTrackKey() {
        return trackKey;
    }

    public void setTrackKey(String trackKey) {
        this.trackKey = trackKey;
    }

    public boolean isPlaying() {
        return playing;
    }

    public void setPlaying(boolean playing) {
        this.playing = playing;
    }

    public int getPositionSeconds() {
        return positionSeconds;
    }

    public void setPositionSeconds(int positionSeconds) {
        this.positionSeconds = positionSeconds;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(int durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }

    /**
     * Menghitung estimasi posisi detik saat ini berdasarkan waktu terakhir Barista memperbarui status.
     */
    public int computeCurrentPositionSeconds() {
        int base = Math.max(0, positionSeconds);
        if (!playing || updatedAt <= 0L) {
            return base;
        }
        long diffSec = Math.max(0L, (System.currentTimeMillis() - updatedAt) / 1000L);
        int estimated = (int) (base + diffSec);
        if (durationSeconds > 0) {
            return Math.min(durationSeconds, estimated);
        }
        return estimated;
    }
}
