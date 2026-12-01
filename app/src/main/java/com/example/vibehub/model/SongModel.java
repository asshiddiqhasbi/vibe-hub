package com.example.vibehub.model;

import java.io.Serializable;
import java.util.Locale;

/**
 * Model data lagu pada Katalog Kafe VibeHub.
 */
public class SongModel implements Serializable {
    private int id;
    private String title;
    private String artist;
    private String genre;
    private int durationSeconds;
    private String accentColorHex;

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

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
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
