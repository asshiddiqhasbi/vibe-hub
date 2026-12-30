package com.example.vibehub.database;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.vibehub.model.CafeOrderModel;
import com.example.vibehub.model.MenuItemModel;
import com.example.vibehub.model.PlaybackStateModel;
import com.example.vibehub.model.QueueRequestModel;
import com.example.vibehub.model.SongModel;
import com.example.vibehub.model.TableCallModel;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Transaction;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Repository terpusat untuk sinkronisasi realtime antara Mode Pengunjung dan Mode Barista
 * menggunakan Firebase Realtime Database.
 */
public class FirebaseRepository {

    public static final String DB_URL =
            "https://vibehub-cafe-default-rtdb.asia-southeast1.firebasedatabase.app";
    private static final String NODE_QUEUE = "antrean_kafe";
    private static final String NODE_SONGS = "lagu";
    private static final String NODE_CONFIG = "config_kafe";
    private static final String NODE_MENU = "menu_kafe";
    private static final String NODE_ORDERS = "pesanan_kafe";
    private static final String NODE_REACTIONS = "reaksi_lagu";
    private static final String NODE_CALLS = "panggilan_meja";

    public interface QueueListener {
        void onQueueUpdated(@Nullable QueueRequestModel nowPlaying,
                            List<QueueRequestModel> queuedList,
                            List<QueueRequestModel> allItems);

        void onError(String message);
    }

    public interface CatalogListener {
        void onCatalogUpdated(List<SongModel> songs);
        void onError(String message);
    }

    public interface RequestStatusListener {
        void onStatusChanged(boolean isAcceptingRequests);
    }

    public interface PlaybackStateListener {
        void onPlaybackStateChanged(@Nullable PlaybackStateModel state);
    }

    public interface MenuListener {
        void onMenuUpdated(List<MenuItemModel> items);
        void onError(String message);
    }

    public interface OrderListener {
        void onOrdersUpdated(List<CafeOrderModel> orders);
        void onError(String message);
    }

    public interface VibeReactionListener {
        void onReactionsUpdated(int chillCount, int hypeCount, int soulCount);
    }

    public interface TableCallListener {
        void onActiveCallsUpdated(List<TableCallModel> activeCalls);
    }

    private final DatabaseReference queueRef;
    private final DatabaseReference songsRef;
    private final DatabaseReference acceptRequestsRef;
    private final DatabaseReference playbackStateRef;
    private final DatabaseReference demoSeededRef;
    private final DatabaseReference baristaPinRef;
    private final DatabaseReference menuRef;
    private final DatabaseReference ordersRef;
    private final DatabaseReference reactionsRef;
    private final DatabaseReference callsRef;

    public FirebaseRepository() {
        FirebaseDatabase instance = FirebaseDatabase.getInstance(DB_URL);
        this.queueRef = instance.getReference(NODE_QUEUE);
        this.songsRef = instance.getReference(NODE_SONGS);
        this.acceptRequestsRef = instance.getReference(NODE_CONFIG).child("is_accepting_requests");
        this.playbackStateRef = instance.getReference(NODE_CONFIG).child("playback_state");
        this.demoSeededRef = instance.getReference(NODE_CONFIG).child("demo_queue_seeded");
        this.baristaPinRef = instance.getReference(NODE_CONFIG).child("barista_pin");
        this.menuRef = instance.getReference(NODE_MENU);
        this.ordersRef = instance.getReference(NODE_ORDERS);
        this.reactionsRef = instance.getReference(NODE_REACTIONS);
        this.callsRef = instance.getReference(NODE_CALLS);
    }

    public ValueEventListener listenToQueue(QueueListener listener) {
        ValueEventListener valueListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists() || snapshot.getChildrenCount() == 0) {
                    demoSeededRef.get().addOnSuccessListener(seedSnap -> {
                        Boolean seeded = seedSnap.getValue(Boolean.class);
                        if (seeded == null || !seeded) {
                            demoSeededRef.setValue(true);
                            seedDemoQueue();
                        } else {
                            listener.onQueueUpdated(null, new ArrayList<>(), new ArrayList<>());
                        }
                    }).addOnFailureListener(e ->
                            listener.onQueueUpdated(null, new ArrayList<>(), new ArrayList<>()));
                    return;
                }

