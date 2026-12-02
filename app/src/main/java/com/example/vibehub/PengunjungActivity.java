package com.example.vibehub;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.vibehub.adapter.HistoryAdapter;
import com.example.vibehub.adapter.QueueAdapter;
import com.example.vibehub.adapter.SongCatalogAdapter;
import com.example.vibehub.database.DatabaseHelper;
import com.example.vibehub.database.FirebaseRepository;
import com.example.vibehub.model.QueueRequestModel;
import com.example.vibehub.model.SongModel;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class PengunjungActivity extends AppCompatActivity {

    public static final String PREFS_NAME = "VibeHubPrefs";
    public static final String KEY_USER_NAME = "visitor_name";
    public static final String KEY_TABLE_NUM = "table_number";
    private static final String KEY_UPVOTED_SET = "upvoted_firebase_keys";

    private DatabaseHelper db;
    private FirebaseRepository firebaseRepo;
    private ValueEventListener queueListener;
    private ValueEventListener catalogListener;
    private ValueEventListener requestStatusListener;
    private SharedPreferences prefs;

    // Header
    private ImageButton btnBackRole;
    private TextView tvHeaderTableInfo, btnVisitorLogout, bannerRequestClosed;
    private boolean isAcceptingRequests = true;

    // Tabs
    private LinearLayout tabQueue, tabCatalog, tabHistory;
    private BottomNavigationView bottomNavPengunjung;
    private FloatingActionButton fabRequest;

    // Tab 1: Queue + Now Playing
    private ImageView ivNpCover, ivNpPlaceholder;
    private TextView tvNpTitle, tvNpArtist, tvNpElapsed, tvNpDuration, btnSimNext, tvQueueCount, tvEmptyQueue;
    private ProgressBar progressNowPlaying;
    private EditText etSearchQueue;
    private RecyclerView rvQueue;
    private QueueAdapter queueAdapter;
    private final ArrayList<QueueRequestModel> allQueuedList = new ArrayList<>();
    private final ArrayList<QueueRequestModel> displayedQueueList = new ArrayList<>();
    private final ArrayList<QueueRequestModel> allCloudItems = new ArrayList<>();
    private QueueRequestModel currentPlaying;
    private String lastPlayingKey = "";

    // Playback progress ticker
    private final Handler playbackHandler = new Handler(Looper.getMainLooper());
    private int elapsedSeconds = 0;

    // Tab 2: Catalog
    private EditText etSearchCatalog;
    private ChipGroup chipGroupGenre;
    private RecyclerView rvCatalog;
    private SongCatalogAdapter catalogAdapter;
    private final ArrayList<SongModel> allSongsList = new ArrayList<>();
    private final ArrayList<SongModel> displayedSongsList = new ArrayList<>();
    private String selectedGenre = "Semua";

    // Tab 3: History & Session
    private EditText etSessionName, etSessionTable;
    private MaterialButton btnSaveSession, btnResetDemo;
    private RecyclerView rvHistory;
    private TextView tvEmptyHistory;
    private HistoryAdapter historyAdapter;
    private final ArrayList<QueueRequestModel> historyList = new ArrayList<>();

    private final Runnable playbackTicker = new Runnable() {
        @Override
        public void run() {
            if (currentPlaying != null && currentPlaying.getDurationSeconds() > 0) {
                elapsedSeconds++;
                if (elapsedSeconds >= currentPlaying.getDurationSeconds()) {
                    elapsedSeconds = 0;
                }
                updateNowPlayingProgressUI();
            }
            playbackHandler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pengunjung);

        db = new DatabaseHelper(this);
        firebaseRepo = new FirebaseRepository();
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        initViews();
        setupRecyclerViews();
        setupListeners();
        loadSessionData();
        refreshCatalogData();

        playbackHandler.postDelayed(playbackTicker, 1000);
    }

    @Override
    protected void onStart() {
        super.onStart();
        attachFirebaseListener();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (queueListener != null) {
            firebaseRepo.removeListener(queueListener);
            queueListener = null;
        }
        if (catalogListener != null) {
            firebaseRepo.removeCatalogListener(catalogListener);
            catalogListener = null;
        }
        if (requestStatusListener != null) {
            firebaseRepo.removeRequestStatusListener(requestStatusListener);
            requestStatusListener = null;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        playbackHandler.removeCallbacks(playbackTicker);
    }

    private void attachFirebaseListener() {
        if (requestStatusListener == null) {
            requestStatusListener = firebaseRepo.listenToRequestStatus(isOpen -> runOnUiThread(() -> {
                isAcceptingRequests = isOpen;
                bannerRequestClosed.setVisibility(isOpen ? View.GONE : View.VISIBLE);
                int selectedNav = bottomNavPengunjung.getSelectedItemId();
                fabRequest.setVisibility((isOpen && selectedNav != R.id.nav_history) ? View.VISIBLE : View.GONE);
            }));
        }
        if (catalogListener == null) {
            catalogListener = firebaseRepo.listenToCatalog(new FirebaseRepository.CatalogListener() {
                @Override
                public void onCatalogUpdated(List<SongModel> songs) {
                    allSongsList.clear();
                    allSongsList.addAll(songs);
                    runOnUiThread(() -> filterCatalog());
                }

                @Override
                public void onError(String message) {}
            });
        }
        if (queueListener != null) return;
        queueListener = firebaseRepo.listenToQueue(new FirebaseRepository.QueueListener() {
            @Override
            public void onQueueUpdated(QueueRequestModel nowPlaying,
                                       List<QueueRequestModel> queuedList,
                                       List<QueueRequestModel> allItems) {
                String myTable = prefs.getString(KEY_TABLE_NUM, "Meja 04").trim();
                Set<String> upvotedKeys = getUpvotedKeys();

                // Tandai item milikku & status upvote lokal
                for (QueueRequestModel item : allItems) {
                    boolean mine = item.getTableNumber() != null
                            && item.getTableNumber().trim().equalsIgnoreCase(myTable);
                    item.setMyRequest(mine);
                    item.setUpvotedByMe(item.getFirebaseKey() != null && upvotedKeys.contains(item.getFirebaseKey()));
                }

                currentPlaying = nowPlaying;
                if (currentPlaying != null && currentPlaying.getFirebaseKey() != null
                        && !currentPlaying.getFirebaseKey().equals(lastPlayingKey)) {
                    lastPlayingKey = currentPlaying.getFirebaseKey();
                    elapsedSeconds = 0;
                }

                allQueuedList.clear();
                allQueuedList.addAll(queuedList);

                allCloudItems.clear();
                allCloudItems.addAll(allItems);

                runOnUiThread(() -> {
                    refreshNowPlaying();
                    filterQueue(etSearchQueue.getText().toString());
                    refreshHistoryFromCloud();
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> Toast.makeText(PengunjungActivity.this,
                        "Koneksi Firebase: " + message, Toast.LENGTH_SHORT).show());
            }
        });
    }

    private Set<String> getUpvotedKeys() {
        return new HashSet<>(prefs.getStringSet(KEY_UPVOTED_SET, new HashSet<>()));
    }

    private void toggleLocalUpvotedKey(String key, boolean add) {
        Set<String> set = getUpvotedKeys();
        if (add) set.add(key);
        else set.remove(key);
        prefs.edit().putStringSet(KEY_UPVOTED_SET, set).apply();
    }

    private void initViews() {
        btnBackRole = findViewById(R.id.btnBackRole);
        tvHeaderTableInfo = findViewById(R.id.tvHeaderTableInfo);
        btnVisitorLogout = findViewById(R.id.btnVisitorLogout);
        bannerRequestClosed = findViewById(R.id.bannerRequestClosed);

        tabQueue = findViewById(R.id.tabQueue);
        tabCatalog = findViewById(R.id.tabCatalog);
        tabHistory = findViewById(R.id.tabHistory);
        bottomNavPengunjung = findViewById(R.id.bottomNavPengunjung);
        fabRequest = findViewById(R.id.fabRequest);

        ivNpCover = findViewById(R.id.ivNpCover);
        ivNpPlaceholder = findViewById(R.id.ivNpPlaceholder);
        tvNpTitle = findViewById(R.id.tvNpTitle);
        tvNpArtist = findViewById(R.id.tvNpArtist);
        tvNpElapsed = findViewById(R.id.tvNpElapsed);
        tvNpDuration = findViewById(R.id.tvNpDuration);
        btnSimNext = findViewById(R.id.btnSimNext);
        progressNowPlaying = findViewById(R.id.progressNowPlaying);
        etSearchQueue = findViewById(R.id.etSearchQueue);
        tvQueueCount = findViewById(R.id.tvQueueCount);
        rvQueue = findViewById(R.id.rvQueue);
        tvEmptyQueue = findViewById(R.id.tvEmptyQueue);

        etSearchCatalog = findViewById(R.id.etSearchCatalog);
        chipGroupGenre = findViewById(R.id.chipGroupGenre);
        rvCatalog = findViewById(R.id.rvCatalog);

        etSessionName = findViewById(R.id.etSessionName);
        etSessionTable = findViewById(R.id.etSessionTable);
        btnSaveSession = findViewById(R.id.btnSaveSession);
        btnResetDemo = findViewById(R.id.btnResetDemo);
        rvHistory = findViewById(R.id.rvHistory);
        tvEmptyHistory = findViewById(R.id.tvEmptyHistory);
    }

    private void setupRecyclerViews() {
        rvQueue.setLayoutManager(new LinearLayoutManager(this));
        queueAdapter = new QueueAdapter(this, displayedQueueList, new QueueAdapter.OnQueueInteractionListener() {
            @Override
            public void onUpvoteClick(QueueRequestModel item, int position) {
                if (item.getFirebaseKey() == null) return;
                boolean addVote = !item.isUpvotedByMe();
                toggleLocalUpvotedKey(item.getFirebaseKey(), addVote);
                firebaseRepo.toggleUpvote(item.getFirebaseKey(), addVote);
            }

            @Override
            public void onItemClick(QueueRequestModel item) {
                Intent intent = new Intent(PengunjungActivity.this, DetailRequestActivity.class);
                intent.putExtra("request_item", item);
                startActivity(intent);
            }
        });
        rvQueue.setAdapter(queueAdapter);

        rvCatalog.setLayoutManager(new LinearLayoutManager(this));
        catalogAdapter = new SongCatalogAdapter(this, displayedSongsList, song -> {
            if (!isAcceptingRequests) {
                Toast.makeText(this, "Request lagu sedang ditutup sementara oleh Barista", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(PengunjungActivity.this, FormRequestActivity.class);
            intent.putExtra("selected_song", song);
            startActivity(intent);
        });
        rvCatalog.setAdapter(catalogAdapter);

        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        historyAdapter = new HistoryAdapter(this, historyList, new HistoryAdapter.OnHistoryActionListener() {
            @Override
            public void onEditClick(QueueRequestModel item) {
                Intent intent = new Intent(PengunjungActivity.this, FormRequestActivity.class);
                intent.putExtra("edit_request", item);
                startActivity(intent);
            }

            @Override
            public void onDeleteClick(QueueRequestModel item) {
                firebaseRepo.deleteRequest(item.getFirebaseKey());
                Toast.makeText(PengunjungActivity.this, "Request lagu dibatalkan", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onItemClick(QueueRequestModel item) {
                Intent intent = new Intent(PengunjungActivity.this, DetailRequestActivity.class);
                intent.putExtra("request_item", item);
                startActivity(intent);
            }
        });
        rvHistory.setAdapter(historyAdapter);
    }

    private void setupListeners() {
        btnBackRole.setOnClickListener(v -> finish());

        tvHeaderTableInfo.setOnClickListener(v -> {
            startActivity(new Intent(PengunjungActivity.this, VisitorCheckInActivity.class));
        });

        btnVisitorLogout.setOnClickListener(v -> {
            prefs.edit().putBoolean(VisitorCheckInActivity.KEY_VISITOR_CHECKED_IN, false).apply();
            Toast.makeText(this, "Checkout meja berhasil", Toast.LENGTH_SHORT).show();
            finish();
        });

        bottomNavPengunjung.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            tabQueue.setVisibility(id == R.id.nav_queue ? View.VISIBLE : View.GONE);
            tabCatalog.setVisibility(id == R.id.nav_catalog ? View.VISIBLE : View.GONE);
            tabHistory.setVisibility(id == R.id.nav_history ? View.VISIBLE : View.GONE);
            fabRequest.setVisibility((isAcceptingRequests && id != R.id.nav_history) ? View.VISIBLE : View.GONE);
            return true;
        });

        fabRequest.setOnClickListener(v -> {
            Intent intent = new Intent(PengunjungActivity.this, FormRequestActivity.class);
            startActivity(intent);
        });

        btnSimNext.setOnClickListener(v -> {
            QueueRequestModel next = firebaseRepo.advanceNextTrack(currentPlaying, allQueuedList);
            if (next != null) {
                Toast.makeText(this, "Memajukan ke: " + next.getSongTitle(), Toast.LENGTH_SHORT).show();
            }
        });

        etSearchQueue.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterQueue(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        etSearchCatalog.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterCatalog();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        chipGroupGenre.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                selectedGenre = "Semua";
            } else {
                int checkedId = checkedIds.get(0);
                if (checkedId == R.id.chipIndoPop) selectedGenre = "Indo Pop";
                else if (checkedId == R.id.chipIndie) selectedGenre = "Indie";
                else if (checkedId == R.id.chipAkustik) selectedGenre = "Akustik";
                else if (checkedId == R.id.chipRnb) selectedGenre = "Chill / R&B";
                else selectedGenre = "Semua";
            }
            filterCatalog();
        });

        btnSaveSession.setOnClickListener(v -> {
            String table = etSessionTable.getText().toString().trim();
            if (table.isEmpty()) {
                Toast.makeText(this, "Nomor meja wajib diisi", Toast.LENGTH_SHORT).show();
                return;
            }
            String name = etSessionName.getText().toString().trim();
            if (name.isEmpty()) {
                name = "Tamu " + table;
                etSessionName.setText(name);
            }
            prefs.edit().putString(KEY_USER_NAME, name).putString(KEY_TABLE_NUM, table).apply();
            updateHeaderSession(name, table);
            refreshHistoryFromCloud();
            Toast.makeText(this, "Sesi meja berhasil disimpan", Toast.LENGTH_SHORT).show();
        });

        btnResetDemo.setOnClickListener(v -> {
            prefs.edit().remove(KEY_UPVOTED_SET).apply();
            firebaseRepo.resetDemoQueue();
            elapsedSeconds = 0;
            Toast.makeText(this, "Data demo antrean cloud direset", Toast.LENGTH_SHORT).show();
        });
    }

    private void loadSessionData() {
        String name = prefs.getString(KEY_USER_NAME, "Hasbi");
        String table = prefs.getString(KEY_TABLE_NUM, "Meja 04");
        etSessionName.setText(name);
        etSessionTable.setText(table);
        updateHeaderSession(name, table);
    }

    private void updateHeaderSession(String name, String table) {
        tvHeaderTableInfo.setText(table + " • " + name);
    }

    private void refreshNowPlaying() {
        if (currentPlaying != null) {
            tvNpTitle.setText(currentPlaying.getSongTitle());
            tvNpArtist.setText(currentPlaying.getArtist() + " • " + currentPlaying.getTableNumber() + " (" + currentPlaying.getRequesterName() + ")");
            tvNpDuration.setText(currentPlaying.getFormattedDuration());
            if (currentPlaying.getCoverUrl() != null && !currentPlaying.getCoverUrl().trim().isEmpty()) {
                ivNpCover.setVisibility(View.VISIBLE);
                ivNpPlaceholder.setVisibility(View.GONE);
                Glide.with(this).load(currentPlaying.getCoverUrl()).centerCrop().into(ivNpCover);
            } else {
                ivNpCover.setVisibility(View.GONE);
                ivNpPlaceholder.setVisibility(View.VISIBLE);
            }
            updateNowPlayingProgressUI();
        } else {
            tvNpTitle.setText("Belum Ada Lagu Diputar");
            tvNpArtist.setText("Menunggu Barista memutar lagu...");
            tvNpElapsed.setText("00:00");
            tvNpDuration.setText("00:00");
            ivNpCover.setVisibility(View.GONE);
            ivNpPlaceholder.setVisibility(View.VISIBLE);
            progressNowPlaying.setProgress(0);
        }
    }

    private void updateNowPlayingProgressUI() {
        if (currentPlaying == null || currentPlaying.getDurationSeconds() <= 0) return;
        int total = currentPlaying.getDurationSeconds();
        int pct = Math.min(100, (elapsedSeconds * 100) / total);
        progressNowPlaying.setProgress(pct);
        int mins = elapsedSeconds / 60;
        int secs = elapsedSeconds % 60;
        tvNpElapsed.setText(String.format(Locale.getDefault(), "%02d:%02d", mins, secs));
    }

    private void filterQueue(String query) {
        displayedQueueList.clear();
        String q = query.trim().toLowerCase(Locale.getDefault());
        for (QueueRequestModel item : allQueuedList) {
            if (q.isEmpty()
                    || (item.getSongTitle() != null && item.getSongTitle().toLowerCase(Locale.getDefault()).contains(q))
                    || (item.getArtist() != null && item.getArtist().toLowerCase(Locale.getDefault()).contains(q))
                    || (item.getTableNumber() != null && item.getTableNumber().toLowerCase(Locale.getDefault()).contains(q))
                    || (item.getRequesterName() != null && item.getRequesterName().toLowerCase(Locale.getDefault()).contains(q))) {
                displayedQueueList.add(item);
            }
        }
        queueAdapter.notifyDataSetChanged();
        tvQueueCount.setText(displayedQueueList.size() + " Lagu");
        tvEmptyQueue.setVisibility(displayedQueueList.isEmpty() ? View.VISIBLE : View.GONE);
        rvQueue.setVisibility(displayedQueueList.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void refreshCatalogData() {
        allSongsList.clear();
        allSongsList.addAll(db.getAllSongs());
        filterCatalog();
    }

    private void filterCatalog() {
        displayedSongsList.clear();
        String q = etSearchCatalog.getText().toString().trim().toLowerCase(Locale.getDefault());
        for (SongModel song : allSongsList) {
            boolean matchesGenre = selectedGenre.equals("Semua") || song.getGenre().equalsIgnoreCase(selectedGenre);
            boolean matchesQuery = q.isEmpty()
                    || song.getTitle().toLowerCase(Locale.getDefault()).contains(q)
                    || song.getArtist().toLowerCase(Locale.getDefault()).contains(q);
            if (matchesGenre && matchesQuery) {
                displayedSongsList.add(song);
            }
        }
        catalogAdapter.notifyDataSetChanged();
    }

    private void refreshHistoryFromCloud() {
        String myTable = prefs.getString(KEY_TABLE_NUM, "Meja 04").trim();
        historyList.clear();
        for (QueueRequestModel item : allCloudItems) {
            if (item.getTableNumber() != null && item.getTableNumber().trim().equalsIgnoreCase(myTable)) {
                item.setMyRequest(true);
                historyList.add(item);
            }
        }
        historyAdapter.notifyDataSetChanged();
        tvEmptyHistory.setVisibility(historyList.isEmpty() ? View.VISIBLE : View.GONE);
        rvHistory.setVisibility(historyList.isEmpty() ? View.GONE : View.VISIBLE);
    }
}
