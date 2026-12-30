package com.example.vibehub;

import android.animation.ObjectAnimator;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.Bundle;
import android.os.IBinder;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.InputType;
import android.util.Base64;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.webkit.WebView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.core.widget.NestedScrollView;
import androidx.palette.graphics.Palette;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.example.vibehub.adapter.BaristaCatalogAdapter;
import com.example.vibehub.adapter.BaristaMenuAdapter;
import com.example.vibehub.adapter.BaristaOrderAdapter;
import com.example.vibehub.adapter.BaristaQueueAdapter;
import com.example.vibehub.database.FirebaseRepository;
import com.example.vibehub.database.ShareImageExporter;
import com.example.vibehub.database.YouTubePlayerController;
import com.example.vibehub.model.CafeOrderModel;
import com.example.vibehub.model.MenuItemModel;
import com.example.vibehub.model.PlaybackStateModel;
import com.example.vibehub.model.QueueRequestModel;
import com.example.vibehub.model.SongModel;
import com.example.vibehub.model.TableCallModel;
import com.example.vibehub.view.SquareCropImageView;
import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.firebase.database.ValueEventListener;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public class BaristaActivity extends AppCompatActivity implements BaristaAudioService.ServiceListener {

    private static final int REPEAT_OFF = 0;
    private static final int REPEAT_ALL = 1;
    private static final int REPEAT_ONE = 2;

    private FirebaseRepository firebaseRepo;
    private ValueEventListener queueListener;
    private ValueEventListener requestStatusListener;
    private ValueEventListener catalogListener;
    private ValueEventListener ordersListener;
    private ValueEventListener menuListener;
    private ValueEventListener vibeReactionsListener;
    private ValueEventListener tableCallsListener;
    private String activeBaristaReactionKey = null;
    private BaristaAudioService audioService;
    private boolean isBound = false;

    // Upload & Crop Foto Menu Kafe
    private String pendingMenuPhotoBase64 = "";
    private ImageView activeDialogMenuPreview;
    private ImageView activeDialogMenuPlaceholder;
    private TextView activeDialogPhotoStatus;
    private final ActivityResultLauncher<String> menuPhotoPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::openMenuPhotoCropDialog);

    // Tabs
    private NestedScrollView tabBaristaPlayer;
    private LinearLayout tabBaristaOrders;
    private LinearLayout tabBaristaCatalog;
    private BottomNavigationView bottomNavBarista;

    // Tab 1: Player & Queue
    private ImageButton btnBaristaBack, btnBaristaTheme, btnHostShuffle, btnHostRestart, btnHostPlayPause, btnHostNext, btnHostRepeat;
    private TextView btnBaristaPin, btnBaristaLogout, btnBaristaAddSong, tvRequestStatusDesc;
    private MaterialSwitch switchAcceptRequests;
    private MaterialCardView cardBaristaVinyl;
    private LinearLayout layoutHostPlayerBg;
    private ImageView ivVinylCover;
    private WebView webViewYouTube;
    private View viewVinylHole;
    private TextView tvVinylInitial, tvHostTitle, tvHostArtist, tvHostRequester, tvHostNotes, tvHostVibeSummary, tvHostElapsed, tvHostDuration;
    private TextView tvHostQueueCount, tvHostEmptyQueue;
    private SeekBar seekBarHost;
    private RecyclerView rvBaristaQueue;

    private BaristaQueueAdapter adapter;
    private final ArrayList<QueueRequestModel> queueList = new ArrayList<>();
    private final Set<String> knownQueueKeys = new HashSet<>();
    private boolean isInitialQueueLoad = true;
    private boolean isUpdatingSwitchFromCloud = false;
    private QueueRequestModel currentPlaying;
    private String lastStartedKey = "";
    private String lastCoverLoaded = "";

    // Tab 2: Cafe Orders, Menu Management & Executive Analytics
    private LinearLayout sectionBaristaOrdersList, sectionBaristaMenuManage;
    private NestedScrollView sectionBaristaAnalytics;
    private TextView btnSubOrders, btnSubMenu, btnSubAnalytics;
    private TextView tvBaristaOrdersCount, tvBaristaEmptyOrders, tvBaristaMenuCount, btnBaristaAddMenu;
    private TextView tvAnalyticsTotalRevenue, tvAnalyticsQrisSummary, tvAnalyticsOrdersMetric, tvAnalyticsOrdersSub;
    private TextView tvAnalyticsSongsMetric, tvAnalyticsSongsSub, tvAnalyticsTopMenus, tvAnalyticsTopSongs, tvAnalyticsActiveTables;
    private ProgressBar progressAnalyticsQris;
    private MaterialButton btnExportShiftReport;
    private RecyclerView rvBaristaOrders, rvBaristaMenu;
    private BaristaOrderAdapter orderAdapter;
    private BaristaMenuAdapter baristaMenuAdapter;
    private MaterialCardView cardTableCallsBanner;
    private TextView tvTableCallsTitle, tvTableCallsList, btnResolveTopCall;
    private final ArrayList<TableCallModel> activeTableCallsList = new ArrayList<>();
    private final Set<String> knownTableCallKeys = new HashSet<>();
    private boolean isInitialCallsLoad = true;
    private int latestWaitingOrdersCount = 0;

    private final ArrayList<CafeOrderModel> baristaOrdersList = new ArrayList<>();
    private final ArrayList<MenuItemModel> baristaMenuList = new ArrayList<>();
    private final ArrayList<QueueRequestModel> allQueueHistoryList = new ArrayList<>();
    private final Set<String> knownOrderKeys = new HashSet<>();
    private boolean isInitialOrdersLoad = true;

    // Tab 3: Catalog Management
    private EditText etSearchBaristaCatalog;
    private MaterialButton btnBaristaAddSongTab;
    private TextView tvBaristaCatalogCount;
    private RecyclerView rvBaristaCatalog;
    private BaristaCatalogAdapter catalogAdapter;
    private final ArrayList<SongModel> allCatalogSongs = new ArrayList<>();
    private final ArrayList<SongModel> displayedCatalogSongs = new ArrayList<>();

    private boolean isShuffle = false;
    private int repeatMode = REPEAT_OFF;
    private int catalogAutoIndex = 0;
    private final Random random = new Random();

    // YouTube IFrame Player state
    private YouTubePlayerController youTubeController;
    private boolean isUsingYouTubePlayer = false;
    private boolean hasUserInitiatedPlayback = false;
    private boolean hasCheckedCloudResume = false;
    private PlaybackStateModel initialCloudPlaybackState = null;
    private boolean hasRestoredCloudPlayback = false;
    private boolean lastSyncedPlaying = false;
    private String lastSyncedTrackKey = "";
    private long lastHeartbeatSyncMs = 0L;

    private ObjectAnimator vinylAnimator;

    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            BaristaAudioService.LocalBinder binder = (BaristaAudioService.LocalBinder) service;
            audioService = binder.getService();
            audioService.addListener(BaristaActivity.this);
            isBound = true;

            if (audioService.isPlaying()) {
                hasUserInitiatedPlayback = true;
                hasRestoredCloudPlayback = true;
                if (currentPlaying != null && currentPlaying.getFirebaseKey() != null) {
                    lastStartedKey = currentPlaying.getFirebaseKey();
                }
                updatePlaybackUI(true, audioService.getElapsedSeconds(), audioService.getDurationSeconds());
            } else if (isUsingYouTubePlayer && youTubeController != null) {
                int dur = currentPlaying != null && currentPlaying.getDurationSeconds() > 0
                        ? currentPlaying.getDurationSeconds() : 210;
                updatePlaybackUI(youTubeController.isPlaying(), seekBarHost.getProgress(), dur);
            } else {
                tryRestoreCloudPlayback();
            }
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            isBound = false;
            audioService = null;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_barista);

        firebaseRepo = new FirebaseRepository();

        initViews();
        setupVinylAnimation();
        setupRecyclerView();
        setupListeners();

        Intent serviceIntent = new Intent(this, BaristaAudioService.class);
        bindService(serviceIntent, serviceConnection, Context.BIND_AUTO_CREATE);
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
        if (requestStatusListener != null) {
            firebaseRepo.removeRequestStatusListener(requestStatusListener);
            requestStatusListener = null;
        }
        if (catalogListener != null) {
            firebaseRepo.removeCatalogListener(catalogListener);
            catalogListener = null;
        }
        if (ordersListener != null) {
            firebaseRepo.removeOrdersListener(ordersListener);
            ordersListener = null;
        }
        if (menuListener != null) {
            firebaseRepo.removeMenuListener(menuListener);
            menuListener = null;
        }
        if (vibeReactionsListener != null) {
            firebaseRepo.removeVibeReactionsListener(activeBaristaReactionKey, vibeReactionsListener);
            vibeReactionsListener = null;
            activeBaristaReactionKey = null;
        }
        if (tableCallsListener != null) {
            firebaseRepo.removeTableCallsListener(tableCallsListener);
            tableCallsListener = null;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (vinylAnimator != null) vinylAnimator.cancel();
        if (youTubeController != null) {
            youTubeController.destroy();
            youTubeController = null;
        }
        if (isBound && audioService != null) {
            audioService.removeListener(this);
            unbindService(serviceConnection);
            isBound = false;
        }
    }

    private void attachFirebaseListener() {
        if (requestStatusListener == null) {
            requestStatusListener = firebaseRepo.listenToRequestStatus(isOpen -> runOnUiThread(() -> {
                isUpdatingSwitchFromCloud = true;
                switchAcceptRequests.setChecked(isOpen);
                tvRequestStatusDesc.setText(isOpen
                        ? "Kafe sedang membuka antrean lagu"
                        : "Antrean lagu ditutup sementara oleh Barista");
                tvRequestStatusDesc.setTextColor(ContextCompat.getColor(
                        BaristaActivity.this,
                        isOpen ? R.color.vh_accent_green : R.color.vh_accent_amber));
                isUpdatingSwitchFromCloud = false;
            }));
        }
        if (catalogListener == null) {
            catalogListener = firebaseRepo.listenToCatalog(new FirebaseRepository.CatalogListener() {
                @Override
                public void onCatalogUpdated(List<SongModel> songs) {
                    allCatalogSongs.clear();
                    allCatalogSongs.addAll(songs);
                    runOnUiThread(() -> filterBaristaCatalog());
                }

                @Override
                public void onError(String message) {}
            });
        }
        if (!hasCheckedCloudResume) {
            hasCheckedCloudResume = true;
            firebaseRepo.fetchPlaybackStateOnce(state -> runOnUiThread(() -> {
                initialCloudPlaybackState = state;
                tryRestoreCloudPlayback();
            }));
        }
        if (ordersListener == null) {
            ordersListener = firebaseRepo.listenToOrders(new FirebaseRepository.OrderListener() {
                @Override
                public void onOrdersUpdated(List<CafeOrderModel> orders) {
                    CafeOrderModel newlyArrived = null;
                    int activeCount = 0;
                    int waitingCount = 0;
                    for (CafeOrderModel o : orders) {
                        if (o.isActive()) activeCount++;
                        if (CafeOrderModel.STATUS_WAITING.equals(o.getStatus())) waitingCount++;
                        String key = o.getFirebaseKey();
                        if (key != null && !knownOrderKeys.contains(key)) {
                            knownOrderKeys.add(key);
                            if (!isInitialOrdersLoad && CafeOrderModel.STATUS_WAITING.equals(o.getStatus())) {
                                newlyArrived = o;
                            }
                        }
                    }
                    isInitialOrdersLoad = false;

                    baristaOrdersList.clear();
                    baristaOrdersList.addAll(orders);

                    final int finalActiveCount = activeCount;
                    final int finalWaitingCount = waitingCount;
                    final CafeOrderModel notifyOrder = newlyArrived;
                    runOnUiThread(() -> {
                        if (tvBaristaOrdersCount != null) {
                            tvBaristaOrdersCount.setText(finalActiveCount + " Pesanan Aktif");
                        }
                        latestWaitingOrdersCount = finalWaitingCount;
                        updateOrdersBadge(latestWaitingOrdersCount + activeTableCallsList.size());
                        if (orderAdapter != null) orderAdapter.notifyDataSetChanged();
                        if (tvBaristaEmptyOrders != null) {
                            tvBaristaEmptyOrders.setVisibility(baristaOrdersList.isEmpty() ? View.VISIBLE : View.GONE);
                        }
                        if (rvBaristaOrders != null) {
                            rvBaristaOrders.setVisibility(baristaOrdersList.isEmpty() ? View.GONE : View.VISIBLE);
                        }
                        refreshAnalyticsUI();
                        if (notifyOrder != null) {
                            playOrderAlertSound();
                            Toast.makeText(BaristaActivity.this,
                                    "Pesanan baru dari " + notifyOrder.getTableNumber() + ": " + notifyOrder.getItemsSummary(),
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                }

                @Override
                public void onError(String message) {}
            });
        }
        if (menuListener == null) {
            menuListener = firebaseRepo.listenToMenu(new FirebaseRepository.MenuListener() {
                @Override
                public void onMenuUpdated(List<MenuItemModel> items) {
                    baristaMenuList.clear();
                    baristaMenuList.addAll(items);
                    runOnUiThread(() -> {
                        if (tvBaristaMenuCount != null) {
                            tvBaristaMenuCount.setText(baristaMenuList.size() + " Menu Kafe");
                        }
                        if (baristaMenuAdapter != null) baristaMenuAdapter.notifyDataSetChanged();
                    });
                }

                @Override
                public void onError(String message) {}
            });
        }
        if (tableCallsListener == null) {
            tableCallsListener = firebaseRepo.listenToActiveTableCalls(activeCalls -> {
                TableCallModel newlyArrivedCall = null;
                for (TableCallModel c : activeCalls) {
                    String k = c.getFirebaseKey();
                    if (k != null && !knownTableCallKeys.contains(k)) {
                        knownTableCallKeys.add(k);
                        if (!isInitialCallsLoad) {
                            newlyArrivedCall = c;
                        }
                    }
                }
                isInitialCallsLoad = false;

                activeTableCallsList.clear();
                activeTableCallsList.addAll(activeCalls);

                final TableCallModel notifyCall = newlyArrivedCall;
                runOnUiThread(() -> {
                    refreshTableCallsBannerUI();
                    updateOrdersBadge(latestWaitingOrdersCount + activeTableCallsList.size());
                    if (notifyCall != null) {
                        playOrderAlertSound();
                        Toast.makeText(BaristaActivity.this,
                                "Panggilan " + notifyCall.getTableNumber() + ": " + notifyCall.getCallType(),
                                Toast.LENGTH_LONG).show();
                    }
                });
            });
        }
        if (queueListener != null) return;
        queueListener = firebaseRepo.listenToQueue(new FirebaseRepository.QueueListener() {
            @Override
            public void onQueueUpdated(QueueRequestModel nowPlaying,
                                       List<QueueRequestModel> queuedList,
                                       List<QueueRequestModel> allItems) {
                currentPlaying = nowPlaying;

                QueueRequestModel newlyArrived = null;
                for (QueueRequestModel item : queuedList) {
                    String key = item.getFirebaseKey();
                    if (key != null && !knownQueueKeys.contains(key)) {
                        knownQueueKeys.add(key);
                        if (!isInitialQueueLoad) {
                            newlyArrived = item;
                        }
                    }
                }
                isInitialQueueLoad = false;

                queueList.clear();
                queueList.addAll(queuedList);
                allQueueHistoryList.clear();
                if (allItems != null) {
                    allQueueHistoryList.addAll(allItems);
                }

                final QueueRequestModel notifyItem = newlyArrived;
                runOnUiThread(() -> {
                    updateHostUI();
                    refreshAnalyticsUI();
                    if (notifyItem != null) {
                        Toast.makeText(BaristaActivity.this,
                                "Request baru masuk: " + notifyItem.getSongTitle()
                                        + " (" + notifyItem.getTableNumber() + ")",
                                Toast.LENGTH_LONG).show();
                    }
                    if (currentPlaying != null && currentPlaying.getFirebaseKey() != null
                            && !currentPlaying.getFirebaseKey().equals(lastStartedKey)) {
                        if (hasUserInitiatedPlayback && isBound) {
                            lastStartedKey = currentPlaying.getFirebaseKey();
                            startTrackInService(currentPlaying);
                        } else if (!hasRestoredCloudPlayback) {
                            tryRestoreCloudPlayback();
                        }
                    }
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> Toast.makeText(BaristaActivity.this,
                        "Koneksi Firebase: " + message, Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void initViews() {
        tabBaristaPlayer = findViewById(R.id.tabBaristaPlayer);
        tabBaristaOrders = findViewById(R.id.tabBaristaOrders);
        tabBaristaCatalog = findViewById(R.id.tabBaristaCatalog);
        bottomNavBarista = findViewById(R.id.bottomNavBarista);

        btnBaristaBack = findViewById(R.id.btnBaristaBack);
        btnBaristaPin = findViewById(R.id.btnBaristaPin);
        btnBaristaTheme = findViewById(R.id.btnBaristaTheme);
        btnBaristaLogout = findViewById(R.id.btnBaristaLogout);
        btnBaristaAddSong = findViewById(R.id.btnBaristaAddSong);
        switchAcceptRequests = findViewById(R.id.switchAcceptRequests);
        tvRequestStatusDesc = findViewById(R.id.tvRequestStatusDesc);
        layoutHostPlayerBg = findViewById(R.id.layoutHostPlayerBg);
        cardBaristaVinyl = findViewById(R.id.cardBaristaVinyl);
        ivVinylCover = findViewById(R.id.ivVinylCover);
        webViewYouTube = findViewById(R.id.webViewYouTube);
        setupYouTubePlayer();
        viewVinylHole = findViewById(R.id.viewVinylHole);
        tvVinylInitial = findViewById(R.id.tvVinylInitial);
        tvHostTitle = findViewById(R.id.tvHostTitle);
        tvHostArtist = findViewById(R.id.tvHostArtist);
        tvHostRequester = findViewById(R.id.tvHostRequester);
        tvHostNotes = findViewById(R.id.tvHostNotes);
        tvHostVibeSummary = findViewById(R.id.tvHostVibeSummary);
        seekBarHost = findViewById(R.id.seekBarHost);
        tvHostElapsed = findViewById(R.id.tvHostElapsed);
        tvHostDuration = findViewById(R.id.tvHostDuration);
        btnHostShuffle = findViewById(R.id.btnHostShuffle);
        btnHostRestart = findViewById(R.id.btnHostRestart);
        btnHostPlayPause = findViewById(R.id.btnHostPlayPause);
        btnHostNext = findViewById(R.id.btnHostNext);
        btnHostRepeat = findViewById(R.id.btnHostRepeat);
        tvHostQueueCount = findViewById(R.id.tvHostQueueCount);
        rvBaristaQueue = findViewById(R.id.rvBaristaQueue);
        tvHostEmptyQueue = findViewById(R.id.tvHostEmptyQueue);

        cardTableCallsBanner = findViewById(R.id.cardTableCallsBanner);
        tvTableCallsTitle = findViewById(R.id.tvTableCallsTitle);
        tvTableCallsList = findViewById(R.id.tvTableCallsList);
        btnResolveTopCall = findViewById(R.id.btnResolveTopCall);

        sectionBaristaOrdersList = findViewById(R.id.sectionBaristaOrdersList);
        sectionBaristaMenuManage = findViewById(R.id.sectionBaristaMenuManage);
        sectionBaristaAnalytics = findViewById(R.id.sectionBaristaAnalytics);
        btnSubOrders = findViewById(R.id.btnSubOrders);
        btnSubMenu = findViewById(R.id.btnSubMenu);
        btnSubAnalytics = findViewById(R.id.btnSubAnalytics);
        tvBaristaOrdersCount = findViewById(R.id.tvBaristaOrdersCount);
        rvBaristaOrders = findViewById(R.id.rvBaristaOrders);
        tvBaristaEmptyOrders = findViewById(R.id.tvBaristaEmptyOrders);
        tvBaristaMenuCount = findViewById(R.id.tvBaristaMenuCount);
        btnBaristaAddMenu = findViewById(R.id.btnBaristaAddMenu);
        rvBaristaMenu = findViewById(R.id.rvBaristaMenu);

        tvAnalyticsTotalRevenue = findViewById(R.id.tvAnalyticsTotalRevenue);
        tvAnalyticsQrisSummary = findViewById(R.id.tvAnalyticsQrisSummary);
        progressAnalyticsQris = findViewById(R.id.progressAnalyticsQris);
        tvAnalyticsOrdersMetric = findViewById(R.id.tvAnalyticsOrdersMetric);
        tvAnalyticsOrdersSub = findViewById(R.id.tvAnalyticsOrdersSub);
        tvAnalyticsSongsMetric = findViewById(R.id.tvAnalyticsSongsMetric);
        tvAnalyticsSongsSub = findViewById(R.id.tvAnalyticsSongsSub);
        tvAnalyticsTopMenus = findViewById(R.id.tvAnalyticsTopMenus);
        tvAnalyticsTopSongs = findViewById(R.id.tvAnalyticsTopSongs);
        tvAnalyticsActiveTables = findViewById(R.id.tvAnalyticsActiveTables);
        btnExportShiftReport = findViewById(R.id.btnExportShiftReport);

        etSearchBaristaCatalog = findViewById(R.id.etSearchBaristaCatalog);
        btnBaristaAddSongTab = findViewById(R.id.btnBaristaAddSongTab);
        tvBaristaCatalogCount = findViewById(R.id.tvBaristaCatalogCount);
        rvBaristaCatalog = findViewById(R.id.rvBaristaCatalog);
    }

    private void setupVinylAnimation() {
        vinylAnimator = ObjectAnimator.ofFloat(cardBaristaVinyl, "rotation", 0f, 360f);
        vinylAnimator.setDuration(8000);
        vinylAnimator.setRepeatCount(ObjectAnimator.INFINITE);
        vinylAnimator.setInterpolator(new LinearInterpolator());
    }

    private void setupRecyclerView() {
        rvBaristaQueue.setLayoutManager(new LinearLayoutManager(this));
        adapter = new BaristaQueueAdapter(this, queueList, new BaristaQueueAdapter.OnBaristaActionListener() {
            @Override
            public void onPlayNowClick(QueueRequestModel item) {
                hasUserInitiatedPlayback = true;
                String currentKey = currentPlaying != null ? currentPlaying.getFirebaseKey() : null;
                firebaseRepo.playSpecificRequestNow(item.getFirebaseKey(), currentKey);
                Toast.makeText(BaristaActivity.this, "Memutar sekarang: " + item.getSongTitle(), Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onSkipClick(QueueRequestModel item) {
                new MaterialAlertDialogBuilder(BaristaActivity.this)
                        .setTitle("Lewati Antrean?")
                        .setMessage("Hapus \"" + item.getSongTitle() + "\" (" + item.getTableNumber() + ") dari antrean?")
                        .setPositiveButton("Lewati", (dialog, which) -> {
                            firebaseRepo.deleteRequest(item.getFirebaseKey());
                            Toast.makeText(BaristaActivity.this, "Lagu dilewati dari antrean", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("Batal", null)
                        .show();
            }
        });
        rvBaristaQueue.setAdapter(adapter);

        rvBaristaCatalog.setLayoutManager(new LinearLayoutManager(this));
        catalogAdapter = new BaristaCatalogAdapter(this, displayedCatalogSongs, new BaristaCatalogAdapter.OnCatalogActionListener() {
            @Override
            public void onPlaySong(SongModel song) {
                hasUserInitiatedPlayback = true;
                playSongFromCatalog(song, "Memutar dari Katalog: ");
                bottomNavBarista.setSelectedItemId(R.id.nav_barista_player);
            }

            @Override
            public void onDeleteSong(SongModel song) {
                new MaterialAlertDialogBuilder(BaristaActivity.this)
                        .setTitle("Hapus dari Katalog?")
                        .setMessage("Lagu \"" + song.getTitle() + "\" akan dihapus dari katalog kafe.")
                        .setPositiveButton("Hapus", (dialog, which) -> {
                            firebaseRepo.deleteSongFromCatalog(song.getFirebaseKey());
                            Toast.makeText(BaristaActivity.this, "Lagu dihapus dari katalog", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("Batal", null)
                        .show();
            }
        });
        rvBaristaCatalog.setAdapter(catalogAdapter);

        rvBaristaOrders.setLayoutManager(new LinearLayoutManager(this));
        orderAdapter = new BaristaOrderAdapter(this, baristaOrdersList, true, new BaristaOrderAdapter.OnOrderStatusActionListener() {
            @Override
            public void onConfirmCashierPayment(CafeOrderModel order) {
                new MaterialAlertDialogBuilder(BaristaActivity.this)
                        .setTitle("Konfirmasi Pembayaran Kasir")
                        .setMessage("Tandai pesanan " + order.getTableNumber() + " (" + order.getOrderCode() + ") sebesar "
                                + order.getFormattedTotal() + " sudah dibayar lunas di kasir?")
                        .setPositiveButton("Ya, Sudah Lunas", (dialog, which) -> {
                            firebaseRepo.confirmOrderCashierPayment(order.getFirebaseKey());
                            Toast.makeText(BaristaActivity.this,
                                    "Pembayaran " + order.getTableNumber() + " dikonfirmasi lunas! Silakan proses pesanan.",
                                    Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("Batal", null)
                        .show();
            }

            @Override
            public void onAdvanceStatus(CafeOrderModel order, String nextStatus) {
                firebaseRepo.updateOrderStatus(order.getFirebaseKey(), nextStatus);
                String label = CafeOrderModel.STATUS_PREPARING.equals(nextStatus) ? "Sedang Diproses"
                        : CafeOrderModel.STATUS_READY.equals(nextStatus) ? "Siap Diantar" : "Selesai";
                Toast.makeText(BaristaActivity.this,
                        "Pesanan " + order.getTableNumber() + " -> " + label,
                        Toast.LENGTH_SHORT).show();
            }
        });
        rvBaristaOrders.setAdapter(orderAdapter);

        rvBaristaMenu.setLayoutManager(new LinearLayoutManager(this));
        baristaMenuAdapter = new BaristaMenuAdapter(this, baristaMenuList, new BaristaMenuAdapter.OnBaristaMenuActionListener() {
            @Override
            public void onToggleAvailable(MenuItemModel item, boolean available) {
                firebaseRepo.toggleMenuAvailability(item.getFirebaseKey(), available);
                Toast.makeText(BaristaActivity.this,
                        item.getName() + (available ? " tersedia kembali" : " ditandai stok habis"),
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onDeleteMenu(MenuItemModel item) {
                new MaterialAlertDialogBuilder(BaristaActivity.this)
                        .setTitle("Hapus Menu Kafe?")
                        .setMessage("Hapus \"" + item.getName() + "\" dari daftar menu pengunjung?")
                        .setPositiveButton("Hapus", (dialog, which) -> {
                            firebaseRepo.deleteMenuItem(item.getFirebaseKey());
                            Toast.makeText(BaristaActivity.this, "Menu dihapus", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("Batal", null)
                        .show();
            }
        });
        rvBaristaMenu.setAdapter(baristaMenuAdapter);
    }

    private void setupListeners() {
        btnBaristaBack.setOnClickListener(v -> finish());
        if (btnBaristaTheme != null) {
            btnBaristaTheme.setImageResource(
                    ThemeHelper.isDarkActive(this) ? R.drawable.ic_theme_sun : R.drawable.ic_theme_moon);
            btnBaristaTheme.setOnClickListener(v -> ThemeHelper.toggleTheme(this));
        }
        if (btnBaristaPin != null) {
            btnBaristaPin.setOnClickListener(v -> showChangePinDialog());
        }

        bottomNavBarista.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            tabBaristaPlayer.setVisibility(id == R.id.nav_barista_player ? View.VISIBLE : View.GONE);
            tabBaristaOrders.setVisibility(id == R.id.nav_barista_orders ? View.VISIBLE : View.GONE);
            tabBaristaCatalog.setVisibility(id == R.id.nav_barista_catalog ? View.VISIBLE : View.GONE);
            return true;
        });

        btnSubOrders.setOnClickListener(v -> switchOrdersSubTab(0));
        btnSubMenu.setOnClickListener(v -> switchOrdersSubTab(1));
        if (btnSubAnalytics != null) {
            btnSubAnalytics.setOnClickListener(v -> {
                refreshAnalyticsUI();
                switchOrdersSubTab(2);
            });
        }
        if (btnExportShiftReport != null) {
            btnExportShiftReport.setOnClickListener(v -> exportShiftReport());
        }
        if (btnResolveTopCall != null) {
            btnResolveTopCall.setOnClickListener(v -> {
                if (!activeTableCallsList.isEmpty()) {
                    TableCallModel top = activeTableCallsList.get(0);
                    firebaseRepo.resolveTableCall(top.getFirebaseKey());
                    Toast.makeText(this, "Layanan " + top.getTableNumber() + " selesai ditangani", Toast.LENGTH_SHORT).show();
                }
            });
        }
        btnBaristaAddMenu.setOnClickListener(v -> showAddMenuDialog());

        btnBaristaLogout.setOnClickListener(v ->
                new MaterialAlertDialogBuilder(this)
                        .setTitle("Keluar Mode Barista?")
                        .setMessage("Anda perlu memasukkan PIN lagi untuk mengakses konsol host.")
                        .setPositiveButton("Keluar", (dialog, which) -> {
                            stopAllHostPlayback();
                            getSharedPreferences(PengunjungActivity.PREFS_NAME, MODE_PRIVATE)
                                    .edit()
                                    .putBoolean(BaristaLoginActivity.KEY_BARISTA_LOGGED_IN, false)
                                    .apply();
                            Toast.makeText(this, "Logout Barista berhasil", Toast.LENGTH_SHORT).show();
                            finish();
                        })
                        .setNegativeButton("Batal", null)
                        .show()
        );

        btnBaristaAddSong.setOnClickListener(v ->
                startActivity(new Intent(BaristaActivity.this, AddSongActivity.class)));

        btnBaristaAddSongTab.setOnClickListener(v ->
                startActivity(new Intent(BaristaActivity.this, AddSongActivity.class)));

        etSearchBaristaCatalog.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterBaristaCatalog();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        switchAcceptRequests.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isUpdatingSwitchFromCloud) return;
            firebaseRepo.setAcceptingRequests(isChecked);
            Toast.makeText(this,
                    isChecked ? "Antrean request kafe dibuka" : "Antrean request kafe ditutup sementara",
                    Toast.LENGTH_SHORT).show();
        });

        btnHostPlayPause.setOnClickListener(v -> {
            hasUserInitiatedPlayback = true;
            if (currentPlaying == null) {
                if (!queueList.isEmpty()) {
                    advanceAndPlayNext();
                } else if (!allCatalogSongs.isEmpty()) {
                    playNextFromCatalog("Putar Katalog: ");
                } else {
                    Toast.makeText(this, "Antrean dan katalog lagu masih kosong", Toast.LENGTH_SHORT).show();
                }
                return;
            }
            String activeKey = currentPlaying.getFirebaseKey() != null ? currentPlaying.getFirebaseKey() : "";
            if (!activeKey.equals(lastStartedKey)) {
                lastStartedKey = activeKey;
                startTrackInService(currentPlaying, seekBarHost.getProgress());
                return;
            }
            if (isUsingYouTubePlayer) {
                toggleYouTubePlayPause();
            } else if (isBound && audioService != null) {
                audioService.togglePlayPause();
                syncPlaybackStateToCloud(audioService.isPlaying(), audioService.getElapsedSeconds(), audioService.getDurationSeconds(), true);
            }
        });

        btnHostRestart.setOnClickListener(v -> {
            if (isUsingYouTubePlayer) {
                seekYouTubeTo(0);
            } else if (isBound && audioService != null) {
                audioService.seekToSeconds(0);
                syncPlaybackStateToCloud(audioService.isPlaying(), 0, audioService.getDurationSeconds(), true);
            }
        });

        btnHostNext.setOnClickListener(v -> {
            hasUserInitiatedPlayback = true;
            advanceAndPlayNext();
        });

        btnHostShuffle.setOnClickListener(v -> {
            isShuffle = !isShuffle;
            int tint = ContextCompat.getColor(this, isShuffle ? R.color.vh_accent_green : R.color.vh_text_muted);
            btnHostShuffle.setColorFilter(tint);
            Toast.makeText(this, isShuffle ? "Mode Acak: Aktif" : "Mode Acak: Mati", Toast.LENGTH_SHORT).show();
        });

        btnHostRepeat.setOnClickListener(v -> {
            repeatMode = (repeatMode + 1) % 3;
            if (repeatMode == REPEAT_OFF) {
                btnHostRepeat.setImageResource(R.drawable.ic_ctrl_repeat);
                btnHostRepeat.setColorFilter(ContextCompat.getColor(this, R.color.vh_text_muted));
                Toast.makeText(this, "Ulang: Mati", Toast.LENGTH_SHORT).show();
            } else if (repeatMode == REPEAT_ALL) {
                btnHostRepeat.setImageResource(R.drawable.ic_ctrl_repeat);
                btnHostRepeat.setColorFilter(ContextCompat.getColor(this, R.color.vh_accent_green));
                Toast.makeText(this, "Ulang: Semua Antrean", Toast.LENGTH_SHORT).show();
            } else {
                btnHostRepeat.setImageResource(R.drawable.ic_ctrl_repeat_one);
                btnHostRepeat.setColorFilter(ContextCompat.getColor(this, R.color.vh_accent_green));
                Toast.makeText(this, "Ulang: Satu Lagu", Toast.LENGTH_SHORT).show();
            }
        });

        seekBarHost.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    tvHostElapsed.setText(formatTime(progress));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                int targetSec = seekBar.getProgress();
                if (isUsingYouTubePlayer) {
                    seekYouTubeTo(targetSec);
                } else if (isBound && audioService != null) {
                    audioService.seekToSeconds(targetSec);
                    syncPlaybackStateToCloud(audioService.isPlaying(), targetSec, audioService.getDurationSeconds(), true);
                }
            }
        });
    }

    private void switchOrdersSubTab(int subIndex) {
        sectionBaristaOrdersList.setVisibility(subIndex == 0 ? View.VISIBLE : View.GONE);
        sectionBaristaMenuManage.setVisibility(subIndex == 1 ? View.VISIBLE : View.GONE);
        if (sectionBaristaAnalytics != null) {
            sectionBaristaAnalytics.setVisibility(subIndex == 2 ? View.VISIBLE : View.GONE);
        }

        btnSubOrders.setBackgroundResource(subIndex == 0 ? R.drawable.bg_pill_purple : R.drawable.bg_pill_dark);
        btnSubOrders.setTextColor(ContextCompat.getColor(this, subIndex == 0 ? R.color.vh_accent_purple : R.color.vh_text_secondary));

        btnSubMenu.setBackgroundResource(subIndex == 1 ? R.drawable.bg_pill_purple : R.drawable.bg_pill_dark);
        btnSubMenu.setTextColor(ContextCompat.getColor(this, subIndex == 1 ? R.color.vh_accent_purple : R.color.vh_text_secondary));

        if (btnSubAnalytics != null) {
            btnSubAnalytics.setBackgroundResource(subIndex == 2 ? R.drawable.bg_pill_purple : R.drawable.bg_pill_dark);
            btnSubAnalytics.setTextColor(ContextCompat.getColor(this, subIndex == 2 ? R.color.vh_accent_purple : R.color.vh_text_secondary));
        }
    }

    private void refreshAnalyticsUI() {
        if (tvAnalyticsTotalRevenue == null) return;
        NumberFormat nf = NumberFormat.getInstance(new Locale("id", "ID"));

        int totalRevenue = 0;
        int qrisRevenue = 0;
        int cashierRevenue = 0;
        int activeOrders = 0;
        int doneOrders = 0;
        Map<String, Integer> menuSalesCount = new HashMap<>();
        Map<String, Integer> tableActivityScore = new HashMap<>();

        for (CafeOrderModel order : baristaOrdersList) {
            int price = Math.max(0, order.getTotalPrice());
            totalRevenue += price;
            if (CafeOrderModel.PAY_METHOD_QRIS.equalsIgnoreCase(order.getPaymentMethod())) {
                qrisRevenue += price;
            } else {
                cashierRevenue += price;
            }
            if (order.isActive()) activeOrders++;
            else doneOrders++;

            String table = order.getTableNumber();
            if (table != null && !table.trim().isEmpty()) {
                tableActivityScore.put(table, tableActivityScore.getOrDefault(table, 0) + 2);
            }

            // Parse "2x Es Kopi Susu Gula Aren, 1x Butter Croissant"
            String summary = order.getItemsSummary();
            if (summary != null && !summary.trim().isEmpty()) {
                String[] parts = summary.split(",");
                for (String rawPart : parts) {
                    String p = rawPart.trim();
                    int xIdx = p.indexOf("x ");
                    if (xIdx > 0) {
                        try {
                            int qty = Integer.parseInt(p.substring(0, xIdx).trim());
                            String itemName = p.substring(xIdx + 2).trim();
                            menuSalesCount.put(itemName, menuSalesCount.getOrDefault(itemName, 0) + qty);
                        } catch (NumberFormatException ignored) {}
                    } else if (!p.isEmpty()) {
                        menuSalesCount.put(p, menuSalesCount.getOrDefault(p, 0) + 1);
                    }
                }
            }
        }

        int qrisPct = totalRevenue > 0 ? Math.round((qrisRevenue * 100f) / totalRevenue) : 0;
        tvAnalyticsTotalRevenue.setText("Rp " + nf.format(totalRevenue));
        tvAnalyticsQrisSummary.setText("QRIS: Rp " + nf.format(qrisRevenue) + " (" + qrisPct + "%) • Kasir: Rp " + nf.format(cashierRevenue));
        if (progressAnalyticsQris != null) progressAnalyticsQris.setProgress(qrisPct);

        tvAnalyticsOrdersMetric.setText(baristaOrdersList.size() + " Pesanan");
        tvAnalyticsOrdersSub.setText(activeOrders + " Aktif • " + doneOrders + " Selesai");

        // Music Jukebox Metrics
        int visitorSongReqs = 0;
        int priorityReqs = 0;
        int totalVotes = 0;
        Map<String, int[]> songScoreMap = new HashMap<>(); // [0] = votes, [1] = reqCount

        for (QueueRequestModel q : allQueueHistoryList) {
            if ("Playlist Kafe".equalsIgnoreCase(q.getTableNumber())) continue;
            visitorSongReqs++;
            if (q.isPriority()) priorityReqs++;
            int v = Math.max(0, q.getVotes());
            totalVotes += v;

            String table = q.getTableNumber();
            if (table != null && !table.trim().isEmpty()) {
                tableActivityScore.put(table, tableActivityScore.getOrDefault(table, 0) + 1);
            }

            String label = (q.getSongTitle() != null ? q.getSongTitle() : "Lagu")
                    + " - " + (q.getArtist() != null ? q.getArtist() : "");
            int[] cur = songScoreMap.get(label);
            if (cur == null) cur = new int[]{0, 0};
            cur[0] += v;
            cur[1] += 1;
            songScoreMap.put(label, cur);
        }

        tvAnalyticsSongsMetric.setText(visitorSongReqs + " Request");
        tvAnalyticsSongsSub.setText(priorityReqs + " Priority • " + totalVotes + " Vote");

        // Top 3 Menus
        if (menuSalesCount.isEmpty()) {
            tvAnalyticsTopMenus.setText("Belum ada pesanan menu masuk.");
        } else {
            List<Map.Entry<String, Integer>> sortedMenus = new ArrayList<>(menuSalesCount.entrySet());
            Collections.sort(sortedMenus, (a, b) -> Integer.compare(b.getValue(), a.getValue()));
            StringBuilder sbMenu = new StringBuilder();
            int limit = Math.min(3, sortedMenus.size());
            for (int i = 0; i < limit; i++) {
                if (i > 0) sbMenu.append("\n");
                Map.Entry<String, Integer> e = sortedMenus.get(i);
                sbMenu.append(i + 1).append(". ").append(e.getKey())
                        .append(" (").append(e.getValue()).append(" terjual)");
            }
            tvAnalyticsTopMenus.setText(sbMenu.toString());
        }

        // Top 3 Songs
        if (songScoreMap.isEmpty()) {
            tvAnalyticsTopSongs.setText("Belum ada request lagu pengunjung.");
        } else {
            List<Map.Entry<String, int[]>> sortedSongs = new ArrayList<>(songScoreMap.entrySet());
            Collections.sort(sortedSongs, (a, b) -> {
                int cmpVote = Integer.compare(b.getValue()[0], a.getValue()[0]);
                if (cmpVote != 0) return cmpVote;
                return Integer.compare(b.getValue()[1], a.getValue()[1]);
            });
            StringBuilder sbSongs = new StringBuilder();
            int limit = Math.min(3, sortedSongs.size());
            for (int i = 0; i < limit; i++) {
                if (i > 0) sbSongs.append("\n");
                Map.Entry<String, int[]> e = sortedSongs.get(i);
                sbSongs.append(i + 1).append(". ").append(e.getKey())
                        .append(" (▲ ").append(e.getValue()[0]).append(" vote)");
            }
            tvAnalyticsTopSongs.setText(sbSongs.toString());
        }

        // Most Active Table
        if (tableActivityScore.isEmpty()) {
            tvAnalyticsActiveTables.setText("Meja Teraktif: Belum ada aktivitas");
        } else {
            String topTable = "-";
            int bestScore = -1;
            for (Map.Entry<String, Integer> entry : tableActivityScore.entrySet()) {
                if (entry.getValue() > bestScore) {
                    bestScore = entry.getValue();
                    topTable = entry.getKey();
                }
            }
            tvAnalyticsActiveTables.setText("Meja Paling Aktif: " + topTable + " (" + tableActivityScore.size() + " meja berpartisipasi)");
        }
    }

    private void exportShiftReport() {
        refreshAnalyticsUI();
        String timestamp = new SimpleDateFormat("dd MMM yyyy, HH:mm", new Locale("id", "ID")).format(new Date());
        ShareImageExporter.ShiftReportData data = new ShareImageExporter.ShiftReportData(
                timestamp,
                tvAnalyticsTotalRevenue != null ? tvAnalyticsTotalRevenue.getText().toString() : "Rp 0",
                tvAnalyticsQrisSummary != null ? tvAnalyticsQrisSummary.getText().toString() : "-",
                tvAnalyticsOrdersMetric != null ? tvAnalyticsOrdersMetric.getText().toString() : "0 Pesanan",
                tvAnalyticsOrdersSub != null ? tvAnalyticsOrdersSub.getText().toString() : "-",
                tvAnalyticsSongsMetric != null ? tvAnalyticsSongsMetric.getText().toString() : "0 Lagu",
                tvAnalyticsSongsSub != null ? tvAnalyticsSongsSub.getText().toString() : "-",
                tvAnalyticsTopMenus != null ? tvAnalyticsTopMenus.getText().toString() : "-",
                tvAnalyticsTopSongs != null ? tvAnalyticsTopSongs.getText().toString() : "-",
                tvAnalyticsActiveTables != null ? tvAnalyticsActiveTables.getText().toString() : "-"
        );
        ShareImageExporter.shareShiftReportPng(this, data);
    }

    private void updateOrdersBadge(int waitingCount) {
        if (bottomNavBarista == null) return;
        if (waitingCount > 0) {
            BadgeDrawable badge = bottomNavBarista.getOrCreateBadge(R.id.nav_barista_orders);
            badge.setVisible(true);
            badge.setNumber(waitingCount);
            badge.setBackgroundColor(ContextCompat.getColor(this, R.color.vh_danger));
            badge.setBadgeTextColor(Color.WHITE);
        } else {
            bottomNavBarista.removeBadge(R.id.nav_barista_orders);
        }
    }

    private void playOrderAlertSound() {
        try {
            Uri notifUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            if (notifUri != null) {
                Ringtone ringtone = RingtoneManager.getRingtone(getApplicationContext(), notifUri);
                if (ringtone != null) {
                    ringtone.play();
                    return;
                }
            }
        } catch (Exception ignored) {}

        try {
            ToneGenerator toneGen = new ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85);
            toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 300);
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(toneGen::release, 400);
        } catch (Exception ignored) {}
    }

    private void showChangePinDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_change_pin, null);
        EditText etOldPin = dialogView.findViewById(R.id.etOldPin);
        EditText etNewPin = dialogView.findViewById(R.id.etNewPin);
        EditText etConfirmNewPin = dialogView.findViewById(R.id.etConfirmNewPin);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Ganti PIN Barista")
                .setMessage("PIN digunakan untuk masuk ke Mode Barista di perangkat ini maupun perangkat kasir lain.")
                .setView(dialogView)
                .setPositiveButton("Simpan PIN", (dialog, which) -> {
                    String oldPin = etOldPin.getText().toString().trim();
                    String newPin = etNewPin.getText().toString().trim();
                    String confirmPin = etConfirmNewPin.getText().toString().trim();

                    if (oldPin.isEmpty()) {
                        Toast.makeText(this, "PIN lama wajib diisi", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (newPin.length() < 4 || newPin.length() > 6) {
                        Toast.makeText(this, "PIN baru harus 4–6 digit angka", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (!newPin.equals(confirmPin)) {
                        Toast.makeText(this, "Konfirmasi PIN baru tidak cocok", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    firebaseRepo.fetchBaristaPin(new FirebaseRepository.PinCallback() {
                        @Override
                        public void onPinLoaded(String currentCloudPin) {
                            if (!oldPin.equals(currentCloudPin)) {
                                runOnUiThread(() -> Toast.makeText(BaristaActivity.this,
                                        "PIN lama salah!", Toast.LENGTH_SHORT).show());
                                return;
                            }
                            firebaseRepo.updateBaristaPin(newPin, new FirebaseRepository.ActionCallback() {
                                @Override
                                public void onSuccess() {
                                    runOnUiThread(() -> Toast.makeText(BaristaActivity.this,
                                            "PIN Barista berhasil diperbarui!", Toast.LENGTH_SHORT).show());
                                }

                                @Override
                                public void onError(String message) {
                                    runOnUiThread(() -> Toast.makeText(BaristaActivity.this,
                                            "Gagal menyimpan PIN: " + message, Toast.LENGTH_SHORT).show());
                                }
                            });
                        }

                        @Override
                        public void onError(String message) {
                            runOnUiThread(() -> Toast.makeText(BaristaActivity.this,
                                    "Gagal memverifikasi PIN: " + message, Toast.LENGTH_SHORT).show());
                        }
                    });
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private void showAddMenuDialog() {
        pendingMenuPhotoBase64 = "";
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_menu, null);
        EditText etName = dialogView.findViewById(R.id.etDialogMenuName);
        Spinner spCategory = dialogView.findViewById(R.id.spDialogMenuCategory);
        EditText etPrice = dialogView.findViewById(R.id.etDialogMenuPrice);
        EditText etDesc = dialogView.findViewById(R.id.etDialogMenuDesc);

        activeDialogMenuPreview = dialogView.findViewById(R.id.ivDialogMenuPreview);
        activeDialogMenuPlaceholder = dialogView.findViewById(R.id.ivDialogMenuPlaceholder);
        activeDialogPhotoStatus = dialogView.findViewById(R.id.tvDialogPhotoStatus);
        TextView btnPickMenuPhoto = dialogView.findViewById(R.id.btnPickMenuPhoto);

        if (btnPickMenuPhoto != null) {
            btnPickMenuPhoto.setOnClickListener(v -> menuPhotoPickerLauncher.launch("image/*"));
        }

        String[] cats = new String[]{"Coffee", "Non-Coffee", "Snack", "Main Course"};
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(this, R.layout.item_spinner_dark, cats);
        catAdapter.setDropDownViewResource(R.layout.item_spinner_dropdown_dark);
        spCategory.setAdapter(catAdapter);

        androidx.appcompat.app.AlertDialog addMenuDialog = new MaterialAlertDialogBuilder(this)
                .setTitle("Tambah Menu Kafe Baru")
                .setView(dialogView)
                .setPositiveButton("Simpan Menu", null)
                .setNegativeButton("Batal", (d, w) -> pendingMenuPhotoBase64 = "")
                .create();

        addMenuDialog.show();
        addMenuDialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String priceStr = etPrice.getText().toString().trim();
            String desc = etDesc.getText().toString().trim();
            String cat = (String) spCategory.getSelectedItem();

            etName.setError(null);
            etPrice.setError(null);

            if (name.isEmpty()) {
                etName.setError("Nama menu wajib diisi");
                etName.requestFocus();
                Toast.makeText(this, "Nama menu tidak boleh kosong", Toast.LENGTH_SHORT).show();
                return;
            }
            if (priceStr.isEmpty()) {
                etPrice.setError("Harga menu wajib diisi");
                etPrice.requestFocus();
                Toast.makeText(this, "Harga menu tidak boleh kosong", Toast.LENGTH_SHORT).show();
                return;
            }
            int price;
            try {
                price = Integer.parseInt(priceStr);
                if (price < 1000) {
                    etPrice.setError("Minimal harga Rp 1.000");
                    etPrice.requestFocus();
                    Toast.makeText(this, "Minimal harga menu Rp 1.000", Toast.LENGTH_SHORT).show();
                    return;
                }
            } catch (NumberFormatException e) {
                etPrice.setError("Masukkan angka harga yang valid");
                etPrice.requestFocus();
                Toast.makeText(this, "Format harga tidak valid", Toast.LENGTH_SHORT).show();
                return;
            }

            int id = (int) (System.currentTimeMillis() % 100000);
            MenuItemModel newItem = new MenuItemModel(
                    id,
                    name,
                    cat,
                    price,
                    desc.isEmpty() ? "Menu spesial kafe VibeHub" : desc,
                    pendingMenuPhotoBase64,
                    "#B45309",
                    true
            );
            firebaseRepo.addMenuItem(newItem);
            pendingMenuPhotoBase64 = "";
            Toast.makeText(this, "Menu \"" + name + "\" ditambahkan!", Toast.LENGTH_SHORT).show();
            addMenuDialog.dismiss();
        });
    }

    private void openMenuPhotoCropDialog(@Nullable Uri uri) {
        if (uri == null) return;
        Bitmap source = decodeScaledBitmap(uri, 1080);
        if (source == null) {
            Toast.makeText(this, "Gagal membaca file gambar", Toast.LENGTH_SHORT).show();
            return;
        }

        View cropDialogView = getLayoutInflater().inflate(R.layout.dialog_crop_image, null);
        SquareCropImageView cropView = cropDialogView.findViewById(R.id.squareCropView);
        cropView.setImageBitmap(source);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Sesuaikan Foto Menu (1:1)")
                .setView(cropDialogView)
                .setPositiveButton("Terapkan Crop", (d, w) -> {
                    Bitmap cropped = cropView.getCroppedBitmap(360);
                    if (cropped == null) {
                        Toast.makeText(this, "Gagal memotong gambar", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    cropped.compress(Bitmap.CompressFormat.JPEG, 72, baos);
                    byte[] bytes = baos.toByteArray();
                    pendingMenuPhotoBase64 = "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP);

                    if (activeDialogMenuPreview != null) {
                        activeDialogMenuPreview.setImageBitmap(cropped);
                        activeDialogMenuPreview.setVisibility(View.VISIBLE);
                    }
                    if (activeDialogMenuPlaceholder != null) {
                        activeDialogMenuPlaceholder.setVisibility(View.GONE);
                    }
                    if (activeDialogPhotoStatus != null) {
                        int kb = Math.max(1, bytes.length / 1024);
                        activeDialogPhotoStatus.setText("Foto 1:1 siap disimpan (" + kb + " KB)");
                    }
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    @Nullable
    private Bitmap decodeScaledBitmap(@NonNull Uri uri, int maxDim) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream is = getContentResolver().openInputStream(uri)) {
                if (is == null) return null;
                BitmapFactory.decodeStream(is, null, bounds);
            }
            int sampleSize = 1;
            int w = bounds.outWidth;
            int h = bounds.outHeight;
            while (w / sampleSize > maxDim * 2 || h / sampleSize > maxDim * 2) {
                sampleSize *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sampleSize;
            try (InputStream is2 = getContentResolver().openInputStream(uri)) {
                if (is2 == null) return null;
                return BitmapFactory.decodeStream(is2, null, opts);
            }
        } catch (Exception e) {
            return null;
        }
    }

    private void filterBaristaCatalog() {
        displayedCatalogSongs.clear();
        String q = etSearchBaristaCatalog.getText().toString().trim().toLowerCase(Locale.getDefault());
        for (SongModel s : allCatalogSongs) {
            if (q.isEmpty()
                    || (s.getTitle() != null && s.getTitle().toLowerCase(Locale.getDefault()).contains(q))
                    || (s.getArtist() != null && s.getArtist().toLowerCase(Locale.getDefault()).contains(q))) {
                displayedCatalogSongs.add(s);
            }
        }
        tvBaristaCatalogCount.setText(displayedCatalogSongs.size() + " Lagu di Katalog Kafe");
        catalogAdapter.notifyDataSetChanged();
    }

    private void updateHostUI() {
        if (currentPlaying != null) {
            tvHostTitle.setText(currentPlaying.getSongTitle());
            tvHostArtist.setText(currentPlaying.getArtist() + " • " + currentPlaying.getGenre());
            String tableLabel = currentPlaying.getTableNumber();
            if ("Playlist Kafe".equals(tableLabel)) {
                tvHostRequester.setText("Playlist Kafe • " + currentPlaying.getRequesterName());
            } else {
                tvHostRequester.setText("Request " + tableLabel + " • " + currentPlaying.getRequesterName());
            }
            if (tvHostNotes != null) {
                String notes = currentPlaying.getNotes() != null ? currentPlaying.getNotes().trim() : "";
                if (!notes.isEmpty() && !"Playlist Kafe".equals(tableLabel)) {
                    tvHostNotes.setText("“" + notes + "”");
                    tvHostNotes.setVisibility(View.VISIBLE);
                } else {
                    tvHostNotes.setVisibility(View.GONE);
                }
            }
            tvHostDuration.setText(currentPlaying.getFormattedDuration());
            seekBarHost.setMax(currentPlaying.getDurationSeconds());

            String coverUrl = currentPlaying.getCoverUrl();
            if (coverUrl != null && !coverUrl.trim().isEmpty()) {
                ivVinylCover.setVisibility(View.VISIBLE);
                tvVinylInitial.setVisibility(View.GONE);
                viewVinylHole.setVisibility(View.VISIBLE);
                if (!coverUrl.equals(lastCoverLoaded)) {
                    lastCoverLoaded = coverUrl;
                    loadCoverAndPalette(coverUrl);
                }
            } else {
                lastCoverLoaded = "";
                ivVinylCover.setVisibility(View.GONE);
                tvVinylInitial.setVisibility(View.VISIBLE);
                viewVinylHole.setVisibility(View.GONE);
                String initial = (currentPlaying.getSongTitle() != null && !currentPlaying.getSongTitle().isEmpty())
                        ? currentPlaying.getSongTitle().substring(0, 1).toUpperCase()
                        : "♪";
                tvVinylInitial.setText(initial);
                resetPlayerGradient();
            }
            bindBaristaVibeStream(currentPlaying.getFirebaseKey());
        } else {
            lastCoverLoaded = "";
            tvHostTitle.setText("Belum Ada Lagu Aktif");
            tvHostArtist.setText("Tekan Play atau pilih lagu dari Kelola Katalog");
            tvHostRequester.setText("Sound System Idle");
            if (tvHostNotes != null) tvHostNotes.setVisibility(View.GONE);
            if (tvHostVibeSummary != null) tvHostVibeSummary.setVisibility(View.GONE);
            ivVinylCover.setVisibility(View.GONE);
            tvVinylInitial.setVisibility(View.VISIBLE);
            tvVinylInitial.setText("♪");
            tvHostElapsed.setText("00:00");
            tvHostDuration.setText("00:00");
            resetPlayerGradient();
            bindBaristaVibeStream("global_idle");
        }

        adapter.notifyDataSetChanged();
        tvHostQueueCount.setText(queueList.size() + " Lagu Antre");
        tvHostEmptyQueue.setVisibility(queueList.isEmpty() ? View.VISIBLE : View.GONE);
        rvBaristaQueue.setVisibility(queueList.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void bindBaristaVibeStream(String trackKey) {
        String safeKey = (trackKey != null && !trackKey.trim().isEmpty()) ? trackKey.trim() : "global_idle";
        if (safeKey.equals(activeBaristaReactionKey) && vibeReactionsListener != null) {
            return;
        }
        if (vibeReactionsListener != null) {
            firebaseRepo.removeVibeReactionsListener(activeBaristaReactionKey, vibeReactionsListener);
        }
        activeBaristaReactionKey = safeKey;
        vibeReactionsListener = firebaseRepo.listenToVibeReactions(safeKey, (chill, hype, soul) -> runOnUiThread(() -> {
            if (tvHostVibeSummary == null) return;
            int total = chill + hype + soul;
            if (total > 0) {
                tvHostVibeSummary.setVisibility(View.VISIBLE);
                tvHostVibeSummary.setText("Crowd Vibe: Chill " + chill + "  •  Menyala " + hype + "  •  Galau " + soul);
                tvHostVibeSummary.animate().scaleX(1.06f).scaleY(1.06f).setDuration(90).withEndAction(() ->
                        tvHostVibeSummary.animate().scaleX(1f).scaleY(1f).setDuration(90).start()
                ).start();
            } else {
                tvHostVibeSummary.setVisibility(View.GONE);
            }
        }));
    }

    private void refreshTableCallsBannerUI() {
        if (cardTableCallsBanner == null) return;
        if (activeTableCallsList.isEmpty()) {
            cardTableCallsBanner.setVisibility(View.GONE);
            return;
        }
        cardTableCallsBanner.setVisibility(View.VISIBLE);
        tvTableCallsTitle.setText("PANGGILAN LAYANAN MEJA (" + activeTableCallsList.size() + ")");
        StringBuilder sb = new StringBuilder();
        int limit = Math.min(3, activeTableCallsList.size());
        for (int i = 0; i < limit; i++) {
            if (i > 0) sb.append("\n");
            TableCallModel c = activeTableCallsList.get(i);
            String timePart = (c.getCreatedAt() != null && !c.getCreatedAt().isEmpty())
                    ? " (" + c.getCreatedAt() + ")" : "";
            sb.append(c.getTableNumber()).append(" • ").append(c.getCallType()).append(timePart);
        }
        tvTableCallsList.setText(sb.toString());
    }

    private void loadCoverAndPalette(String coverUrl) {
        Glide.with(this)
                .asBitmap()
                .load(coverUrl)
                .into(new CustomTarget<Bitmap>() {
                    @Override
                    public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
                        ivVinylCover.setImageBitmap(resource);
                        Palette.from(resource).generate(palette -> {
                            if (palette == null || isFinishing()) return;
                            boolean isDark = ThemeHelper.isDarkActive(BaristaActivity.this);
                            int bgBase = ContextCompat.getColor(BaristaActivity.this, R.color.vh_bg);
                            int sample = isDark
                                    ? palette.getDarkVibrantColor(palette.getDarkMutedColor(bgBase))
                                    : palette.getLightVibrantColor(palette.getVibrantColor(bgBase));
                            int blended = ColorUtils.blendARGB(sample, bgBase, isDark ? 0.38f : 0.80f);
                            GradientDrawable grad = new GradientDrawable(
                                    GradientDrawable.Orientation.TOP_BOTTOM,
                                    new int[]{blended, bgBase}
                            );
                            layoutHostPlayerBg.setBackground(grad);
                        });
                    }

                    @Override
                    public void onLoadCleared(@Nullable Drawable placeholder) {}
                });
    }

    private void resetPlayerGradient() {
        layoutHostPlayerBg.setBackgroundColor(Color.TRANSPARENT);
    }

    private void setupYouTubePlayer() {
        if (webViewYouTube == null) return;
        youTubeController = new YouTubePlayerController(webViewYouTube, new YouTubePlayerController.Listener() {
            @Override
            public void onPlayingStateChanged(boolean playing) {
                if (!isUsingYouTubePlayer) return;
                int dur = currentPlaying != null && currentPlaying.getDurationSeconds() > 0
                        ? currentPlaying.getDurationSeconds() : 210;
                int pos = seekBarHost.getProgress();
                updatePlaybackUI(playing, pos, dur);
                syncPlaybackStateToCloud(playing, pos, dur, true);
            }

            @Override
            public void onProgress(int currentSec, int durationSec) {
                if (!isUsingYouTubePlayer) return;
                int safeDur = durationSec > 0 ? durationSec
                        : (currentPlaying != null && currentPlaying.getDurationSeconds() > 0
                        ? currentPlaying.getDurationSeconds() : 210);
                tvHostDuration.setText(formatTime(safeDur));
                boolean ytPlaying = youTubeController != null && youTubeController.isPlaying();
                updatePlaybackUI(ytPlaying, currentSec, safeDur);
                syncPlaybackStateToCloud(ytPlaying, currentSec, safeDur, false);
            }

            @Override
            public void onEnded() {
                if (!isUsingYouTubePlayer) return;
                advanceAndPlayNext();
            }

            @Override
            public void onError(int errorCode) {
                if (!isUsingYouTubePlayer) return;
                Toast.makeText(BaristaActivity.this,
                        "Video YouTube tidak mendukung embed (kode " + errorCode + "), lanjut lagu berikutnya",
                        Toast.LENGTH_SHORT).show();
                advanceAndPlayNext();
            }
        });
    }

    private void toggleYouTubePlayPause() {
        if (youTubeController == null) return;
        boolean targetPlaying = !youTubeController.isPlaying();
        if (targetPlaying) {
            youTubeController.play();
        } else {
            youTubeController.pause();
        }
        int dur = currentPlaying != null && currentPlaying.getDurationSeconds() > 0
                ? currentPlaying.getDurationSeconds() : 210;
        int pos = seekBarHost.getProgress();
        updatePlaybackUI(targetPlaying, pos, dur);
        syncPlaybackStateToCloud(targetPlaying, pos, dur, true);
    }

    private void seekYouTubeTo(int seconds) {
        if (youTubeController != null) {
            youTubeController.seekTo(seconds);
        }
        tvHostElapsed.setText(formatTime(seconds));
        seekBarHost.setProgress(seconds);
        int dur = currentPlaying != null && currentPlaying.getDurationSeconds() > 0
                ? currentPlaying.getDurationSeconds() : 210;
        boolean playing = youTubeController != null && youTubeController.isPlaying();
        syncPlaybackStateToCloud(playing, seconds, dur, true);
    }

    private void stopYouTubePlayer() {
        if (youTubeController != null) {
            youTubeController.stop();
        }
    }

    private void stopAllHostPlayback() {
        hasUserInitiatedPlayback = false;
        isUsingYouTubePlayer = false;
        stopYouTubePlayer();
        Intent stopIntent = new Intent(this, BaristaAudioService.class);
        stopIntent.setAction(BaristaAudioService.ACTION_STOP);
        startService(stopIntent);
        syncPlaybackStateToCloud(false, 0, 0, true);
    }

    private void syncPlaybackStateToCloud(boolean playing, int positionSec, int durationSec, boolean force) {
        String trackKey = currentPlaying != null && currentPlaying.getFirebaseKey() != null
                ? currentPlaying.getFirebaseKey() : "";
        long now = System.currentTimeMillis();
        boolean stateChanged = (playing != lastSyncedPlaying) || !trackKey.equals(lastSyncedTrackKey);
        boolean heartbeatDue = playing && (now - lastHeartbeatSyncMs >= 8000L);
        if (!force && !stateChanged && !heartbeatDue) {
            return;
        }
        lastSyncedPlaying = playing;
        lastSyncedTrackKey = trackKey;
        lastHeartbeatSyncMs = now;
        firebaseRepo.updatePlaybackState(trackKey, playing, positionSec, durationSec);
    }

    private void tryRestoreCloudPlayback() {
        if (hasRestoredCloudPlayback || currentPlaying == null) return;

        // Jika AudioService lokal sudah aktif memutar, langsung sinkronkan ke UI
        if (isBound && audioService != null && audioService.isPlaying()) {
            hasRestoredCloudPlayback = true;
            hasUserInitiatedPlayback = true;
            lastStartedKey = currentPlaying.getFirebaseKey() != null ? currentPlaying.getFirebaseKey() : "";
            updatePlaybackUI(true, audioService.getElapsedSeconds(), audioService.getDurationSeconds());
            return;
        }

        // Tunggu sampai state cloud awal selesai dibaca
        if (!hasCheckedCloudResume) return;

        String trackKey = currentPlaying.getFirebaseKey() != null ? currentPlaying.getFirebaseKey() : "";
        int safeDur = currentPlaying.getDurationSeconds() > 0 ? currentPlaying.getDurationSeconds() : 210;

        if (initialCloudPlaybackState != null
                && !trackKey.isEmpty()
                && trackKey.equals(initialCloudPlaybackState.getTrackKey())) {
            int resumePos = initialCloudPlaybackState.computeCurrentPositionSeconds();
            if (resumePos >= safeDur && safeDur > 5) {
                resumePos = Math.max(0, safeDur - 2);
            }
            hasRestoredCloudPlayback = true;

            if (initialCloudPlaybackState.isPlaying()) {
                // Barista sebelumnya keluar dengan Back (status cloud masih PLAYING) -> lanjutkan dari posisi terakhir
                hasUserInitiatedPlayback = true;
                lastStartedKey = trackKey;
                lastSyncedPlaying = true;
                lastSyncedTrackKey = trackKey;
                startTrackInService(currentPlaying, resumePos);
            } else {
                // Status cloud memang PAUSED -> tampilkan posisi terakhir dalam keadaan jeda
                updatePlaybackUI(false, resumePos, safeDur);
            }
        } else if (initialCloudPlaybackState != null || isBound) {
            // Belum ada sesi aktif di cloud -> tampilkan status jeda di 00:00 (tanpa auto-play)
            updatePlaybackUI(false, 0, safeDur);
        }
    }

    private void startTrackInService(QueueRequestModel track) {
        startTrackInService(track, 0);
    }

    private void startTrackInService(QueueRequestModel track, int startSeconds) {
        boolean hasDirectAudio = track.getAudioUrl() != null
                && !track.getAudioUrl().trim().isEmpty()
                && !track.getAudioUrl().contains("youtube.com")
                && !track.getAudioUrl().contains("youtu.be");

        int safeDur = track.getDurationSeconds() > 0 ? track.getDurationSeconds() : 210;
        int safeStart = Math.max(0, Math.min(startSeconds, Math.max(0, safeDur - 1)));

        if (track.isYouTubeTrack() && !hasDirectAudio) {
            isUsingYouTubePlayer = true;
            if (isBound && audioService != null && audioService.isPlaying()) {
                audioService.togglePlayPause();
            }
            if (youTubeController != null) {
                youTubeController.loadVideo(track.getYoutubeVideoId(), safeStart, true);
            }
            updatePlaybackUI(true, safeStart, safeDur);
            syncPlaybackStateToCloud(true, safeStart, safeDur, true);
            return;
        }

        isUsingYouTubePlayer = false;
        stopYouTubePlayer();

        Intent intent = new Intent(this, BaristaAudioService.class);
        intent.setAction(BaristaAudioService.ACTION_PLAY);
        intent.putExtra(BaristaAudioService.EXTRA_TITLE, track.getSongTitle());
        intent.putExtra(BaristaAudioService.EXTRA_ARTIST, track.getArtist());
        intent.putExtra(BaristaAudioService.EXTRA_DURATION, safeDur);
        if (hasDirectAudio) {
            intent.putExtra(BaristaAudioService.EXTRA_AUDIO_URL, track.getAudioUrl());
        }
        ContextCompat.startForegroundService(this, intent);
        if (safeStart > 0 && isBound && audioService != null) {
            seekBarHost.postDelayed(() -> {
                if (isBound && audioService != null) {
                    audioService.seekToSeconds(safeStart);
                }
            }, 600);
        }
        syncPlaybackStateToCloud(true, safeStart, safeDur, true);
    }

    private void advanceAndPlayNext() {
        if (repeatMode == REPEAT_ONE && currentPlaying != null) {
            startTrackInService(currentPlaying);
            return;
        }
        if (repeatMode == REPEAT_ALL && currentPlaying != null && !queueList.isEmpty()) {
            // Masukkan kembali lagu yang selesai ke akhir antrean agar antrean berulang terus
            QueueRequestModel requeued = new QueueRequestModel(
                    currentPlaying.getSongId(),
                    currentPlaying.getSongTitle(),
                    currentPlaying.getArtist(),
                    currentPlaying.getGenre(),
                    currentPlaying.getDurationSeconds(),
                    currentPlaying.getRequesterName(),
                    currentPlaying.getTableNumber(),
                    currentPlaying.getNotes(),
                    0,
                    false,
                    false,
                    QueueRequestModel.STATUS_QUEUED,
                    currentPlaying.getCreatedAt()
            );
            requeued.setCoverUrl(currentPlaying.getCoverUrl());
            requeued.setAudioUrl(currentPlaying.getAudioUrl());
            requeued.setYoutubeVideoId(currentPlaying.getYoutubeVideoId());
            requeued.setTimestamp(System.currentTimeMillis());
            firebaseRepo.submitRequest(requeued);
        }
        if (!queueList.isEmpty()) {
            if (isShuffle && queueList.size() > 1) {
                QueueRequestModel randomPick = queueList.get(random.nextInt(queueList.size()));
                String currentKey = currentPlaying != null ? currentPlaying.getFirebaseKey() : null;
                firebaseRepo.playSpecificRequestNow(randomPick.getFirebaseKey(), currentKey);
                Toast.makeText(this, "Acak: " + randomPick.getSongTitle(), Toast.LENGTH_SHORT).show();
                return;
            }
            QueueRequestModel next = firebaseRepo.advanceNextTrack(currentPlaying, queueList);
            if (next != null) {
                Toast.makeText(this, "Auto-Play: " + next.getSongTitle(), Toast.LENGTH_SHORT).show();
                return;
            }
        }
        if (repeatMode == REPEAT_ALL && currentPlaying != null) {
            startTrackInService(currentPlaying);
            return;
        }
        if (!allCatalogSongs.isEmpty()) {
            playNextFromCatalog("Auto-DJ Kafe: ");
        } else {
            firebaseRepo.advanceNextTrack(currentPlaying, queueList);
            syncPlaybackStateToCloud(false, 0, 0, true);
            Toast.makeText(this, "Antrean dan katalog lagu kosong", Toast.LENGTH_SHORT).show();
        }
    }

    private void playNextFromCatalog(String toastPrefix) {
        if (allCatalogSongs.isEmpty()) return;
        SongModel picked;
        if (isShuffle && allCatalogSongs.size() > 1) {
            picked = allCatalogSongs.get(random.nextInt(allCatalogSongs.size()));
            if (currentPlaying != null && picked.getTitle() != null
                    && picked.getTitle().equals(currentPlaying.getSongTitle())) {
                picked = allCatalogSongs.get((allCatalogSongs.indexOf(picked) + 1) % allCatalogSongs.size());
            }
        } else {
            if (catalogAutoIndex >= allCatalogSongs.size()) {
                catalogAutoIndex = 0;
            }
            picked = allCatalogSongs.get(catalogAutoIndex);
            if (allCatalogSongs.size() > 1 && currentPlaying != null
                    && picked.getTitle() != null
                    && picked.getTitle().equals(currentPlaying.getSongTitle())) {
                catalogAutoIndex = (catalogAutoIndex + 1) % allCatalogSongs.size();
                picked = allCatalogSongs.get(catalogAutoIndex);
            }
            catalogAutoIndex = (catalogAutoIndex + 1) % allCatalogSongs.size();
        }
        playSongFromCatalog(picked, toastPrefix);
    }

    private void playSongFromCatalog(SongModel song, String toastPrefix) {
        String currentKey = currentPlaying != null ? currentPlaying.getFirebaseKey() : null;
        firebaseRepo.playCatalogSongAsHost(song, currentKey);
        Toast.makeText(this, toastPrefix + song.getTitle(), Toast.LENGTH_SHORT).show();
    }

    private void updatePlaybackUI(boolean isPlaying, int elapsedSec, int durationSec) {
        btnHostPlayPause.setImageResource(isPlaying ? R.drawable.ic_pause : R.drawable.ic_play);
        seekBarHost.setMax(durationSec > 0 ? durationSec : 240);
        seekBarHost.setProgress(elapsedSec);
        tvHostElapsed.setText(formatTime(elapsedSec));

        if (isPlaying) {
            if (!vinylAnimator.isStarted()) vinylAnimator.start();
            else if (vinylAnimator.isPaused()) vinylAnimator.resume();
        } else {
            if (vinylAnimator.isRunning()) vinylAnimator.pause();
        }
    }

    private String formatTime(int totalSeconds) {
        int mins = totalSeconds / 60;
        int secs = totalSeconds % 60;
        return String.format(Locale.getDefault(), "%02d:%02d", mins, secs);
    }

    @Override
    public void onStateChanged(boolean isPlaying, int elapsedSeconds, int durationSeconds) {
        runOnUiThread(() -> {
            if (isUsingYouTubePlayer) return;
            updatePlaybackUI(isPlaying, elapsedSeconds, durationSeconds);
            if (hasUserInitiatedPlayback) {
                syncPlaybackStateToCloud(isPlaying, elapsedSeconds, durationSeconds, false);
            }
        });
    }

    @Override
    public void onTrackCompleted() {
        runOnUiThread(() -> {
            if (isUsingYouTubePlayer) return;
            advanceAndPlayNext();
        });
    }
}