                QueueRequestModel nowPlaying = null;
                List<QueueRequestModel> queuedList = new ArrayList<>();
                List<QueueRequestModel> allItems = new ArrayList<>();

                for (DataSnapshot child : snapshot.getChildren()) {
                    QueueRequestModel item = child.getValue(QueueRequestModel.class);
                    if (item != null) {
                        item.setFirebaseKey(child.getKey());
                        allItems.add(item);

                        if (item.isPlaying() && nowPlaying == null) {
                            nowPlaying = item;
                        } else if (item.isQueued()) {
                            queuedList.add(item);
                        }
                    }
                }

                // Urutkan antrean: Bid Priority tertinggi di atas, lalu Priority, lalu Vote terbanyak, lalu FIFO
                Collections.sort(queuedList, (a, b) -> {
                    int cmpBid = Integer.compare(b.getPriorityBidAmount(), a.getPriorityBidAmount());
                    if (cmpBid != 0) return cmpBid;
                    int cmpPriority = Boolean.compare(b.isPriority(), a.isPriority());
                    if (cmpPriority != 0) return cmpPriority;
                    int cmpVotes = Integer.compare(b.getVotes(), a.getVotes());
                    if (cmpVotes != 0) return cmpVotes;
                    return Long.compare(a.getTimestamp(), b.getTimestamp());
                });

                // Urutkan semua item terbaru di atas untuk riwayat
                Collections.sort(allItems, (a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));

