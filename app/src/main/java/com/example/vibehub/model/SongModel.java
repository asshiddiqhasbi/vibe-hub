package com.example.vibehub.model;

import java.io.Serializable;
import java.util.Locale;

/**
 * Model data lagu pada Katalog Kafe VibeHub.
 */
public class SongModel implements Serializable {
    private int id;
    private String firebaseKey;
    private String title;
    private String artist;
    private String genre;
    private int durationSeconds;
    private String accentColorHex;
    private String coverUrl;
    private String audioUrl;
    private String youtubeVideoId;
    private String album;

    public SongModel() {
    }

    public SongModel(int id, String title, String artist, String genre, int durationSeconds, String accentColorHex) {
        this.id = id;
        this.title = title;
        this.artist = artist;
        this.genre = genre;
        this.durationSeconds = durationSeconds;
        this.accentColorHex = accentColorHex;
    }

    public String getYoutubeVideoId() {
        return youtubeVideoId;
    }

    public void setYoutubeVideoId(String youtubeVideoId) {
        this.youtubeVideoId = youtubeVideoId;
    }

    public boolean isYouTubeTrack() {
        return youtubeVideoId != null && !youtubeVideoId.trim().isEmpty();
    }

    public String getCoverUrl() {
        if ((coverUrl == null || coverUrl.trim().isEmpty()) && isYouTubeTrack()) {
            return "https://img.youtube.com/vi/" + youtubeVideoId + "/hqdefault.jpg";
        }
        return coverUrl;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getFirebaseKey() {
        return firebaseKey;
    }

    public void setFirebaseKey(String firebaseKey) {
        this.firebaseKey = firebaseKey;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getArtist() {
        return artist;
    }

    public void setArtist(String artist) {
        this.artist = artist;
    }

    public String getGenre() {
        return genre;
    }

    public void setGenre(String genre) {
        this.genre = genre;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(int durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public String getAccentColorHex() {
        return accentColorHex;
    }

    public void setAccentColorHex(String accentColorHex) {
        this.accentColorHex = accentColorHex;
    }

    public void setCoverUrl(String coverUrl) {
        this.coverUrl = coverUrl;
    }

    public String getAudioUrl() {
        return audioUrl;
    }

    public void setAudioUrl(String audioUrl) {
        this.audioUrl = audioUrl;
    }

    public String getAlbum() {
        return album;
    }

    public void setAlbum(String album) {
        this.album = album;
    }

    public String getFormattedDuration() {
        int mins = durationSeconds / 60;
        int secs = durationSeconds % 60;
        return String.format(Locale.getDefault(), "%02d:%02d", mins, secs);
    }

    @Override
    public String toString() {
        return title + " - " + artist;
    }
}
