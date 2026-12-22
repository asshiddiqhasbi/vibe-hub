package com.example.vibehub.database;

import android.os.Handler;
import android.os.Looper;

import com.example.vibehub.model.SongModel;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Mesin pencari lagu YouTube langsung menggunakan parsing ytInitialData dan oEmbed
 * tanpa API key, sehingga cepat dan mengembalikan judul, artis/channel, durasi, serta thumbnail asli.
 */
public class YouTubeSearchHelper {

    public interface YouTubeSearchCallback {
        void onSuccess(List<SongModel> songs);
        void onError(String errorMessage);
    }

    private static final ExecutorService executor = Executors.newCachedThreadPool();
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());
    private static final String USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36";

    public static void searchYouTubeTracks(String query, YouTubeSearchCallback callback) {
        if (query == null || query.trim().isEmpty()) {
            mainHandler.post(() -> callback.onSuccess(new ArrayList<>()));
            return;
        }

        final String trimmed = query.trim();
        executor.execute(() -> {
            List<SongModel> results = new ArrayList<>();
            try {
                // Jika user menempel link YouTube langsung, ambil metadata asli via oEmbed
                String directId = extractVideoIdFromUrl(trimmed);
                if (directId != null && !directId.isEmpty()) {
                    SongModel directSong = fetchOEmbedTrack(directId);
                    if (directSong != null) {
                        results.add(directSong);
                    }
                } else {
                    String encodedQuery = URLEncoder.encode(trimmed + " audio", "UTF-8");
                    String html = fetchUrlContent("https://www.youtube.com/results?search_query=" + encodedQuery + "&hl=en&gl=ID");
                    if (html != null && !html.isEmpty()) {
                        String jsonStr = extractYtInitialDataJson(html);
                        if (jsonStr != null) {
                            results = parseVideoRenderers(jsonStr, 10);
                        }
                    }
                }
            } catch (Exception ignored) {
            }

            final List<SongModel> finalResults = results;
            mainHandler.post(() -> {
                if (!finalResults.isEmpty()) {
                    callback.onSuccess(finalResults);
                } else {
                    callback.onError("Tidak ditemukan hasil YouTube untuk \"" + trimmed + "\"");
                }
            });
        });
    }

    private static SongModel fetchOEmbedTrack(String videoId) {
        String title = "YouTube Track";
        String author = "YouTube";
        String thumb = "https://i.ytimg.com/vi/" + videoId + "/hqdefault.jpg";

        try {
            String watchUrl = "https://www.youtube.com/watch?v=" + videoId;
            String oembedUrl = "https://www.youtube.com/oembed?url=" + URLEncoder.encode(watchUrl, "UTF-8") + "&format=json";
            String json = fetchUrlContent(oembedUrl);
            if (json != null && !json.isEmpty()) {
                JSONObject obj = new JSONObject(json);
                String t = obj.optString("title", "");
                String a = obj.optString("author_name", "");
                String th = obj.optString("thumbnail_url", "");
                if (!t.isEmpty()) title = t;
                if (!a.isEmpty()) author = cleanArtistName(a);
                if (!th.isEmpty()) thumb = th;
            }
        } catch (Exception ignored) {
        }

        SongModel song = new SongModel(
                Math.abs(videoId.hashCode() % 100000) + 1000,
                title,
                author,
                "YouTube",
                210,
                "#1DB954"
        );
        song.setYoutubeVideoId(videoId);
        song.setCoverUrl(thumb);
        song.setAudioUrl("");
        return song;
    }

    private static String extractYtInitialDataJson(String html) {
        String[] markers = new String[]{
                "var ytInitialData = ",
                "window[\"ytInitialData\"] = ",
                "ytInitialData = "
        };
        int startIdx = -1;
        for (String marker : markers) {
            int idx = html.indexOf(marker);
            if (idx != -1) {
                startIdx = idx + marker.length();
                break;
            }
        }
        if (startIdx == -1) return null;

        int braceStart = html.indexOf('{', startIdx);
        if (braceStart == -1) return null;

        int depth = 0;
        boolean inString = false;
        boolean escaped = false;
        int len = html.length();

        for (int i = braceStart; i < len; i++) {
            char c = html.charAt(i);
            if (inString) {
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
            } else {
                if (c == '"') {
                    inString = true;
                } else if (c == '{') {
                    depth++;
                } else if (c == '}') {
                    depth--;
                    if (depth == 0) {
                        return html.substring(braceStart, i + 1);
                    }
                }
            }
        }
        return null;
    }

    private static List<SongModel> parseVideoRenderers(String jsonStr, int maxResults) {
        List<SongModel> list = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        try {
            JSONObject root = new JSONObject(jsonStr);
            JSONArray sections = root.getJSONObject("contents")
                    .getJSONObject("twoColumnSearchResultsRenderer")
                    .getJSONObject("primaryContents")
                    .getJSONObject("sectionListRenderer")
                    .getJSONArray("contents");

            for (int s = 0; s < sections.length() && list.size() < maxResults; s++) {
                JSONObject section = sections.optJSONObject(s);
                if (section == null || !section.has("itemSectionRenderer")) continue;
                JSONArray items = section.getJSONObject("itemSectionRenderer").optJSONArray("contents");
                if (items == null) continue;

                for (int i = 0; i < items.length() && list.size() < maxResults; i++) {
                    JSONObject item = items.optJSONObject(i);
                    if (item == null || !item.has("videoRenderer")) continue;
                    JSONObject vr = item.getJSONObject("videoRenderer");

                    String videoId = vr.optString("videoId", "");
                    if (videoId.length() != 11 || seenIds.contains(videoId)) continue;

                    // Ambil durasi; skip live stream atau video > 15 menit
                    String durationLabel = extractSimpleOrRunsText(vr.optJSONObject("lengthText"));
                    int durationSec = parseDurationToSeconds(durationLabel);
                    if (durationSec <= 0 || durationSec > 900) continue;

                    String title = extractSimpleOrRunsText(vr.optJSONObject("title"));
                    if (title.isEmpty()) continue;

                    String artist = extractSimpleOrRunsText(vr.optJSONObject("ownerText"));
                    if (artist.isEmpty()) {
                        artist = extractSimpleOrRunsText(vr.optJSONObject("longBylineText"));
                    }
                    artist = cleanArtistName(artist.isEmpty() ? "YouTube" : artist);

                    String thumb = "https://i.ytimg.com/vi/" + videoId + "/hqdefault.jpg";
                    JSONObject thumbObj = vr.optJSONObject("thumbnail");
                    if (thumbObj != null) {
                        JSONArray thumbs = thumbObj.optJSONArray("thumbnails");
                        if (thumbs != null && thumbs.length() > 0) {
                            String candidate = thumbs.getJSONObject(thumbs.length() - 1).optString("url", "");
                            if (!candidate.isEmpty()) {
                                thumb = candidate.startsWith("//") ? "https:" + candidate : candidate;
                            }
                        }
                    }

                    seenIds.add(videoId);
                    SongModel song = new SongModel(
                            Math.abs(videoId.hashCode() % 100000) + 1000,
                            title,
                            artist,
                            "YouTube",
                            durationSec,
                            "#1DB954"
                    );
                    song.setYoutubeVideoId(videoId);
                    song.setCoverUrl(thumb);
                    song.setAudioUrl("");
                    list.add(song);
                }
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    private static String extractSimpleOrRunsText(JSONObject obj) {
        if (obj == null) return "";
        String simple = obj.optString("simpleText", "");
        if (!simple.isEmpty()) return simple.trim();
        JSONArray runs = obj.optJSONArray("runs");
        if (runs != null && runs.length() > 0) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < runs.length(); i++) {
                JSONObject r = runs.optJSONObject(i);
                if (r != null) sb.append(r.optString("text", ""));
            }
            return sb.toString().trim();
        }
        return "";
    }

    private static int parseDurationToSeconds(String label) {
        if (label == null || label.trim().isEmpty()) return 0;
        String[] parts = label.trim().split(":");
        try {
            if (parts.length == 2) {
                return Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
            } else if (parts.length == 3) {
                return Integer.parseInt(parts[0]) * 3600 + Integer.parseInt(parts[1]) * 60 + Integer.parseInt(parts[2]);
            }
        } catch (NumberFormatException ignored) {
        }
        return 0;
    }

    private static String cleanArtistName(String raw) {
        if (raw == null) return "YouTube";
        return raw.replace(" - Topic", "").replace("VEVO", "").trim();
    }

    public static String extractVideoIdFromUrl(String text) {
        if (text == null) return null;
        if (!text.contains("youtube.com") && !text.contains("youtu.be")) return null;
        if (text.contains("v=")) {
            String[] parts = text.split("v=");
            if (parts.length > 1) {
                String id = parts[1];
                int amp = id.indexOf('&');
                if (amp != -1) id = id.substring(0, amp);
                return id.length() == 11 ? id : null;
            }
        } else if (text.contains("youtu.be/")) {
            String[] parts = text.split("youtu.be/");
            if (parts.length > 1) {
                String id = parts[1];
                int q = id.indexOf('?');
                if (q != -1) id = id.substring(0, q);
                return id.length() == 11 ? id : null;
            }
        }
        return null;
    }

    private static String fetchUrlContent(String urlString) {
        HttpURLConnection connection = null;
        BufferedReader reader = null;
        try {
            URL url = new URL(urlString);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(8000);
            connection.setRequestProperty("User-Agent", USER_AGENT);
            connection.setRequestProperty("Accept-Language", "en-US,en;q=0.9,id;q=0.8");

            if (connection.getResponseCode() == 200) {
                reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                return sb.toString();
            }
        } catch (Exception ignored) {
        } finally {
            if (reader != null) {
                try { reader.close(); } catch (Exception ignored) {}
            }
            if (connection != null) {
                connection.disconnect();
            }
        }
        return null;
    }
}
