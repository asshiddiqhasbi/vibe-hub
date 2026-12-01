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
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.vibehub.adapter.HistoryAdapter;
import com.example.vibehub.adapter.QueueAdapter;
import com.example.vibehub.adapter.SongCatalogAdapter;
import com.example.vibehub.database.DatabaseHelper;
import com.example.vibehub.model.QueueRequestModel;
import com.example.vibehub.model.SongModel;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.Locale;

public class PengunjungActivity extends AppCompatActivity {

    public static final String PREFS_NAME = "VibeHubPrefs";
    public static final String KEY_USER_NAME = "visitor_name";
    public static final String KEY_TABLE_NUM = "table_number";

    private DatabaseHelper db;
    private SharedPreferences prefs;

    // Header
    private ImageButton btnBackRole;
    private TextView tvHeaderTableInfo;

    // Tabs
    private LinearLayout tabQueue, tabCatalog, tabHistory;
    private BottomNavigationView bottomNavPengunjung;
    private FloatingActionButton fabRequest;

    // Tab 1: Queue + Now Playing
    private TextView tvNpTitle, tvNpArtist, tvNpElapsed, tvNpDuration, btnSimNext, tvQueueCount, tvEmptyQueue;
    private ProgressBar progressNowPlaying;
    private EditText etSearchQueue;
    private RecyclerView rvQueue;
    private QueueAdapter queueAdapter;
    private final ArrayList<QueueRequestModel> allQueuedList = new ArrayList<>();
    private final ArrayList<QueueRequestModel> displayedQueueList = new ArrayList<>();
    private QueueRequestModel currentPlaying;

    // Playback simulation timer
    private final Handler playbackHandler = new Handler(Looper.getMainLooper());
    private int elapsedSeconds = 45;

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
                    advanceToNextTrack();
                } else {
                    updateNowPlayingProgressUI();
                }
            }
            playbackHandler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pengunjung);

        db = new DatabaseHelper(this);
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        initViews();
        setupRecyclerViews();
        setupListeners();
        loadSessionData();
        refreshAllData();

        playbackHandler.postDelayed(playbackTicker, 1000);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshAllData();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        playbackHandler.removeCallbacks(playbackTicker);
    }

    private void initViews() {
        btnBackRole = findViewById(R.id.btnBackRole);
        tvHeaderTableInfo = findViewById(R.id.tvHeaderTableInfo);

        tabQueue = findViewById(R.id.tabQueue);
        tabCatalog = findViewById(R.id.tabCatalog);
        tabHistory = findViewById(R.id.tabHistory);
        bottomNavPengunjung = findViewById(R.id.bottomNavPengunjung);
        fabRequest = findViewById(R.id.fabRequest);

        // Tab 1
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

        // Tab 2
        etSearchCatalog = findViewById(R.id.etSearchCatalog);
        chipGroupGenre = findViewById(R.id.chipGroupGenre);
        rvCatalog = findViewById(R.id.rvCatalog);

        // Tab 3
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
                db.toggleUpvote(item);
                refreshQueueData();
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
                db.deleteRequest(item.getId());
                Toast.makeText(PengunjungActivity.this, "Request lagu dibatalkan", Toast.LENGTH_SHORT).show();
                refreshAllData();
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

        bottomNavPengunjung.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            tabQueue.setVisibility(id == R.id.nav_queue ? View.VISIBLE : View.GONE);
            tabCatalog.setVisibility(id == R.id.nav_catalog ? View.VISIBLE : View.GONE);
            tabHistory.setVisibility(id == R.id.nav_history ? View.VISIBLE : View.GONE);
            fabRequest.setVisibility(id == R.id.nav_history ? View.GONE : View.VISIBLE);
            return true;
        });

        fabRequest.setOnClickListener(v -> {
            Intent intent = new Intent(PengunjungActivity.this, FormRequestActivity.class);
            startActivity(intent);
        });

        btnSimNext.setOnClickListener(v -> advanceToNextTrack());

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
            String name = etSessionName.getText().toString().trim();
            String table = etSessionTable.getText().toString().trim();
            if (name.isEmpty() || table.isEmpty()) {
                Toast.makeText(this, "Nama dan nomor meja wajib diisi", Toast.LENGTH_SHORT).show();
                return;
            }
            prefs.edit().putString(KEY_USER_NAME, name).putString(KEY_TABLE_NUM, table).apply();
            updateHeaderSession(name, table);
            Toast.makeText(this, "Sesi meja berhasil disimpan", Toast.LENGTH_SHORT).show();
        });

        btnResetDemo.setOnClickListener(v -> {
            db.resetAndSeedDemoData();
            elapsedSeconds = 0;
            refreshAllData();
            Toast.makeText(this, "Data demo antrean kafe direset", Toast.LENGTH_SHORT).show();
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

    private void refreshAllData() {
        refreshNowPlaying();
        refreshQueueData();
        refreshCatalogData();
        refreshHistoryData();
    }

    private void refreshNowPlaying() {
        currentPlaying = db.getNowPlayingRequest();
        if (currentPlaying != null) {
            tvNpTitle.setText(currentPlaying.getSongTitle());
            tvNpArtist.setText(currentPlaying.getArtist() + " • " + currentPlaying.getTableNumber() + " (" + currentPlaying.getRequesterName() + ")");
            tvNpDuration.setText(currentPlaying.getFormattedDuration());
            updateNowPlayingProgressUI();
        } else {
            tvNpTitle.setText("Belum Ada Lagu Diputar");
            tvNpArtist.setText("Pilih lagu dari katalog untuk memutar");
            tvNpElapsed.setText("00:00");
            tvNpDuration.setText("00:00");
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

    private void advanceToNextTrack() {
        QueueRequestModel next = db.advanceNextTrack();
        elapsedSeconds = 0;
        refreshAllData();
        if (next != null) {
            Toast.makeText(this, "Memutar selanjutnya: " + next.getSongTitle(), Toast.LENGTH_SHORT).show();
        }
    }

    private void refreshQueueData() {
        allQueuedList.clear();
        allQueuedList.addAll(db.getQueuedRequestsOrderedByVote());
        filterQueue(etSearchQueue.getText().toString());
    }

    private void filterQueue(String query) {
        displayedQueueList.clear();
        String q = query.trim().toLowerCase(Locale.getDefault());
        for (QueueRequestModel item : allQueuedList) {
            if (q.isEmpty()
                    || item.getSongTitle().toLowerCase(Locale.getDefault()).contains(q)
                    || item.getArtist().toLowerCase(Locale.getDefault()).contains(q)
                    || item.getTableNumber().toLowerCase(Locale.getDefault()).contains(q)
                    || item.getRequesterName().toLowerCase(Locale.getDefault()).contains(q)) {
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

    private void refreshHistoryData() {
        historyList.clear();
        historyList.addAll(db.getMyRequests());
        historyAdapter.notifyDataSetChanged();
        tvEmptyHistory.setVisibility(historyList.isEmpty() ? View.VISIBLE : View.GONE);
        rvHistory.setVisibility(historyList.isEmpty() ? View.GONE : View.VISIBLE);
    }
}
