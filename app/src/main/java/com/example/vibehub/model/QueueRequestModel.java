package com.example.vibehub.model;

import java.io.Serializable;
import java.util.Locale;

/**
 * Model data antrean request lagu pada ekosistem VibeHub.
 */
public class QueueRequestModel implements Serializable {

    public static final String STATUS_QUEUED = "QUEUED";
    public static final String STATUS_PLAYING = "PLAYING";
    public static final String STATUS_FINISHED = "FINISHED";

    private int id;
    private String firebaseKey;
    private int songId;
    private String songTitle;
    private String artist;
    private String genre;
    private int durationSeconds;
    private String coverUrl;
    private String audioUrl;
    private String youtubeVideoId;
    private String requesterName;
    private String tableNumber;
    private String sessionId;
    private String notes;
    private int votes;
    private boolean isUpvotedByMe;
    private boolean isMyRequest;
    private boolean priority;
    private int priorityBidAmount;
    private String status;
    private String createdAt;
    private long timestamp;

    public QueueRequestModel() {
    }

    public QueueRequestModel(int songId, String songTitle, String artist, String genre, int durationSeconds,
                             String requesterName, String tableNumber, String notes,
                             int votes, boolean isUpvotedByMe, boolean isMyRequest, String status, String createdAt) {
        this.songId = songId;
        this.songTitle = songTitle;
        this.artist = artist;
        this.genre = genre;
        this.durationSeconds = durationSeconds;
        this.requesterName = requesterName;
        this.tableNumber = tableNumber;
        this.notes = notes;
        this.votes = votes;
        this.isUpvotedByMe = isUpvotedByMe;
        this.isMyRequest = isMyRequest;
        this.status = status;
        this.createdAt = createdAt;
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

    public void setCoverUrl(String coverUrl) {
        this.coverUrl = coverUrl;
    }

    public String getAudioUrl() {
        return audioUrl;
    }

    public void setAudioUrl(String audioUrl) {
        this.audioUrl = audioUrl;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public int getSongId() {
        return songId;
    }

    public void setSongId(int songId) {
        this.songId = songId;
    }

    public String getSongTitle() {
        return songTitle;
    }

    public void setSongTitle(String songTitle) {
        this.songTitle = songTitle;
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

    public String getRequesterName() {
        return requesterName;
    }

    public void setRequesterName(String requesterName) {
        this.requesterName = requesterName;
    }

    public String getTableNumber() {
        return tableNumber;
    }

    public void setTableNumber(String tableNumber) {
        this.tableNumber = tableNumber;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public int getVotes() {
        return votes;
    }

    public void setVotes(int votes) {
        this.votes = votes;
    }

    public boolean isUpvotedByMe() {
        return isUpvotedByMe;
    }

    public void setUpvotedByMe(boolean upvotedByMe) {
        isUpvotedByMe = upvotedByMe;
    }

    public boolean isMyRequest() {
        return isMyRequest;
    }

    public void setMyRequest(boolean myRequest) {
        isMyRequest = myRequest;
    }

    public boolean isPriority() {
        return priority;
    }

    public void setPriority(boolean priority) {
        this.priority = priority;
    }

    public int getPriorityBidAmount() {
        if (priorityBidAmount > 0) return priorityBidAmount;
        return priority ? 5000 : 0;
    }

    public void setPriorityBidAmount(int priorityBidAmount) {
        this.priorityBidAmount = Math.max(0, priorityBidAmount);
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public boolean isPlaying() {
        return STATUS_PLAYING.equalsIgnoreCase(this.status);
    }

    public boolean isQueued() {
        return STATUS_QUEUED.equalsIgnoreCase(this.status);
    }

    public boolean isFinished() {
        return STATUS_FINISHED.equalsIgnoreCase(this.status);
    }

    public String getFormattedDuration() {
        int mins = durationSeconds / 60;
        int secs = durationSeconds % 60;
        return String.format(Locale.getDefault(), "%02d:%02d", mins, secs);
    }
}