                listener.onQueueUpdated(nowPlaying, queuedList, allItems);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                listener.onError(error.getMessage());
            }
        };

        queueRef.addValueEventListener(valueListener);
        return valueListener;
    }

    public void removeListener(ValueEventListener listener) {
        if (listener != null) {
            queueRef.removeEventListener(listener);
        }
    }

    public void submitRequest(QueueRequestModel item) {
        DatabaseReference newRef = queueRef.push();
        item.setFirebaseKey(newRef.getKey());
        if (item.getTimestamp() == 0) {
            item.setTimestamp(System.currentTimeMillis());
        }
        newRef.setValue(item);
    }

    public void updateRequest(QueueRequestModel item) {
        if (item.getFirebaseKey() == null) return;
        Map<String, Object> updates = new HashMap<>();
        updates.put("requesterName", item.getRequesterName());
        updates.put("tableNumber", item.getTableNumber());
        updates.put("notes", item.getNotes());
        queueRef.child(item.getFirebaseKey()).updateChildren(updates);
    }

    public void deleteRequest(String firebaseKey) {
        if (firebaseKey == null) return;
        queueRef.child(firebaseKey).removeValue();
    }

    public void toggleUpvote(String firebaseKey, boolean addVote) {
        if (firebaseKey == null) return;
        queueRef.child(firebaseKey).child("votes").runTransaction(new Transaction.Handler() {
            @NonNull
            @Override
            public Transaction.Result doTransaction(@NonNull MutableData currentData) {
                Integer current = currentData.getValue(Integer.class);
                if (current == null) current = 0;
                int updated = addVote ? (current + 1) : Math.max(0, current - 1);
                currentData.setValue(updated);
                return Transaction.success(currentData);
            }

            @Override
            public void onComplete(@Nullable DatabaseError error, boolean committed, @Nullable DataSnapshot currentData) {
            }
        });
    }

    public void playSpecificRequestNow(String targetKey, @Nullable String currentPlayingKey) {
        if (currentPlayingKey != null && !currentPlayingKey.equals(targetKey)) {
            queueRef.child(currentPlayingKey).child("status").setValue(QueueRequestModel.STATUS_FINISHED);
        }
        if (targetKey != null) {
            queueRef.child(targetKey).child("status").setValue(QueueRequestModel.STATUS_PLAYING);
        }
    }

    public void playCatalogSongAsHost(SongModel song, @Nullable String currentPlayingKey) {
        if (song == null) return;
        if (currentPlayingKey != null) {
            queueRef.child(currentPlayingKey).child("status").setValue(QueueRequestModel.STATUS_FINISHED);
        }
        String nowStr = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(new Date());
        QueueRequestModel hostTrack = new QueueRequestModel(
                song.getId(),
                song.getTitle(),
                song.getArtist(),
                song.getGenre(),
                song.getDurationSeconds(),
                "Barista Host",
                "Playlist Kafe",
                "Diputar dari katalog kafe",
                0,
                false,
                false,
                QueueRequestModel.STATUS_PLAYING,
                nowStr
        );
        hostTrack.setCoverUrl(song.getCoverUrl());
        hostTrack.setAudioUrl(song.getAudioUrl());
        hostTrack.setYoutubeVideoId(song.getYoutubeVideoId());
        hostTrack.setTimestamp(System.currentTimeMillis());
        submitRequest(hostTrack);
    }

    @Nullable
    public QueueRequestModel advanceNextTrack(@Nullable QueueRequestModel currentPlaying,
                                              List<QueueRequestModel> queuedList) {
        if (currentPlaying != null && currentPlaying.getFirebaseKey() != null) {
            queueRef.child(currentPlaying.getFirebaseKey()).child("status").setValue(QueueRequestModel.STATUS_FINISHED);
        }
        if (queuedList != null && !queuedList.isEmpty()) {
            QueueRequestModel next = queuedList.get(0);
            if (next.getFirebaseKey() != null) {
                queueRef.child(next.getFirebaseKey()).child("status").setValue(QueueRequestModel.STATUS_PLAYING);
            }
            return next;
        }
        return null;
    }

    public void resetDemoQueue() {
        queueRef.removeValue().addOnSuccessListener(unused -> seedDemoQueue());
    }

    private void seedDemoQueue() {
        String nowStr = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(new Date());
        long baseTime = System.currentTimeMillis();

        QueueRequestModel q1 = new QueueRequestModel(1, "Nina", ". Feast", "Indie", 252,
                "Rina", "Meja 02", "Lagu wajib sore di kafe!", 9, false, false, QueueRequestModel.STATUS_PLAYING, nowStr);
        q1.setCoverUrl("https://res.cloudinary.com/ouo0hwmp/image/upload/v1794279324/yemg9b4fzjvc4jcduozy.jpg");
        q1.setAudioUrl("https://res.cloudinary.com/ouo0hwmp/video/upload/v1794279332/alhlkywvjbr05i8yhlsu.mp3");
        q1.setTimestamp(baseTime - 50000);

        QueueRequestModel q2 = new QueueRequestModel(2, "Bersenja Gurau", "Raim Laode", "Indo Pop", 225,
                "Dimas", "Meja 05", "Semangat buat yang lagi nugas!", 7, false, false, QueueRequestModel.STATUS_QUEUED, nowStr);
        q2.setCoverUrl("https://res.cloudinary.com/ouo0hwmp/image/upload/v1794279600/lse6utbqhhrkabmm31q0.jpg");
        q2.setAudioUrl("https://res.cloudinary.com/ouo0hwmp/video/upload/v1794279613/qqsdcuas8nr9raqao1so.mp3");
        q2.setTimestamp(baseTime - 40000);

        QueueRequestModel q3 = new QueueRequestModel(5, "Best Part (Feat. H.E.R.)", "Daniel Caesar, H.E.R", "Chill / R&B", 209,
                "Hasbi", "Meja 04", "Biar suasana kafe makin chill", 5, false, false, QueueRequestModel.STATUS_QUEUED, nowStr);
        q3.setCoverUrl("https://res.cloudinary.com/ouo0hwmp/image/upload/v1794361367/obaxchkyprwwydz0b6ko.jpg");
        q3.setAudioUrl("https://res.cloudinary.com/ouo0hwmp/video/upload/v1794361371/zdkbzdmcffkyqdxmcfxs.mp4");
        q3.setTimestamp(baseTime - 30000);

        QueueRequestModel q4 = new QueueRequestModel(3, "ANTIFRAGILE", "LE SSERAFIM", "Indo Pop", 184,
                "Alya & Tim", "Meja 01", "Biar makin semangat!", 3, false, false, QueueRequestModel.STATUS_QUEUED, nowStr);
        q4.setCoverUrl("https://res.cloudinary.com/ouo0hwmp/image/upload/v1794202940/wewpf6hyogukszzlzous.jpg");
        q4.setAudioUrl("https://res.cloudinary.com/ouo0hwmp/video/upload/v1793936022/keshfbw32fgdbarwhznk.mp3");
        q4.setTimestamp(baseTime - 20000);

        QueueRequestModel q5 = new QueueRequestModel(4, "MMG (My Mine Gue)", "Naykilla", "Indie", 195,
                "Bima", "Meja 07", "Request buat meja sebelah", 2, false, false, QueueRequestModel.STATUS_QUEUED, nowStr);
        q5.setCoverUrl("https://res.cloudinary.com/ouo0hwmp/image/upload/v1794360278/oo4es3ljxtc8rucf9bhf.jpg");
        q5.setAudioUrl("https://res.cloudinary.com/ouo0hwmp/video/upload/v1794360285/tz0w5bylc1qufvbttp6w.mp3");
        q5.setTimestamp(baseTime - 10000);

        submitRequest(q1);
        submitRequest(q2);
        submitRequest(q3);
        submitRequest(q4);
        submitRequest(q5);
    }

    public ValueEventListener listenToCatalog(CatalogListener listener) {
        ValueEventListener catalogListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists() || snapshot.getChildrenCount() == 0) {
                    seedDefaultCatalog();
                    return;
                }
                List<SongModel> songs = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    SongModel s = child.getValue(SongModel.class);
                    if (s != null) {
                        s.setFirebaseKey(child.getKey());
                        songs.add(s);
                    }
                }
                listener.onCatalogUpdated(songs);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                listener.onError(error.getMessage());
            }
        };
        songsRef.addValueEventListener(catalogListener);
        return catalogListener;
    }

    public void removeCatalogListener(ValueEventListener listener) {
        if (listener != null) {
            songsRef.removeEventListener(listener);
        }
    }

    public void addSongToCatalog(SongModel song) {
        songsRef.push().setValue(song);
    }

    public void deleteSongFromCatalog(String firebaseKey) {
        if (firebaseKey != null) {
            songsRef.child(firebaseKey).removeValue();
        }
    }

    public ValueEventListener listenToRequestStatus(RequestStatusListener listener) {
        ValueEventListener statusListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) {
                    acceptRequestsRef.setValue(true);
                    listener.onStatusChanged(true);
                    return;
                }
                Boolean val = snapshot.getValue(Boolean.class);
                listener.onStatusChanged(val == null || val);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                listener.onStatusChanged(true);
            }
        };
        acceptRequestsRef.addValueEventListener(statusListener);
        return statusListener;
    }

    public void removeRequestStatusListener(ValueEventListener listener) {
        if (listener != null) {
            acceptRequestsRef.removeEventListener(listener);
        }
    }

    public void setAcceptingRequests(boolean isOpen) {
        acceptRequestsRef.setValue(isOpen);
    }

    public void updatePlaybackState(@Nullable String trackKey, boolean playing, int positionSeconds, int durationSeconds) {
        PlaybackStateModel state = new PlaybackStateModel(
                trackKey != null ? trackKey : "",
                playing,
                Math.max(0, positionSeconds),
                Math.max(0, durationSeconds),
                System.currentTimeMillis()
        );
        playbackStateRef.setValue(state);
    }

    public void fetchPlaybackStateOnce(PlaybackStateListener listener) {
        playbackStateRef.get().addOnSuccessListener(snapshot -> {
            PlaybackStateModel state = snapshot.getValue(PlaybackStateModel.class);
            listener.onPlaybackStateChanged(state);
        }).addOnFailureListener(e -> listener.onPlaybackStateChanged(null));
    }

    public ValueEventListener listenToPlaybackState(PlaybackStateListener listener) {
        ValueEventListener stateListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                PlaybackStateModel state = snapshot.getValue(PlaybackStateModel.class);
                listener.onPlaybackStateChanged(state);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                listener.onPlaybackStateChanged(null);
            }
        };
        playbackStateRef.addValueEventListener(stateListener);
        return stateListener;
    }

    public void removePlaybackStateListener(ValueEventListener listener) {
        if (listener != null) {
            playbackStateRef.removeEventListener(listener);
        }
    }

    private void seedDefaultCatalog() {
        Object[][] defaults = new Object[][]{
                {1, "Nina", ". Feast", "Indie", 252, "#06B6D4",
                        "https://res.cloudinary.com/ouo0hwmp/image/upload/v1794279324/yemg9b4fzjvc4jcduozy.jpg",
                        "https://res.cloudinary.com/ouo0hwmp/video/upload/v1794279332/alhlkywvjbr05i8yhlsu.mp3"},
                {2, "Bersenja Gurau", "Raim Laode", "Indo Pop", 225, "#1DB954",
                        "https://res.cloudinary.com/ouo0hwmp/image/upload/v1794279600/lse6utbqhhrkabmm31q0.jpg",
                        "https://res.cloudinary.com/ouo0hwmp/video/upload/v1794279613/qqsdcuas8nr9raqao1so.mp3"},
                {3, "ANTIFRAGILE", "LE SSERAFIM", "Indo Pop", 184, "#8B5CF6",
                        "https://res.cloudinary.com/ouo0hwmp/image/upload/v1794202940/wewpf6hyogukszzlzous.jpg",
                        "https://res.cloudinary.com/ouo0hwmp/video/upload/v1793936022/keshfbw32fgdbarwhznk.mp3"},
                {4, "MMG (My Mine Gue)", "Naykilla", "Indie", 195, "#EC4899",
                        "https://res.cloudinary.com/ouo0hwmp/image/upload/v1794360278/oo4es3ljxtc8rucf9bhf.jpg",
                        "https://res.cloudinary.com/ouo0hwmp/video/upload/v1794360285/tz0w5bylc1qufvbttp6w.mp3"},
                {5, "Best Part (Feat. H.E.R.)", "Daniel Caesar, H.E.R", "Chill / R&B", 209, "#F59E0B",
                        "https://res.cloudinary.com/ouo0hwmp/image/upload/v1794361367/obaxchkyprwwydz0b6ko.jpg",
                        "https://res.cloudinary.com/ouo0hwmp/video/upload/v1794361371/zdkbzdmcffkyqdxmcfxs.mp4"},
                {6, "Confidence", "Justin Bieber, Chance The Rapper", "Chill / R&B", 248, "#2563EB",
                        "https://res.cloudinary.com/ouo0hwmp/image/upload/v1794361992/uhjyn4ehpbqnwelbkjab.jpg",
                        "https://res.cloudinary.com/ouo0hwmp/video/upload/v1794361981/d3dtbcuyzvidcdzysrlv.mp4"},
                {7, "Hati-Hati di Jalan", "Tulus", "Indo Pop", 242, "#1DB954", "", "", "A73_69M09mU"},
                {8, "Evaluasi", "Hindia", "Indie", 191, "#06B6D4", "", "", "8X6Jp0cM008"},
                {9, "Satu Bulan", "Bernadya", "Indo Pop", 200, "#8B5CF6", "", "", "kL-zNq0Y_qI"},
                {10, "Dan...", "Sheila On 7", "Akustik", 286, "#F59E0B", "", "", "MvH0fRInWkI"},
                {11, "Zona Nyaman", "Fourtwnty", "Akustik", 254, "#22C55E", "", "", "w6KlhH9kZ38"},
                {12, "Yellow", "Coldplay", "Akustik", 267, "#EAB308", "", "", "yKNxeF4KMsY"}
        };
        for (Object[] d : defaults) {
            SongModel s = new SongModel((int) d[0], (String) d[1], (String) d[2], (String) d[3], (int) d[4], (String) d[5]);
            s.setCoverUrl((String) d[6]);
            s.setAudioUrl((String) d[7]);
            if (d.length > 8 && d[8] != null && !((String) d[8]).isEmpty()) {
                s.setYoutubeVideoId((String) d[8]);
            }
            addSongToCatalog(s);
        }
    }

    // ==================== MENU KAFE & PESANAN MEJA ====================

    public ValueEventListener listenToMenu(MenuListener listener) {
        ValueEventListener menuListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists() || snapshot.getChildrenCount() == 0) {
                    seedDefaultMenu();
                    return;
                }
                List<MenuItemModel> items = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    MenuItemModel m = child.getValue(MenuItemModel.class);
                    if (m != null) {
                        m.setFirebaseKey(child.getKey());
                        items.add(m);
                    }
                }
                Collections.sort(items, (a, b) -> Integer.compare(a.getId(), b.getId()));
                listener.onMenuUpdated(items);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                listener.onError(error.getMessage());
            }
        };
        menuRef.addValueEventListener(menuListener);
        return menuListener;
    }

    public void removeMenuListener(ValueEventListener listener) {
        if (listener != null) {
            menuRef.removeEventListener(listener);
        }
    }

    public void addMenuItem(MenuItemModel item) {
        DatabaseReference newRef = menuRef.push();
        item.setFirebaseKey(newRef.getKey());
        newRef.setValue(item);
    }

    public void toggleMenuAvailability(String firebaseKey, boolean available) {
        if (firebaseKey != null) {
            menuRef.child(firebaseKey).child("available").setValue(available);
        }
    }

    public void deleteMenuItem(String firebaseKey) {
        if (firebaseKey != null) {
            menuRef.child(firebaseKey).removeValue();
        }
    }

    public ValueEventListener listenToOrders(OrderListener listener) {
        ValueEventListener orderListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<CafeOrderModel> orders = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    CafeOrderModel o = child.getValue(CafeOrderModel.class);
                    if (o != null) {
                        o.setFirebaseKey(child.getKey());
                        orders.add(o);
                    }
                }
                // Pesanan aktif di atas, lalu terbaru di atas
                Collections.sort(orders, (a, b) -> {
                    int activeCmp = Boolean.compare(b.isActive(), a.isActive());
                    if (activeCmp != 0) return activeCmp;
                    return Long.compare(b.getTimestamp(), a.getTimestamp());
                });
                listener.onOrdersUpdated(orders);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                listener.onError(error.getMessage());
            }
        };
        ordersRef.addValueEventListener(orderListener);
        return orderListener;
    }

    public void removeOrdersListener(ValueEventListener listener) {
        if (listener != null) {
            ordersRef.removeEventListener(listener);
        }
    }

    public void submitOrder(CafeOrderModel order) {
        DatabaseReference newRef = ordersRef.push();
        order.setFirebaseKey(newRef.getKey());
        if (order.getTimestamp() == 0) {
            order.setTimestamp(System.currentTimeMillis());
        }
        newRef.setValue(order);
    }

    public void updateOrderStatus(String firebaseKey, String newStatus) {
        if (firebaseKey != null) {
            ordersRef.child(firebaseKey).child("status").setValue(newStatus);
            if (CafeOrderModel.STATUS_DONE.equals(newStatus)) {
                ordersRef.child(firebaseKey).child("paymentStatus").setValue(CafeOrderModel.PAY_STATUS_PAID);
            }
        }
    }

    public void confirmOrderCashierPayment(String firebaseKey) {
        if (firebaseKey != null) {
            ordersRef.child(firebaseKey).child("paymentStatus").setValue(CafeOrderModel.PAY_STATUS_PAID);
        }
    }

    public void deleteOrder(String firebaseKey) {
        if (firebaseKey != null) {
            ordersRef.child(firebaseKey).removeValue();
        }
    }

    public interface PinCallback {
        void onPinLoaded(String pin);
        void onError(String message);
    }

    public interface ActionCallback {
        void onSuccess();
        void onError(String message);
    }

    public void fetchBaristaPin(PinCallback callback) {
        baristaPinRef.get()
                .addOnSuccessListener(snapshot -> {
                    String val = snapshot.exists() ? String.valueOf(snapshot.getValue()).trim() : "";
                    callback.onPinLoaded(val.isEmpty() ? "123456" : val);
                })
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    public void updateBaristaPin(String newPin, ActionCallback callback) {
        baristaPinRef.setValue(newPin)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    // ==================== LIVE CROWD VIBE REACTIONS & TABLE CALLS ====================

    public void sendVibeReaction(@Nullable String trackKey, @NonNull String reactionType) {
        String safeTrack = (trackKey != null && !trackKey.trim().isEmpty()) ? trackKey.trim() : "global_idle";
        DatabaseReference counterRef = reactionsRef.child(safeTrack).child(reactionType);
        counterRef.runTransaction(new Transaction.Handler() {
            @NonNull
            @Override
            public Transaction.Result doTransaction(@NonNull MutableData currentData) {
                Integer val = currentData.getValue(Integer.class);
                currentData.setValue(val == null ? 1 : val + 1);
                return Transaction.success(currentData);
            }

            @Override
            public void onComplete(@Nullable DatabaseError error, boolean committed, @Nullable DataSnapshot currentData) {}
        });
    }

    public ValueEventListener listenToVibeReactions(@Nullable String trackKey, VibeReactionListener listener) {
        String safeTrack = (trackKey != null && !trackKey.trim().isEmpty()) ? trackKey.trim() : "global_idle";
        ValueEventListener vListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Integer chill = snapshot.child("chill").getValue(Integer.class);
                Integer hype = snapshot.child("hype").getValue(Integer.class);
                Integer soul = snapshot.child("soul").getValue(Integer.class);
                listener.onReactionsUpdated(
                        chill != null ? chill : 0,
                        hype != null ? hype : 0,
                        soul != null ? soul : 0
                );
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        };
        reactionsRef.child(safeTrack).addValueEventListener(vListener);
        return vListener;
    }

    public void removeVibeReactionsListener(@Nullable String trackKey, ValueEventListener listener) {
        if (listener != null) {
            String safeTrack = (trackKey != null && !trackKey.trim().isEmpty()) ? trackKey.trim() : "global_idle";
            reactionsRef.child(safeTrack).removeEventListener(listener);
        }
    }

    public void submitTableCall(TableCallModel call) {
        DatabaseReference newRef = callsRef.push();
        call.setFirebaseKey(newRef.getKey());
        if (call.getTimestamp() == 0) {
            call.setTimestamp(System.currentTimeMillis());
        }
        newRef.setValue(call);
    }

    public ValueEventListener listenToActiveTableCalls(TableCallListener listener) {
        ValueEventListener callListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<TableCallModel> active = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    TableCallModel c = child.getValue(TableCallModel.class);
                    if (c != null && !c.isResolved()) {
                        c.setFirebaseKey(child.getKey());
                        active.add(c);
                    }
                }
                Collections.sort(active, (a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));
                listener.onActiveCallsUpdated(active);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        };
        callsRef.addValueEventListener(callListener);
        return callListener;
    }

    public void removeTableCallsListener(ValueEventListener listener) {
        if (listener != null) {
            callsRef.removeEventListener(listener);
        }
    }

    public void resolveTableCall(String firebaseKey) {
        if (firebaseKey != null) {
            callsRef.child(firebaseKey).removeValue();
        }
    }

    private void seedDefaultMenu() {
        List<MenuItemModel> defaults = new ArrayList<>();
        defaults.add(new MenuItemModel(1, "Es Kopi Susu Gula Aren", "Coffee", 24000,
                "Espresso house blend, susu creamy, dan gula aren organik",
                "https://images.unsplash.com/photo-1517701550927-30cf4ba1dba5?w=400", "#D97706", true));
        defaults.add(new MenuItemModel(2, "Caramel Macchiato", "Coffee", 29000,
                "Espresso lembut dengan sirup vanilla dan saus karamel",
                "https://images.unsplash.com/photo-1485808191679-5f86510681a2?w=400", "#B45309", true));
        defaults.add(new MenuItemModel(3, "Americano Iced", "Coffee", 21000,
                "Double shot arabica segar dengan es batu kristal",
                "https://images.unsplash.com/photo-1551030173-122aabc4489c?w=400", "#78350F", true));
        defaults.add(new MenuItemModel(4, "Matcha Latte Ceremonial", "Non-Coffee", 28000,
                "Bubuk matcha Jepang autentik dengan susu segar",
                "https://images.unsplash.com/photo-1515823064-d6e0c04616a7?w=400", "#1DB954", true));
        defaults.add(new MenuItemModel(5, "Lychee Iced Tea", "Non-Coffee", 22000,
                "Teh melati dingin segar dengan potongan buah leci asli",
                "https://images.unsplash.com/photo-1556679343-c7306c1976bc?w=400", "#06B6D4", true));
        defaults.add(new MenuItemModel(6, "Butter Croissant", "Snack", 25000,
                "Pastry renyah hangat dengan butter Prancis",
                "https://images.unsplash.com/photo-1555507036-ab1f4038808a?w=400", "#F59E0B", true));
        defaults.add(new MenuItemModel(7, "Truffle French Fries", "Snack", 26000,
                "Kentang goreng renyah dengan aroma truffle dan keju parmesan",
                "https://images.unsplash.com/photo-1573080496219-bb080dd4f877?w=400", "#EAB308", true));
        defaults.add(new MenuItemModel(8, "Chicken Katsu Rice Bowl", "Main Course", 38000,
                "Nasi hangat dengan ayam katsu renyah dan saus teriyaki",
                "https://images.unsplash.com/photo-1569718212165-3a8278d5f624?w=400", "#EF4444", true));

        for (MenuItemModel item : defaults) {
            menuRef.push().setValue(item);
        }
    }
}
