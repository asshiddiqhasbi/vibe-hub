package com.example.vibehub;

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
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.vibehub.adapter.SongCatalogAdapter;
import com.example.vibehub.database.DatabaseHelper;
import com.example.vibehub.database.FirebaseRepository;
import com.example.vibehub.database.QrisPaymentHelper;
import com.example.vibehub.database.YouTubeSearchHelper;
import com.example.vibehub.model.CafeOrderModel;
import com.example.vibehub.model.QueueRequestModel;
import com.example.vibehub.model.SongModel;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.firebase.database.ValueEventListener;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class FormRequestActivity extends AppCompatActivity {

    private static final int MIN_PRIORITY_BID = 5000;

    private DatabaseHelper db;
    private FirebaseRepository firebaseRepo;
    private ValueEventListener catalogListener;
    private SharedPreferences prefs;

    private ImageButton btnFormBack;
    private TextView tvFormHeaderTitle, tvFormTablePill;

    // Selected Song Preview
    private MaterialCardView cardSelectedSong;
    private ImageView ivSelectedSongCover;
    private TextView tvSelectedSongInitial, tvSelectedSongTitle, tvSelectedSongMeta, btnChangeSelectedSong;

    // Inline Unified Song Picker (Catalog + YouTube)
    private LinearLayout layoutSongPicker;
    private EditText etFormSongSearch;
    private ProgressBar progressFormYtSearch;
    private RecyclerView rvFormSongResults;
    private SongCatalogAdapter songPickerAdapter;
    private final ArrayList<SongModel> allCatalogSongs = new ArrayList<>();
    private final ArrayList<SongModel> displayedPickerSongs = new ArrayList<>();
    private final Handler ytSearchHandler = new Handler(Looper.getMainLooper());
    private Runnable ytSearchRunnable;
    private int ytSearchGen = 0;

    // Form Fields
    private EditText etFormName, etFormNotes;

    // Priority Bidding
    private MaterialCardView cardPriorityOption;
    private LinearLayout rowBonusToken, layoutPaidBidOptions;
    private TextView tvBonusTokenLabel, btnBid5k, btnBid10k, btnBid20k, btnPayPriorityBid, tvBidPaidStatus;
    private MaterialSwitch switchUsePriority;
    private EditText etPriorityBidAmount;
    private MaterialButton btnSubmitRequest;

    private SongModel selectedSong = null;
    private QueueRequestModel editRequestItem = null;
    private String lockedTableNumber = "Meja 04";
    private int availablePriorityTokens = 0;
    private int paidQrisBidAmount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_form_request);

        db = new DatabaseHelper(this);
        firebaseRepo = new FirebaseRepository();
        prefs = getSharedPreferences(PengunjungActivity.PREFS_NAME, MODE_PRIVATE);

        initViews();
        setupSongPicker();
        handleIntentExtras();
        setupListeners();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (catalogListener != null) {
            firebaseRepo.removeCatalogListener(catalogListener);
            catalogListener = null;
        }
        if (ytSearchRunnable != null) {
            ytSearchHandler.removeCallbacks(ytSearchRunnable);
        }
    }

    private void initViews() {
        btnFormBack = findViewById(R.id.btnFormBack);
        tvFormHeaderTitle = findViewById(R.id.tvFormHeaderTitle);
        tvFormTablePill = findViewById(R.id.tvFormTablePill);

        cardSelectedSong = findViewById(R.id.cardSelectedSong);
        ivSelectedSongCover = findViewById(R.id.ivSelectedSongCover);
        tvSelectedSongInitial = findViewById(R.id.tvSelectedSongInitial);
        tvSelectedSongTitle = findViewById(R.id.tvSelectedSongTitle);
        tvSelectedSongMeta = findViewById(R.id.tvSelectedSongMeta);
        btnChangeSelectedSong = findViewById(R.id.btnChangeSelectedSong);

        layoutSongPicker = findViewById(R.id.layoutSongPicker);
        etFormSongSearch = findViewById(R.id.etFormSongSearch);
        progressFormYtSearch = findViewById(R.id.progressFormYtSearch);
        rvFormSongResults = findViewById(R.id.rvFormSongResults);

        etFormName = findViewById(R.id.etFormName);
        etFormNotes = findViewById(R.id.etFormNotes);

        cardPriorityOption = findViewById(R.id.cardPriorityOption);
        rowBonusToken = findViewById(R.id.rowBonusToken);
        layoutPaidBidOptions = findViewById(R.id.layoutPaidBidOptions);
        tvBonusTokenLabel = findViewById(R.id.tvBonusTokenLabel);
        switchUsePriority = findViewById(R.id.switchUsePriority);
        btnBid5k = findViewById(R.id.btnBid5k);
        btnBid10k = findViewById(R.id.btnBid10k);
        btnBid20k = findViewById(R.id.btnBid20k);
        etPriorityBidAmount = findViewById(R.id.etPriorityBidAmount);
        btnPayPriorityBid = findViewById(R.id.btnPayPriorityBid);
        tvBidPaidStatus = findViewById(R.id.tvBidPaidStatus);
        btnSubmitRequest = findViewById(R.id.btnSubmitRequest);
    }

    private void setupSongPicker() {
        allCatalogSongs.clear();
        allCatalogSongs.addAll(db.getAllSongs());
        displayedPickerSongs.clear();
        displayedPickerSongs.addAll(allCatalogSongs);

        rvFormSongResults.setLayoutManager(new LinearLayoutManager(this));
        songPickerAdapter = new SongCatalogAdapter(this, displayedPickerSongs, song -> {
            selectSong(song);
            layoutSongPicker.setVisibility(View.GONE);
        });
        rvFormSongResults.setAdapter(songPickerAdapter);

        catalogListener = firebaseRepo.listenToCatalog(new FirebaseRepository.CatalogListener() {
            @Override
            public void onCatalogUpdated(List<SongModel> songs) {
                if (songs != null && !songs.isEmpty()) {
                    allCatalogSongs.clear();
                    allCatalogSongs.addAll(songs);
                    runOnUiThread(() -> filterPickerSongs());
                }
            }

            @Override
            public void onError(String message) {}
        });
    }

    private void selectSong(SongModel song) {
        if (song == null) return;
        this.selectedSong = song;
        cardSelectedSong.setVisibility(View.VISIBLE);
        tvSelectedSongTitle.setText(song.getTitle());
        tvSelectedSongMeta.setText(song.getArtist() + " • " + song.getGenre() + " • " + song.getFormattedDuration());

        String cover = song.getCoverUrl();
        if (cover != null && !cover.trim().isEmpty()) {
            ivSelectedSongCover.setVisibility(View.VISIBLE);
            tvSelectedSongInitial.setVisibility(View.GONE);
            Glide.with(this).load(cover).centerCrop().into(ivSelectedSongCover);
        } else {
            ivSelectedSongCover.setVisibility(View.GONE);
            tvSelectedSongInitial.setVisibility(View.VISIBLE);
            String init = (song.getTitle() != null && !song.getTitle().isEmpty())
                    ? song.getTitle().substring(0, 1).toUpperCase(Locale.getDefault()) : "♪";
            tvSelectedSongInitial.setText(init);
        }
    }

    private void filterPickerSongs() {
        String rawQuery = etFormSongSearch != null ? etFormSongSearch.getText().toString().trim() : "";
        String q = rawQuery.toLowerCase(Locale.getDefault());
        displayedPickerSongs.clear();
        for (SongModel s : allCatalogSongs) {
            if (q.isEmpty()
                    || (s.getTitle() != null && s.getTitle().toLowerCase(Locale.getDefault()).contains(q))
                    || (s.getArtist() != null && s.getArtist().toLowerCase(Locale.getDefault()).contains(q))) {
                displayedPickerSongs.add(s);
            }
        }
        songPickerAdapter.notifyDataSetChanged();

        if (ytSearchRunnable != null) {
            ytSearchHandler.removeCallbacks(ytSearchRunnable);
        }
        final int gen = ++ytSearchGen;
        if (rawQuery.length() >= 2) {
            progressFormYtSearch.setVisibility(View.VISIBLE);
            ytSearchRunnable = () -> YouTubeSearchHelper.searchYouTubeTracks(rawQuery, new YouTubeSearchHelper.YouTubeSearchCallback() {
                @Override
                public void onSuccess(List<SongModel> ytSongs) {
                    if (gen != ytSearchGen) return;
                    progressFormYtSearch.setVisibility(View.GONE);
                    if (ytSongs != null && !ytSongs.isEmpty()) {
                        for (SongModel yt : ytSongs) {
                            boolean exists = false;
                            for (SongModel cur : displayedPickerSongs) {
                                boolean sameId = yt.getYoutubeVideoId() != null && yt.getYoutubeVideoId().equals(cur.getYoutubeVideoId());
                                boolean sameTitle = cur.getTitle() != null && cur.getTitle().equalsIgnoreCase(yt.getTitle());
                                if (sameId || sameTitle) { exists = true; break; }
                            }
                            if (!exists) displayedPickerSongs.add(yt);
                        }
                        songPickerAdapter.notifyDataSetChanged();
                    }
                }

                @Override
                public void onError(String errorMessage) {
                    if (gen != ytSearchGen) return;
                    progressFormYtSearch.setVisibility(View.GONE);
                }
            });
            ytSearchHandler.postDelayed(ytSearchRunnable, 400);
        } else {
            progressFormYtSearch.setVisibility(View.GONE);
        }
    }

    private void handleIntentExtras() {
        if (getIntent().hasExtra("edit_request")) {
            editRequestItem = (QueueRequestModel) getIntent().getSerializableExtra("edit_request");
        }

        if (editRequestItem != null) {
            tvFormHeaderTitle.setText("Edit Catatan Request");
            btnSubmitRequest.setText("Simpan Perubahan");
            cardPriorityOption.setVisibility(View.GONE);
            layoutSongPicker.setVisibility(View.GONE);
            btnChangeSelectedSong.setVisibility(View.GONE);

            lockedTableNumber = editRequestItem.getTableNumber();
            tvFormTablePill.setText(lockedTableNumber);
            etFormName.setText(editRequestItem.getRequesterName());
            etFormNotes.setText(editRequestItem.getNotes());

            SongModel lockedSong = new SongModel(
                    editRequestItem.getSongId(),
                    editRequestItem.getSongTitle(),
                    editRequestItem.getArtist(),
                    editRequestItem.getGenre(),
                    editRequestItem.getDurationSeconds(),
                    "#1E6F50"
            );
            lockedSong.setCoverUrl(editRequestItem.getCoverUrl());
            lockedSong.setAudioUrl(editRequestItem.getAudioUrl());
            lockedSong.setYoutubeVideoId(editRequestItem.getYoutubeVideoId());
            selectSong(lockedSong);
        } else {
            lockedTableNumber = prefs.getString(PengunjungActivity.KEY_TABLE_NUM, "Meja 04");
            tvFormTablePill.setText(lockedTableNumber);
            etFormName.setText(prefs.getString(PengunjungActivity.KEY_USER_NAME, "Tamu " + lockedTableNumber));
            refreshPriorityCardUI();

            if (getIntent().hasExtra("selected_song")) {
                SongModel pre = (SongModel) getIntent().getSerializableExtra("selected_song");
                if (pre != null) {
                    selectSong(pre);
                    layoutSongPicker.setVisibility(View.GONE);
                }
            } else {
                cardSelectedSong.setVisibility(View.GONE);
                layoutSongPicker.setVisibility(View.VISIBLE);
            }
        }
    }

    private void refreshPriorityCardUI() {
        availablePriorityTokens = prefs.getInt(PengunjungActivity.KEY_PRIORITY_TOKENS, 0);
        if (availablePriorityTokens > 0) {
            rowBonusToken.setVisibility(View.VISIBLE);
            tvBonusTokenLabel.setText("Pakai Token Bonus Gratis (Bid Rp 5rb) • Sisa " + availablePriorityTokens);
            switchUsePriority.setChecked(paidQrisBidAmount <= 0);
        } else {
            rowBonusToken.setVisibility(View.GONE);
            switchUsePriority.setChecked(false);
        }

        if (paidQrisBidAmount >= MIN_PRIORITY_BID) {
            NumberFormat nf = NumberFormat.getInstance(new Locale("id", "ID"));
            tvBidPaidStatus.setVisibility(View.VISIBLE);
            tvBidPaidStatus.setText("Bid Priority Lunas: Rp " + nf.format(paidQrisBidAmount) + " • Siap masuk posisi #1");
            switchUsePriority.setChecked(false);
        } else {
            tvBidPaidStatus.setVisibility(View.GONE);
        }
        updatePaidBidVisibility();
    }

    private void updatePaidBidVisibility() {
        if (layoutPaidBidOptions == null) return;
        boolean usingFreeToken = availablePriorityTokens > 0 && switchUsePriority.isChecked();
        layoutPaidBidOptions.setVisibility(usingFreeToken ? View.GONE : View.VISIBLE);
    }

    private void selectBidPreset(int amount, TextView activeBtn) {
        etPriorityBidAmount.setText(String.valueOf(amount));
        TextView[] allBtns = new TextView[]{btnBid5k, btnBid10k, btnBid20k};
        for (TextView b : allBtns) {
            boolean isActive = (b == activeBtn);
            b.setBackgroundResource(isActive ? R.drawable.bg_pill_amber : R.drawable.bg_pill_dark);
            b.setTextColor(ContextCompat.getColor(this,
                    isActive ? R.color.vh_accent_amber : R.color.vh_text_primary));
        }
    }

    private void setupListeners() {
        btnFormBack.setOnClickListener(v -> finish());

        btnChangeSelectedSong.setOnClickListener(v -> {
            layoutSongPicker.setVisibility(View.VISIBLE);
            etFormSongSearch.requestFocus();
        });

        etFormSongSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterPickerSongs();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        btnBid5k.setOnClickListener(v -> selectBidPreset(5000, btnBid5k));
        btnBid10k.setOnClickListener(v -> selectBidPreset(10000, btnBid10k));
        btnBid20k.setOnClickListener(v -> selectBidPreset(20000, btnBid20k));
        switchUsePriority.setOnCheckedChangeListener((buttonView, isChecked) -> updatePaidBidVisibility());

        btnPayPriorityBid.setOnClickListener(v -> {
            String rawBid = etPriorityBidAmount.getText().toString().trim();
            int bidValue = 0;
            try {
                bidValue = Integer.parseInt(rawBid);
            } catch (NumberFormatException ignored) {}

            if (bidValue < MIN_PRIORITY_BID) {
                etPriorityBidAmount.setError("Minimal bid Rp 5.000");
                return;
            }

            final int finalBid = bidValue;
            String txCode = CafeOrderModel.generateOrderCode(System.currentTimeMillis());
            String songLabel = selectedSong != null ? selectedSong.getTitle() : "Request Lagu";
            QrisPaymentHelper.showQrisPaymentDialog(
                    this,
                    txCode,
                    "Priority Bid: " + songLabel,
                    finalBid,
                    () -> {
                        paidQrisBidAmount = finalBid;
                        refreshPriorityCardUI();
                        NumberFormat nf = NumberFormat.getInstance(new Locale("id", "ID"));
                        Toast.makeText(this,
                                "Bid Priority Rp " + nf.format(finalBid) + " lunas! Tekan Kirim ke Antrean.",
                                Toast.LENGTH_LONG).show();
                    }
            );
        });

        btnSubmitRequest.setOnClickListener(v -> {
            String name = etFormName.getText().toString().trim();
            String table = (lockedTableNumber != null && !lockedTableNumber.trim().isEmpty())
                    ? lockedTableNumber.trim()
                    : prefs.getString(PengunjungActivity.KEY_TABLE_NUM, "Meja 04");
            String notes = etFormNotes.getText().toString().trim();

            if (name.isEmpty()) {
                etFormName.setError("Nama wajib diisi");
                return;
            }

            prefs.edit()
                    .putString(PengunjungActivity.KEY_USER_NAME, name)
                    .apply();

            if (editRequestItem != null) {
                editRequestItem.setRequesterName(name);
                editRequestItem.setTableNumber(table);
                editRequestItem.setNotes(notes);
                firebaseRepo.updateRequest(editRequestItem);
                Toast.makeText(this, "Perubahan request disimpan ke cloud", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }

            if (selectedSong == null) {
                Toast.makeText(this, "Cari dan pilih lagu terlebih dahulu", Toast.LENGTH_SHORT).show();
                layoutSongPicker.setVisibility(View.VISIBLE);
                return;
            }

            boolean useBonusToken = paidQrisBidAmount < MIN_PRIORITY_BID
                    && availablePriorityTokens > 0
                    && switchUsePriority.isChecked();
            boolean isPriority = (paidQrisBidAmount >= MIN_PRIORITY_BID) || useBonusToken;
            int finalBidAmount = paidQrisBidAmount >= MIN_PRIORITY_BID
                    ? paidQrisBidAmount
                    : (useBonusToken ? MIN_PRIORITY_BID : 0);

            long nowMs = System.currentTimeMillis();
            if (!isPriority) {
                long lastFreeMs = prefs.getLong(PengunjungActivity.KEY_LAST_FREE_REQUEST_MS, 0L);
                long elapsed = nowMs - lastFreeMs;
                if (lastFreeMs > 0L && elapsed < PengunjungActivity.FREE_REQUEST_COOLDOWN_MS) {
                    long remainSec = Math.max(1L, (PengunjungActivity.FREE_REQUEST_COOLDOWN_MS - elapsed) / 1000L);
                    Toast.makeText(this,
                            "Jeda anti-spam aktif (" + remainSec + " detik lagi). Gunakan Priority Bid untuk langsung masuk antrean teratas!",
                            Toast.LENGTH_LONG).show();
                    return;
                }
            }

            String now = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(new Date());
            QueueRequestModel newReq = new QueueRequestModel(
                    selectedSong.getId(),
                    selectedSong.getTitle(),
                    selectedSong.getArtist(),
                    selectedSong.getGenre(),
                    selectedSong.getDurationSeconds(),
                    name,
                    table,
                    notes,
                    1,
                    false,
                    true,
                    QueueRequestModel.STATUS_QUEUED,
                    now
            );
            newReq.setPriority(isPriority);
            newReq.setPriorityBidAmount(finalBidAmount);
            newReq.setSessionId(prefs.getString(PengunjungActivity.KEY_VISITOR_SESSION_ID, ""));
            newReq.setCoverUrl(selectedSong.getCoverUrl());
            newReq.setAudioUrl(selectedSong.getAudioUrl());
            newReq.setYoutubeVideoId(selectedSong.getYoutubeVideoId());
            newReq.setTimestamp(nowMs);
            firebaseRepo.submitRequest(newReq);

            if (paidQrisBidAmount >= MIN_PRIORITY_BID) {
                NumberFormat nf = NumberFormat.getInstance(new Locale("id", "ID"));
                Toast.makeText(this, "Lagu Priority (Bid Rp " + nf.format(finalBidAmount) + ") masuk antrean teratas!", Toast.LENGTH_SHORT).show();
            } else if (useBonusToken) {
                prefs.edit().putInt(PengunjungActivity.KEY_PRIORITY_TOKENS, Math.max(0, availablePriorityTokens - 1)).apply();
                Toast.makeText(this, "Lagu Priority (Token Bonus) berhasil masuk antrean teratas!", Toast.LENGTH_SHORT).show();
            } else {
                prefs.edit().putLong(PengunjungActivity.KEY_LAST_FREE_REQUEST_MS, nowMs).apply();
                Toast.makeText(this, "Lagu berhasil dikirim ke antrean kafe!", Toast.LENGTH_SHORT).show();
            }
            finish();
        });
    }
}
