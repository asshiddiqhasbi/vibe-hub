package com.example.vibehub;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.webkit.WebView;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.palette.graphics.Palette;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.example.vibehub.adapter.BaristaOrderAdapter;
import com.example.vibehub.adapter.CafeMenuAdapter;
import com.example.vibehub.adapter.HistoryAdapter;
import com.example.vibehub.adapter.QueueAdapter;
import com.example.vibehub.adapter.SongCatalogAdapter;
import com.example.vibehub.database.DatabaseHelper;
import com.example.vibehub.database.FirebaseRepository;
import com.example.vibehub.database.QrisPaymentHelper;
import com.example.vibehub.database.YouTubePlayerController;
import com.example.vibehub.database.YouTubeSearchHelper;
import com.example.vibehub.model.CafeOrderModel;
import com.example.vibehub.model.MenuItemModel;
import com.example.vibehub.model.PlaybackStateModel;
import com.example.vibehub.model.QueueRequestModel;
import com.example.vibehub.model.SongModel;
import com.example.vibehub.model.TableCallModel;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.database.ValueEventListener;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class PengunjungActivity extends AppCompatActivity {

    public static final String PREFS_NAME = "VibeHubPrefs";
    public static final String KEY_USER_NAME = "visitor_name";
    public static final String KEY_TABLE_NUM = "table_number";
    public static final String KEY_VISITOR_SESSION_ID = "visitor_session_id";
    public static final String KEY_SESSION_START_TIME = "visitor_session_start_time";
    public static final String KEY_PRIORITY_TOKENS = "visitor_priority_tokens";
    public static final String KEY_LAST_FREE_REQUEST_MS = "visitor_last_free_request_ms";
    public static final String KEY_LAST_TABLE_CALL_MS = "visitor_last_table_call_ms";
    public static final long FREE_REQUEST_COOLDOWN_MS = 2 * 60 * 1000L; // Cooldown 2 menit untuk request gratis
    public static final long TABLE_CALL_COOLDOWN_MS = 45 * 1000L; // Cooldown 45 detik untuk panggil layanan meja
    public static final long SESSION_TIMEOUT_MS = 10 * 60 * 1000L; // 10 menit
    private static final String KEY_UPVOTED_SET = "upvoted_firebase_keys";

    private DatabaseHelper db;
    private FirebaseRepository firebaseRepo;
    private ValueEventListener queueListener;
    private ValueEventListener catalogListener;
    private ValueEventListener requestStatusListener;
    private ValueEventListener playbackStateListener;
    private ValueEventListener menuListener;
    private ValueEventListener ordersListener;
    private ValueEventListener vibeReactionsListener;
    private String activeReactionTrackKey = null;
    private long lastVibeTapMs = 0L;
    private SharedPreferences prefs;
    private boolean isSessionRedirecting = false;
    private boolean keepAudioOnNextStop = false;

    // Header
    private ImageButton btnBackRole, btnPengunjungTheme;
    private TextView tvHeaderTableInfo, btnVisitorLogout, bannerRequestClosed;
    private boolean isAcceptingRequests = true;

    // Tabs
    private LinearLayout tabQueue, tabCatalog, tabMenu;
    private View tabHistory;
    private BottomNavigationView bottomNavPengunjung;
    private FloatingActionButton fabRequest;

    // Tab 1: Queue + Now Playing
    private LinearLayout layoutNowPlayingBg;
    private ImageView ivNpCover, ivNpPlaceholder;
    private TextView tvNpTitle, tvNpArtist, tvNpNotes, tvNpElapsed, tvNpDuration, tvQueueCount, tvEmptyQueue;
    private TextView tvNpStatusLabel, tvNpBadge, tvNpAudioToggle;
    private TextView btnVibeChill, btnVibeHype, btnVibeSoul;
    private ProgressBar progressNowPlaying;
    private WebView webViewPengunjungYt;
    private YouTubePlayerController pengunjungYtController;
    private MediaPlayer demoMediaPlayer;
    private boolean demoMediaPrepared = false;
    private String loadedDemoAudioUrl = "";
    private String loadedDemoYtId = "";
    private int pendingMediaSeekSec = 0;
    private boolean isHostPlaying = false;
    private boolean isAudioMuted = false;
    private PlaybackStateModel lastPlaybackState;
    private EditText etSearchQueue;
    private RecyclerView rvQueue;
    private QueueAdapter queueAdapter;
    private final ArrayList<QueueRequestModel> allQueuedList = new ArrayList<>();
    private final ArrayList<QueueRequestModel> displayedQueueList = new ArrayList<>();
    private final ArrayList<QueueRequestModel> allCloudItems = new ArrayList<>();
    private QueueRequestModel currentPlaying;
    private String lastPlayingKey = "";
    private String lastNpCoverUrl = "";

    // Playback progress ticker
    private final Handler playbackHandler = new Handler(Looper.getMainLooper());
    private int elapsedSeconds = 0;

    // Tab 2: Catalog
    private EditText etSearchCatalog;
    private ProgressBar progressSearchYouTube;
    private ChipGroup chipGroupGenre;
    private RecyclerView rvCatalog;
    private SongCatalogAdapter catalogAdapter;
    private final ArrayList<SongModel> allSongsList = new ArrayList<>();
    private final ArrayList<SongModel> displayedSongsList = new ArrayList<>();
    private String selectedGenre = "Semua";

    // Tab 3: Cafe Menu & Cart
    private EditText etSearchMenu;
    private ChipGroup chipGroupMenuCategory;
    private RecyclerView rvMenu;
    private MaterialCardView cardCartBar;
    private TextView tvCartCount, tvCartTotal, btnCheckoutCart;
    private CafeMenuAdapter menuAdapter;
    private final ArrayList<MenuItemModel> allMenuList = new ArrayList<>();
    private final ArrayList<MenuItemModel> displayedMenuList = new ArrayList<>();
    private final Map<String, Integer> cartMap = new HashMap<>();
    private String selectedMenuCategory = "Semua";

    // Tab 4: Digital Table Card, My Orders & History
    private TextView tvCardTableBadge, tvCardTableIdentity, tvStatMyRequests, tvEmptyHistory, tvMyOrdersHeader;
    private TextView btnCallBill, btnCallUtensils, btnCallStaff;
    private MaterialButton btnChangeTableTab, btnCheckoutTab;
    private RecyclerView rvMyOrders, rvHistory;
    private BaristaOrderAdapter myOrdersAdapter;
    private final ArrayList<CafeOrderModel> allOrdersList = new ArrayList<>();
    private final ArrayList<CafeOrderModel> myOrdersList = new ArrayList<>();
    private HistoryAdapter historyAdapter;
    private final ArrayList<QueueRequestModel> historyList = new ArrayList<>();

    private final Runnable playbackTicker = new Runnable() {
        @Override
        public void run() {
            if (isSessionExpired()) {
                handleSessionExpired();
                return;
            }
            if (currentPlaying != null && isHostPlaying && currentPlaying.getDurationSeconds() > 0) {
                elapsedSeconds++;
                if (elapsedSeconds >= currentPlaying.getDurationSeconds()) {
                    elapsedSeconds = currentPlaying.getDurationSeconds();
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
    protected void onResume() {
        super.onResume();
        keepAudioOnNextStop = false;
        if (isSessionExpired()) {
            handleSessionExpired();
            return;
        }
        loadSessionData();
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
        if (playbackStateListener != null) {
            firebaseRepo.removePlaybackStateListener(playbackStateListener);
            playbackStateListener = null;
        }
        if (menuListener != null) {
            firebaseRepo.removeMenuListener(menuListener);
            menuListener = null;
        }
        if (ordersListener != null) {
            firebaseRepo.removeOrdersListener(ordersListener);
            ordersListener = null;
        }
        if (vibeReactionsListener != null) {
            firebaseRepo.removeVibeReactionsListener(activeReactionTrackKey, vibeReactionsListener);
            vibeReactionsListener = null;
            activeReactionTrackKey = null;
        }
        if (!keepAudioOnNextStop || isFinishing()) {
            pauseLocalDemoAudio();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        playbackHandler.removeCallbacks(playbackTicker);
        releaseDemoMediaPlayer();
        if (pengunjungYtController != null) {
            pengunjungYtController.destroy();
            pengunjungYtController = null;
        }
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
        if (playbackStateListener == null) {
            playbackStateListener = firebaseRepo.listenToPlaybackState(state -> runOnUiThread(() -> {
                lastPlaybackState = state;
                applySyncedPlaybackState();
            }));
        }
        if (menuListener == null) {
            menuListener = firebaseRepo.listenToMenu(new FirebaseRepository.MenuListener() {
                @Override
                public void onMenuUpdated(List<MenuItemModel> items) {
                    allMenuList.clear();
                    for (MenuItemModel m : items) {
                        if (m.isAvailable()) allMenuList.add(m);
                    }
                    runOnUiThread(() -> {
                        filterMenu();
                        updateCartBarUI();
                    });
                }

                @Override
                public void onError(String message) {}
            });
        }
        if (ordersListener == null) {
            ordersListener = firebaseRepo.listenToOrders(new FirebaseRepository.OrderListener() {
                @Override
                public void onOrdersUpdated(List<CafeOrderModel> orders) {
                    allOrdersList.clear();
                    allOrdersList.addAll(orders);
                    runOnUiThread(() -> refreshMyOrdersUI());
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
                String mySessionId = prefs.getString(KEY_VISITOR_SESSION_ID, "").trim();
                Set<String> upvotedKeys = getUpvotedKeys();

                for (QueueRequestModel item : allItems) {
                    boolean mine = !mySessionId.isEmpty()
                            && item.getSessionId() != null
                            && mySessionId.equals(item.getSessionId().trim());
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
                    applySyncedPlaybackState();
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
        btnPengunjungTheme = findViewById(R.id.btnPengunjungTheme);
        tvHeaderTableInfo = findViewById(R.id.tvHeaderTableInfo);
        btnVisitorLogout = findViewById(R.id.btnVisitorLogout);
        bannerRequestClosed = findViewById(R.id.bannerRequestClosed);

        tabQueue = findViewById(R.id.tabQueue);
        tabCatalog = findViewById(R.id.tabCatalog);
        tabMenu = findViewById(R.id.tabMenu);
        tabHistory = findViewById(R.id.tabHistory);
        bottomNavPengunjung = findViewById(R.id.bottomNavPengunjung);
        fabRequest = findViewById(R.id.fabRequest);

        layoutNowPlayingBg = findViewById(R.id.layoutNowPlayingBg);
        ivNpCover = findViewById(R.id.ivNpCover);
        ivNpPlaceholder = findViewById(R.id.ivNpPlaceholder);
        tvNpTitle = findViewById(R.id.tvNpTitle);
        tvNpArtist = findViewById(R.id.tvNpArtist);
        tvNpNotes = findViewById(R.id.tvNpNotes);
        tvNpElapsed = findViewById(R.id.tvNpElapsed);
        tvNpDuration = findViewById(R.id.tvNpDuration);
        tvNpStatusLabel = findViewById(R.id.tvNpStatusLabel);
        tvNpBadge = findViewById(R.id.tvNpBadge);
        tvNpAudioToggle = findViewById(R.id.tvNpAudioToggle);
        btnVibeChill = findViewById(R.id.btnVibeChill);
        btnVibeHype = findViewById(R.id.btnVibeHype);
        btnVibeSoul = findViewById(R.id.btnVibeSoul);
        progressNowPlaying = findViewById(R.id.progressNowPlaying);
        webViewPengunjungYt = findViewById(R.id.webViewPengunjungYt);
        if (webViewPengunjungYt != null) {
            pengunjungYtController = new YouTubePlayerController(webViewPengunjungYt, new YouTubePlayerController.Listener() {
                @Override public void onPlayingStateChanged(boolean playing) {}
                @Override public void onProgress(int currentSec, int durationSec) {}
                @Override public void onEnded() {}
                @Override public void onError(int errorCode) {}
            });
        }
        etSearchQueue = findViewById(R.id.etSearchQueue);
        tvQueueCount = findViewById(R.id.tvQueueCount);
        rvQueue = findViewById(R.id.rvQueue);
        tvEmptyQueue = findViewById(R.id.tvEmptyQueue);

        etSearchCatalog = findViewById(R.id.etSearchCatalog);
        progressSearchYouTube = findViewById(R.id.progressSearchYouTube);
        chipGroupGenre = findViewById(R.id.chipGroupGenre);
        rvCatalog = findViewById(R.id.rvCatalog);

        etSearchMenu = findViewById(R.id.etSearchMenu);
        chipGroupMenuCategory = findViewById(R.id.chipGroupMenuCategory);
        rvMenu = findViewById(R.id.rvMenu);
        cardCartBar = findViewById(R.id.cardCartBar);
        tvCartCount = findViewById(R.id.tvCartCount);
        tvCartTotal = findViewById(R.id.tvCartTotal);
        btnCheckoutCart = findViewById(R.id.btnCheckoutCart);

        tvCardTableBadge = findViewById(R.id.tvCardTableBadge);
        tvCardTableIdentity = findViewById(R.id.tvCardTableIdentity);
        tvStatMyRequests = findViewById(R.id.tvStatMyRequests);
        btnChangeTableTab = findViewById(R.id.btnChangeTableTab);
        btnCheckoutTab = findViewById(R.id.btnCheckoutTab);
        btnCallBill = findViewById(R.id.btnCallBill);
        btnCallUtensils = findViewById(R.id.btnCallUtensils);
        btnCallStaff = findViewById(R.id.btnCallStaff);
        tvMyOrdersHeader = findViewById(R.id.tvMyOrdersHeader);
        rvMyOrders = findViewById(R.id.rvMyOrders);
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
                keepAudioOnNextStop = true;
                Intent intent = new Intent(PengunjungActivity.this, DetailRequestActivity.class);
                intent.putExtra("request_item", item);
                startActivity(intent);
            }
        });
        rvQueue.setAdapter(queueAdapter);

        rvCatalog.setLayoutManager(new LinearLayoutManager(this));
        catalogAdapter = new SongCatalogAdapter(this, displayedSongsList, this::openFormRequestForSong);
        rvCatalog.setAdapter(catalogAdapter);

        rvMenu.setLayoutManager(new LinearLayoutManager(this));
        menuAdapter = new CafeMenuAdapter(this, displayedMenuList, cartMap, (item, newQty) -> {
            String key = item.getFirebaseKey() != null ? item.getFirebaseKey() : String.valueOf(item.getId());
            if (newQty <= 0) {
                cartMap.remove(key);
            } else {
                cartMap.put(key, newQty);
            }
            menuAdapter.notifyDataSetChanged();
            updateCartBarUI();
        });
        rvMenu.setAdapter(menuAdapter);

        rvMyOrders.setLayoutManager(new LinearLayoutManager(this));
        myOrdersAdapter = new BaristaOrderAdapter(this, myOrdersList, false, null);
        rvMyOrders.setAdapter(myOrdersAdapter);

        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        historyAdapter = new HistoryAdapter(this, historyList, new HistoryAdapter.OnHistoryActionListener() {
            @Override
            public void onEditClick(QueueRequestModel item) {
                keepAudioOnNextStop = true;
                Intent intent = new Intent(PengunjungActivity.this, FormRequestActivity.class);
                intent.putExtra("edit_request", item);
                startActivity(intent);
            }

            @Override
            public void onDeleteClick(QueueRequestModel item) {
                new MaterialAlertDialogBuilder(PengunjungActivity.this)
                        .setTitle("Batalkan Request?")
                        .setMessage("Lagu \"" + item.getSongTitle() + "\" akan dihapus dari antrean kafe.")
                        .setPositiveButton("Ya, Batalkan", (dialog, which) -> {
                            firebaseRepo.deleteRequest(item.getFirebaseKey());
                            Toast.makeText(PengunjungActivity.this, "Request lagu dibatalkan", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("Tidak", null)
                        .show();
            }

            @Override
            public void onItemClick(QueueRequestModel item) {
                keepAudioOnNextStop = true;
                Intent intent = new Intent(PengunjungActivity.this, DetailRequestActivity.class);
                intent.putExtra("request_item", item);
                startActivity(intent);
            }
        });
        rvHistory.setAdapter(historyAdapter);
    }

    private void openFormRequestForSong(SongModel song) {
        if (!isAcceptingRequests) {
            Toast.makeText(this, "Request lagu sedang ditutup sementara oleh Barista", Toast.LENGTH_SHORT).show();
            return;
        }
        keepAudioOnNextStop = true;
        Intent intent = new Intent(PengunjungActivity.this, FormRequestActivity.class);
        intent.putExtra("selected_song", song);
        startActivity(intent);
    }

    private void setupListeners() {
        btnBackRole.setOnClickListener(v -> finish());
        if (btnPengunjungTheme != null) {
            btnPengunjungTheme.setImageResource(
                    ThemeHelper.isDarkActive(this) ? R.drawable.ic_theme_sun : R.drawable.ic_theme_moon);
            btnPengunjungTheme.setOnClickListener(v -> ThemeHelper.toggleTheme(this));
        }

        tvHeaderTableInfo.setOnClickListener(v ->
                startActivity(new Intent(PengunjungActivity.this, VisitorCheckInActivity.class)));

        btnChangeTableTab.setOnClickListener(v ->
                startActivity(new Intent(PengunjungActivity.this, VisitorCheckInActivity.class)));

        btnVisitorLogout.setOnClickListener(v -> confirmCheckout());
        btnCheckoutTab.setOnClickListener(v -> confirmCheckout());

        if (tvNpAudioToggle != null) {
            tvNpAudioToggle.setOnClickListener(v -> {
                isAudioMuted = !isAudioMuted;
                tvNpAudioToggle.setText(isAudioMuted ? "Mute" : "Audio: ON");
                tvNpAudioToggle.setTextColor(ContextCompat.getColor(
                        this, isAudioMuted ? R.color.vh_text_muted : R.color.vh_text_primary));
                if (demoMediaPlayer != null) {
                    float vol = isAudioMuted ? 0f : 1f;
                    try { demoMediaPlayer.setVolume(vol, vol); } catch (IllegalStateException ignored) {}
                }
                if (pengunjungYtController != null) {
                    pengunjungYtController.setMuted(isAudioMuted);
                }
            });
        }

        bottomNavPengunjung.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            tabQueue.setVisibility(id == R.id.nav_queue ? View.VISIBLE : View.GONE);
            tabCatalog.setVisibility(id == R.id.nav_catalog ? View.VISIBLE : View.GONE);
            tabMenu.setVisibility(id == R.id.nav_menu ? View.VISIBLE : View.GONE);
            tabHistory.setVisibility(id == R.id.nav_history ? View.VISIBLE : View.GONE);
            boolean showFab = isAcceptingRequests && (id == R.id.nav_queue || id == R.id.nav_catalog);
            fabRequest.setVisibility(showFab ? View.VISIBLE : View.GONE);
            return true;
        });

        etSearchMenu.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterMenu();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        chipGroupMenuCategory.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                selectedMenuCategory = "Semua";
            } else {
                int cid = checkedIds.get(0);
                if (cid == R.id.chipMenuCoffee) selectedMenuCategory = "Coffee";
                else if (cid == R.id.chipMenuNonCoffee) selectedMenuCategory = "Non-Coffee";
                else if (cid == R.id.chipMenuSnack) selectedMenuCategory = "Snack";
                else if (cid == R.id.chipMenuMain) selectedMenuCategory = "Main Course";
                else selectedMenuCategory = "Semua";
            }
            filterMenu();
        });

        btnCheckoutCart.setOnClickListener(v -> showCheckoutOrderDialog());

        if (btnVibeChill != null) btnVibeChill.setOnClickListener(v -> triggerVibeReaction(v, "chill"));
        if (btnVibeHype != null) btnVibeHype.setOnClickListener(v -> triggerVibeReaction(v, "hype"));
        if (btnVibeSoul != null) btnVibeSoul.setOnClickListener(v -> triggerVibeReaction(v, "soul"));

        if (btnCallBill != null) btnCallBill.setOnClickListener(v -> triggerTableCall("Minta Bill"));
        if (btnCallUtensils != null) btnCallUtensils.setOnClickListener(v -> triggerTableCall("Tisu & Alat Makan"));
        if (btnCallStaff != null) btnCallStaff.setOnClickListener(v -> triggerTableCall("Panggil Staf Kafe"));

        fabRequest.setOnClickListener(v -> {
            keepAudioOnNextStop = true;
            startActivity(new Intent(PengunjungActivity.this, FormRequestActivity.class));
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
    }

    private void confirmCheckout() {
        String table = prefs.getString(KEY_TABLE_NUM, "Meja 04");
        new MaterialAlertDialogBuilder(this)
                .setTitle("Keluar dari " + table + "?")
                .setMessage("Sesi meja kamu akan diakhiri dan kamu bisa check-in ulang nanti.")
                .setPositiveButton("Keluar", (dialog, which) -> {
                    prefs.edit()
                            .putBoolean(VisitorCheckInActivity.KEY_VISITOR_CHECKED_IN, false)
                            .remove(KEY_SESSION_START_TIME)
                            .remove(KEY_VISITOR_SESSION_ID)
                            .apply();
                    Toast.makeText(this, "Checkout meja berhasil. Sesi direset.", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private boolean isSessionExpired() {
        boolean isCheckedIn = prefs.getBoolean(VisitorCheckInActivity.KEY_VISITOR_CHECKED_IN, false);
        long sessionStart = prefs.getLong(KEY_SESSION_START_TIME, 0L);
        if (!isCheckedIn || sessionStart <= 0L) return true;
        return (System.currentTimeMillis() - sessionStart) >= SESSION_TIMEOUT_MS;
    }

    private void handleSessionExpired() {
        if (isSessionRedirecting) return;
        isSessionRedirecting = true;
        playbackHandler.removeCallbacks(playbackTicker);
        prefs.edit()
                .putBoolean(VisitorCheckInActivity.KEY_VISITOR_CHECKED_IN, false)
                .remove(KEY_SESSION_START_TIME)
                .apply();
        Toast.makeText(this, "Sesi meja telah berakhir. Silakan scan ulang QR meja.", Toast.LENGTH_LONG).show();
        Intent intent = new Intent(this, VisitorCheckInActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    private void loadSessionData() {
        String name = prefs.getString(KEY_USER_NAME, "Tamu Meja 04");
        String table = prefs.getString(KEY_TABLE_NUM, "Meja 04");
        tvHeaderTableInfo.setText(table + " • " + name);
        tvCardTableBadge.setText(table);
        tvCardTableIdentity.setText(name + " • Terhubung ke Kafe");
    }

    private void refreshNowPlaying() {
        if (currentPlaying != null) {
            tvNpTitle.setText(currentPlaying.getSongTitle());
            String sourceLabel = "Playlist Kafe".equals(currentPlaying.getTableNumber())
                    ? "Auto-DJ Kafe"
                    : currentPlaying.getTableNumber();
            tvNpArtist.setText(currentPlaying.getArtist() + " • " + sourceLabel);
            tvNpDuration.setText(currentPlaying.getFormattedDuration());
            if (tvNpNotes != null) {
                String notes = currentPlaying.getNotes() != null ? currentPlaying.getNotes().trim() : "";
                if (!notes.isEmpty() && !"Playlist Kafe".equals(currentPlaying.getTableNumber())) {
                    tvNpNotes.setText("“" + notes + "”");
                    tvNpNotes.setVisibility(View.VISIBLE);
                } else {
                    tvNpNotes.setVisibility(View.GONE);
                }
            }
            String coverUrl = currentPlaying.getCoverUrl();
            if (coverUrl != null && !coverUrl.trim().isEmpty()) {
                ivNpCover.setVisibility(View.VISIBLE);
                ivNpPlaceholder.setVisibility(View.GONE);
                if (!coverUrl.equals(lastNpCoverUrl)) {
                    lastNpCoverUrl = coverUrl;
                    loadNowPlayingCoverAndPalette(coverUrl);
                }
            } else {
                lastNpCoverUrl = "";
                ivNpCover.setVisibility(View.GONE);
                ivNpPlaceholder.setVisibility(View.VISIBLE);
                layoutNowPlayingBg.setBackgroundResource(R.drawable.bg_now_playing_vh);
            }
            updateNowPlayingProgressUI();
            bindVibeReactionStream(currentPlaying.getFirebaseKey());
        } else {
            lastNpCoverUrl = "";
            tvNpTitle.setText("Belum Ada Lagu Diputar");
            tvNpArtist.setText("Menunggu Barista memutar lagu...");
            if (tvNpNotes != null) tvNpNotes.setVisibility(View.GONE);
            tvNpElapsed.setText("00:00");
            tvNpDuration.setText("00:00");
            ivNpCover.setVisibility(View.GONE);
            ivNpPlaceholder.setVisibility(View.VISIBLE);
            layoutNowPlayingBg.setBackgroundResource(R.drawable.bg_now_playing_vh);
            progressNowPlaying.setProgress(0);
            bindVibeReactionStream("global_idle");
        }
    }

    private void bindVibeReactionStream(String trackKey) {
        String targetKey = (trackKey != null && !trackKey.trim().isEmpty()) ? trackKey.trim() : "global_idle";
        if (targetKey.equals(activeReactionTrackKey) && vibeReactionsListener != null) {
            return;
        }
        if (vibeReactionsListener != null) {
            firebaseRepo.removeVibeReactionsListener(activeReactionTrackKey, vibeReactionsListener);
        }
        activeReactionTrackKey = targetKey;
        vibeReactionsListener = firebaseRepo.listenToVibeReactions(targetKey, (chill, hype, soul) -> runOnUiThread(() -> {
            if (btnVibeChill != null) btnVibeChill.setText("Chill · " + chill);
            if (btnVibeHype != null) btnVibeHype.setText("Menyala · " + hype);
            if (btnVibeSoul != null) btnVibeSoul.setText("Galau · " + soul);
        }));
    }

    private void triggerVibeReaction(View pillView, String type) {
        long now = System.currentTimeMillis();
        if (now - lastVibeTapMs < 600L) return;
        lastVibeTapMs = now;
        pillView.animate().scaleX(1.15f).scaleY(1.15f).setDuration(90).withEndAction(() ->
                pillView.animate().scaleX(1f).scaleY(1f).setDuration(90).start()
        ).start();
        String key = currentPlaying != null ? currentPlaying.getFirebaseKey() : "global_idle";
        firebaseRepo.sendVibeReaction(key, type);
    }

    private void triggerTableCall(String callType) {
        long now = System.currentTimeMillis();
        long lastCall = prefs.getLong(KEY_LAST_TABLE_CALL_MS, 0L);
        if (lastCall > 0L && (now - lastCall) < TABLE_CALL_COOLDOWN_MS) {
            long waitSec = Math.max(1L, (TABLE_CALL_COOLDOWN_MS - (now - lastCall)) / 1000L);
            Toast.makeText(this, "Panggilan sebelumnya sudah masuk. Tunggu " + waitSec + " detik lagi.", Toast.LENGTH_SHORT).show();
            return;
        }
        String myTable = prefs.getString(KEY_TABLE_NUM, "Meja 04");
        String myName = prefs.getString(KEY_USER_NAME, "Tamu " + myTable);
        String timeStr = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
        TableCallModel call = new TableCallModel(myTable, myName, callType, timeStr, now);
        firebaseRepo.submitTableCall(call);
        prefs.edit().putLong(KEY_LAST_TABLE_CALL_MS, now).apply();
        Toast.makeText(this, "Permintaan \"" + callType + "\" (" + myTable + ") terkirim ke Barista!", Toast.LENGTH_SHORT).show();
    }

    private void loadNowPlayingCoverAndPalette(String coverUrl) {
        Glide.with(this)
                .asBitmap()
                .load(coverUrl)
                .into(new CustomTarget<Bitmap>() {
                    @Override
                    public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
                        ivNpCover.setImageBitmap(resource);
                        Palette.from(resource).generate(palette -> {
                            if (palette == null || isFinishing()) return;
                            boolean isDark = ThemeHelper.isDarkActive(PengunjungActivity.this);
                            int surfaceBase = ContextCompat.getColor(PengunjungActivity.this, R.color.vh_surface);
                            int strokeCol = ContextCompat.getColor(PengunjungActivity.this, R.color.vh_np_stroke);
                            int sample = isDark
                                    ? palette.getDarkVibrantColor(palette.getDarkMutedColor(surfaceBase))
                                    : palette.getLightVibrantColor(palette.getVibrantColor(surfaceBase));
                            int blended = ColorUtils.blendARGB(sample, surfaceBase, isDark ? 0.45f : 0.82f);
                            GradientDrawable grad = new GradientDrawable(
                                    GradientDrawable.Orientation.TL_BR,
                                    new int[]{blended, surfaceBase}
                            );
                            grad.setCornerRadius(44f);
                            grad.setStroke(3, strokeCol);
                            layoutNowPlayingBg.setBackground(grad);
                        });
                    }

                    @Override
                    public void onLoadCleared(@Nullable Drawable placeholder) {}
                });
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

    private void applySyncedPlaybackState() {
        if (currentPlaying == null) {
            isHostPlaying = false;
            elapsedSeconds = 0;
            updateNowPlayingStatusBadge(false);
            pauseLocalDemoAudio();
            return;
        }

        boolean matchesTrack = lastPlaybackState != null
                && currentPlaying.getFirebaseKey() != null
                && currentPlaying.getFirebaseKey().equals(lastPlaybackState.getTrackKey());

        if (matchesTrack) {
            isHostPlaying = lastPlaybackState.isPlaying();
            elapsedSeconds = lastPlaybackState.computeCurrentPositionSeconds();
            if (lastPlaybackState.getDurationSeconds() > 0) {
                currentPlaying.setDurationSeconds(lastPlaybackState.getDurationSeconds());
                tvNpDuration.setText(currentPlaying.getFormattedDuration());
            }
        } else {
            isHostPlaying = false;
            elapsedSeconds = 0;
        }

        updateNowPlayingStatusBadge(isHostPlaying);
        updateNowPlayingProgressUI();
        syncLocalDemoAudio(currentPlaying, isHostPlaying, elapsedSeconds);
    }

    private void updateNowPlayingStatusBadge(boolean playing) {
        if (tvNpStatusLabel == null || tvNpBadge == null) return;
        if (currentPlaying == null) {
            tvNpStatusLabel.setText("BELUM ADA LAGU DIPUTAR");
            tvNpStatusLabel.setTextColor(ContextCompat.getColor(this, R.color.vh_text_muted));
            tvNpBadge.setText("IDLE");
            tvNpBadge.setBackgroundResource(R.drawable.bg_pill_dark);
            tvNpBadge.setTextColor(ContextCompat.getColor(this, R.color.vh_text_muted));
        } else if (playing) {
            tvNpStatusLabel.setText("SEDANG DIPUTAR DI SPEAKER KAFE");
            tvNpStatusLabel.setTextColor(ContextCompat.getColor(this, R.color.vh_accent_green));
            tvNpBadge.setText("ON AIR");
            tvNpBadge.setBackgroundResource(R.drawable.bg_pill_green);
            tvNpBadge.setTextColor(ContextCompat.getColor(this, R.color.vh_accent_green));
        } else {
            tvNpStatusLabel.setText("DIJEDA OLEH BARISTA");
            tvNpStatusLabel.setTextColor(ContextCompat.getColor(this, R.color.vh_accent_amber));
            tvNpBadge.setText("PAUSED");
            tvNpBadge.setBackgroundResource(R.drawable.bg_pill_amber);
            tvNpBadge.setTextColor(ContextCompat.getColor(this, R.color.vh_accent_amber));
        }
    }

    private void syncLocalDemoAudio(QueueRequestModel track, boolean shouldPlay, int positionSec) {
        if (!shouldPlay) {
            pauseLocalDemoAudio();
            return;
        }

        boolean hasDirectAudio = track.getAudioUrl() != null
                && !track.getAudioUrl().trim().isEmpty()
                && !track.getAudioUrl().contains("youtube.com")
                && !track.getAudioUrl().contains("youtu.be");

        if (track.isYouTubeTrack() && !hasDirectAudio) {
            releaseDemoMediaPlayer();
            if (pengunjungYtController != null) {
                pengunjungYtController.setMuted(isAudioMuted);
                String vid = track.getYoutubeVideoId();
                if (!vid.equals(loadedDemoYtId)) {
                    loadedDemoYtId = vid;
                    pengunjungYtController.loadVideo(vid, positionSec, true);
                } else {
                    if (!pengunjungYtController.isPlaying()) {
                        pengunjungYtController.seekTo(positionSec);
                        pengunjungYtController.play();
                    }
                }
            }
            return;
        }

        // Direct audio stream (Cloudinary MP3/MP4)
        if (pengunjungYtController != null && !loadedDemoYtId.isEmpty()) {
            pengunjungYtController.stop();
            loadedDemoYtId = "";
        }

        if (!hasDirectAudio) {
            releaseDemoMediaPlayer();
            return;
        }

        String url = track.getAudioUrl();
        if (url.equals(loadedDemoAudioUrl) && demoMediaPlayer != null) {
            if (demoMediaPrepared) {
                try {
                    int currentMs = demoMediaPlayer.getCurrentPosition();
                    if (Math.abs(currentMs - positionSec * 1000) > 3000) {
                        demoMediaPlayer.seekTo(positionSec * 1000);
                    }
                    float vol = isAudioMuted ? 0f : 1f;
                    demoMediaPlayer.setVolume(vol, vol);
                    if (!demoMediaPlayer.isPlaying()) {
                        demoMediaPlayer.start();
                    }
                } catch (IllegalStateException ignored) {}
            } else {
                pendingMediaSeekSec = positionSec;
            }
            return;
        }

        releaseDemoMediaPlayer();
        loadedDemoAudioUrl = url;
        pendingMediaSeekSec = positionSec;
        try {
            demoMediaPlayer = new MediaPlayer();
            demoMediaPlayer.setAudioAttributes(new AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build());
            demoMediaPlayer.setDataSource(url);
            demoMediaPlayer.setOnPreparedListener(mp -> {
                demoMediaPrepared = true;
                float vol = isAudioMuted ? 0f : 1f;
                mp.setVolume(vol, vol);
                if (pendingMediaSeekSec > 0) {
                    mp.seekTo(pendingMediaSeekSec * 1000);
                }
                if (isHostPlaying) {
                    mp.start();
                }
            });
            demoMediaPlayer.setOnErrorListener((mp, what, extra) -> {
                releaseDemoMediaPlayer();
                return true;
            });
            demoMediaPlayer.prepareAsync();
        } catch (Exception e) {
            releaseDemoMediaPlayer();
        }
    }

    private void pauseLocalDemoAudio() {
        if (demoMediaPlayer != null && demoMediaPrepared) {
            try {
                if (demoMediaPlayer.isPlaying()) {
                    demoMediaPlayer.pause();
                }
            } catch (IllegalStateException ignored) {}
        }
        if (pengunjungYtController != null) {
            pengunjungYtController.pause();
        }
    }

    private void releaseDemoMediaPlayer() {
        demoMediaPrepared = false;
        loadedDemoAudioUrl = "";
        if (demoMediaPlayer != null) {
            try {
                if (demoMediaPlayer.isPlaying()) demoMediaPlayer.stop();
                demoMediaPlayer.release();
            } catch (Exception ignored) {}
            demoMediaPlayer = null;
        }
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

    private final Handler ytSearchHandler = new Handler(Looper.getMainLooper());
    private Runnable ytSearchRunnable;
    private int ytSearchGeneration = 0;

    private void filterCatalog() {
        displayedSongsList.clear();
        String rawQuery = etSearchCatalog.getText().toString().trim();
        String q = rawQuery.toLowerCase(Locale.getDefault());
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

        if (ytSearchRunnable != null) {
            ytSearchHandler.removeCallbacks(ytSearchRunnable);
        }
        final int currentGen = ++ytSearchGeneration;

        if (rawQuery.length() >= 2 && selectedGenre.equals("Semua")) {
            if (progressSearchYouTube != null) {
                progressSearchYouTube.setVisibility(View.VISIBLE);
            }
            ytSearchRunnable = () -> YouTubeSearchHelper.searchYouTubeTracks(rawQuery, new YouTubeSearchHelper.YouTubeSearchCallback() {
                @Override
                public void onSuccess(List<SongModel> ytSongs) {
                    if (currentGen != ytSearchGeneration) return;
                    if (progressSearchYouTube != null) {
                        progressSearchYouTube.setVisibility(View.GONE);
                    }
                    if (ytSongs != null && !ytSongs.isEmpty()) {
                        for (SongModel ytSong : ytSongs) {
                            boolean exists = false;
                            for (SongModel s : displayedSongsList) {
                                boolean sameId = ytSong.getYoutubeVideoId() != null
                                        && ytSong.getYoutubeVideoId().equals(s.getYoutubeVideoId());
                                boolean sameTitle = s.getTitle() != null
                                        && s.getTitle().equalsIgnoreCase(ytSong.getTitle());
                                if (sameId || sameTitle) {
                                    exists = true;
                                    break;
                                }
                            }
                            if (!exists) {
                                displayedSongsList.add(ytSong);
                            }
                        }
                        catalogAdapter.notifyDataSetChanged();
                    }
                }

                @Override
                public void onError(String errorMessage) {
                    if (currentGen != ytSearchGeneration) return;
                    if (progressSearchYouTube != null) {
                        progressSearchYouTube.setVisibility(View.GONE);
                    }
                }
            });
            ytSearchHandler.postDelayed(ytSearchRunnable, 400);
        } else if (progressSearchYouTube != null) {
            progressSearchYouTube.setVisibility(View.GONE);
        }
    }

    private void refreshHistoryFromCloud() {
        String mySessionId = prefs.getString(KEY_VISITOR_SESSION_ID, "").trim();
        historyList.clear();
        if (!mySessionId.isEmpty()) {
            for (QueueRequestModel item : allCloudItems) {
                if (item.getSessionId() != null && mySessionId.equals(item.getSessionId().trim())) {
                    item.setMyRequest(true);
                    historyList.add(item);
                }
            }
        }
        tvStatMyRequests.setText(String.valueOf(historyList.size()));
        historyAdapter.notifyDataSetChanged();
        tvEmptyHistory.setVisibility(historyList.isEmpty() ? View.VISIBLE : View.GONE);
        rvHistory.setVisibility(historyList.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void filterMenu() {
        displayedMenuList.clear();
        String q = etSearchMenu != null ? etSearchMenu.getText().toString().trim().toLowerCase(Locale.getDefault()) : "";
        for (MenuItemModel item : allMenuList) {
            boolean matchesCat = selectedMenuCategory.equals("Semua")
                    || (item.getCategory() != null && item.getCategory().equalsIgnoreCase(selectedMenuCategory));
            boolean matchesQ = q.isEmpty()
                    || (item.getName() != null && item.getName().toLowerCase(Locale.getDefault()).contains(q))
                    || (item.getDescription() != null && item.getDescription().toLowerCase(Locale.getDefault()).contains(q));
            if (matchesCat && matchesQ) {
                displayedMenuList.add(item);
            }
        }
        if (menuAdapter != null) menuAdapter.notifyDataSetChanged();
    }

    private void updateCartBarUI() {
        int totalItems = 0;
        int totalPrice = 0;
        for (MenuItemModel item : allMenuList) {
            String key = item.getFirebaseKey() != null ? item.getFirebaseKey() : String.valueOf(item.getId());
            Integer qty = cartMap.get(key);
            if (qty != null && qty > 0) {
                totalItems += qty;
                totalPrice += qty * item.getPrice();
            }
        }
        if (totalItems > 0) {
            cardCartBar.setVisibility(View.VISIBLE);
            tvCartCount.setText(totalItems + " item di keranjang");
            NumberFormat nf = NumberFormat.getInstance(new Locale("id", "ID"));
            tvCartTotal.setText("Rp " + nf.format(totalPrice));
        } else {
            cardCartBar.setVisibility(View.GONE);
        }
    }

    private void showCheckoutOrderDialog() {
        StringBuilder summaryBuilder = new StringBuilder();
        int totalItems = 0;
        int totalPrice = 0;
        for (MenuItemModel item : allMenuList) {
            String key = item.getFirebaseKey() != null ? item.getFirebaseKey() : String.valueOf(item.getId());
            Integer qty = cartMap.get(key);
            if (qty != null && qty > 0) {
                if (summaryBuilder.length() > 0) summaryBuilder.append(", ");
                summaryBuilder.append(qty).append("x ").append(item.getName());
                totalItems += qty;
                totalPrice += qty * item.getPrice();
            }
        }
        if (totalItems == 0) return;

        final String summary = summaryBuilder.toString();
        final int finalCount = totalItems;
        final int finalTotal = totalPrice;
        final String myTable = prefs.getString(KEY_TABLE_NUM, "Meja 04");
        final String myName = prefs.getString(KEY_USER_NAME, "Tamu " + myTable);
        NumberFormat nf = NumberFormat.getInstance(new Locale("id", "ID"));

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_checkout_order, null);
        TextView tvItems = dialogView.findViewById(R.id.tvDialogOrderItems);
        TextView tvTotal = dialogView.findViewById(R.id.tvDialogOrderTotal);
        TextView btnPayQris = dialogView.findViewById(R.id.btnPayMethodQris);
        TextView btnPayCashier = dialogView.findViewById(R.id.btnPayMethodCashier);
        EditText etOrderNotes = dialogView.findViewById(R.id.etDialogOrderNotes);
        tvItems.setText(summary);
        tvTotal.setText("Total: Rp " + nf.format(finalTotal));

        final boolean[] useQris = new boolean[]{true};
        Runnable refreshPayToggle = () -> {
            btnPayQris.setBackgroundResource(useQris[0] ? R.drawable.bg_pill_green : R.drawable.bg_pill_dark);
            btnPayQris.setTextColor(ContextCompat.getColor(this,
                    useQris[0] ? R.color.vh_accent_green : R.color.vh_text_secondary));
            btnPayCashier.setBackgroundResource(!useQris[0] ? R.drawable.bg_pill_amber : R.drawable.bg_pill_dark);
            btnPayCashier.setTextColor(ContextCompat.getColor(this,
                    !useQris[0] ? R.color.vh_accent_amber : R.color.vh_text_secondary));
        };
        btnPayQris.setOnClickListener(v -> { useQris[0] = true; refreshPayToggle.run(); });
        btnPayCashier.setOnClickListener(v -> { useQris[0] = false; refreshPayToggle.run(); });

        new MaterialAlertDialogBuilder(this)
                .setTitle("Checkout Pesanan (" + myTable + ")")
                .setView(dialogView)
                .setPositiveButton("Lanjutkan →", (dialog, which) -> {
                    String notes = etOrderNotes.getText().toString().trim();
                    long nowMs = System.currentTimeMillis();
                    String txCode = CafeOrderModel.generateOrderCode(nowMs);

                    Runnable finalizeOrder = () -> {
                        String timeStr = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
                        CafeOrderModel order = new CafeOrderModel(
                                myTable,
                                myName,
                                summary,
                                finalCount,
                                finalTotal,
                                notes,
                                CafeOrderModel.STATUS_WAITING,
                                timeStr,
                                nowMs
                        );
                        order.setOrderCode(txCode);
                        order.setSessionId(prefs.getString(KEY_VISITOR_SESSION_ID, ""));
                        order.setPaymentMethod(useQris[0] ? CafeOrderModel.PAY_METHOD_QRIS : CafeOrderModel.PAY_METHOD_CASHIER);
                        order.setPaymentStatus(useQris[0] ? CafeOrderModel.PAY_STATUS_PAID : CafeOrderModel.PAY_STATUS_UNPAID);

                        firebaseRepo.submitOrder(order);
                        int currentTokens = prefs.getInt(KEY_PRIORITY_TOKENS, 0);
                        prefs.edit().putInt(KEY_PRIORITY_TOKENS, currentTokens + 1).apply();
                        cartMap.clear();
                        menuAdapter.notifyDataSetChanged();
                        updateCartBarUI();
                        Toast.makeText(this, "Pesanan berhasil! Kamu dapat +1 Token Priority Request.", Toast.LENGTH_LONG).show();
                        bottomNavPengunjung.setSelectedItemId(R.id.nav_history);
                        QrisPaymentHelper.showOrderReceiptDialog(this, order);
                    };

                    if (useQris[0]) {
                        QrisPaymentHelper.showQrisPaymentDialog(
                                this,
                                txCode,
                                "Pesanan " + myTable,
                                finalTotal,
                                finalizeOrder
                        );
                    } else {
                        finalizeOrder.run();
                    }
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private void refreshMyOrdersUI() {
        String mySessionId = prefs.getString(KEY_VISITOR_SESSION_ID, "").trim();
        myOrdersList.clear();
        if (!mySessionId.isEmpty()) {
            for (CafeOrderModel o : allOrdersList) {
                if (o.getSessionId() != null && mySessionId.equals(o.getSessionId().trim())) {
                    myOrdersList.add(o);
                }
            }
        }
        boolean hasOrders = !myOrdersList.isEmpty();
        if (tvMyOrdersHeader != null) tvMyOrdersHeader.setVisibility(hasOrders ? View.VISIBLE : View.GONE);
        if (rvMyOrders != null) rvMyOrders.setVisibility(hasOrders ? View.VISIBLE : View.GONE);
        if (myOrdersAdapter != null) myOrdersAdapter.notifyDataSetChanged();
    }
}
