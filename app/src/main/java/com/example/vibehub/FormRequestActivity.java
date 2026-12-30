package com.example.vibehub;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.vibehub.database.DatabaseHelper;
import com.example.vibehub.database.FirebaseRepository;
import com.example.vibehub.database.QrisPaymentHelper;
import com.example.vibehub.model.CafeOrderModel;
import com.example.vibehub.model.QueueRequestModel;
import com.example.vibehub.model.SongModel;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class FormRequestActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private FirebaseRepository firebaseRepo;
    private ValueEventListener catalogListener;
    private SharedPreferences prefs;

    private ImageButton btnFormBack;
    private TextView tvFormHeaderTitle;
    private Spinner spinnerSongs;
    private EditText etFormName, etFormNotes;
    private MaterialCardView cardPriorityOption;
    private TextView tvPriorityCardHeader, tvPriorityTokenInfo, btnTopUpPriorityQris;
    private MaterialSwitch switchUsePriority;
    private MaterialButton btnSubmitRequest;
    private ArrayAdapter<SongModel> spinnerAdapter;
    private String lockedTableNumber = "Meja 04";
    private int availablePriorityTokens = 0;

    private ArrayList<SongModel> songsList = new ArrayList<>();
    private QueueRequestModel editRequestItem = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_form_request);

        db = new DatabaseHelper(this);
        firebaseRepo = new FirebaseRepository();
        prefs = getSharedPreferences(PengunjungActivity.PREFS_NAME, MODE_PRIVATE);

        initViews();
        loadSongsSpinner();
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
    }

    private void initViews() {
        btnFormBack = findViewById(R.id.btnFormBack);
        tvFormHeaderTitle = findViewById(R.id.tvFormHeaderTitle);
        spinnerSongs = findViewById(R.id.spinnerSongs);
        etFormName = findViewById(R.id.etFormName);
        etFormNotes = findViewById(R.id.etFormNotes);
        cardPriorityOption = findViewById(R.id.cardPriorityOption);
        tvPriorityCardHeader = findViewById(R.id.tvPriorityCardHeader);
        tvPriorityTokenInfo = findViewById(R.id.tvPriorityTokenInfo);
        btnTopUpPriorityQris = findViewById(R.id.btnTopUpPriorityQris);
        switchUsePriority = findViewById(R.id.switchUsePriority);
        btnSubmitRequest = findViewById(R.id.btnSubmitRequest);
    }

    private void loadSongsSpinner() {
        songsList = db.getAllSongs();
        spinnerAdapter = new ArrayAdapter<>(
                this,
                R.layout.item_spinner_dark,
                songsList
        );
        spinnerAdapter.setDropDownViewResource(R.layout.item_spinner_dropdown_dark);
        spinnerSongs.setAdapter(spinnerAdapter);

        catalogListener = firebaseRepo.listenToCatalog(new FirebaseRepository.CatalogListener() {
            @Override
            public void onCatalogUpdated(List<SongModel> songs) {
                if (songs != null && !songs.isEmpty()) {
                    songsList.clear();
                    songsList.addAll(songs);
                    runOnUiThread(() -> {
                        if (spinnerAdapter != null) spinnerAdapter.notifyDataSetChanged();
                        selectPreselectedSongIfAny();
                    });
                }
            }

            @Override
            public void onError(String message) {}
        });
    }

    private void selectPreselectedSongIfAny() {
        if (editRequestItem != null) {
            for (int i = 0; i < songsList.size(); i++) {
                if (songsList.get(i).getId() == editRequestItem.getSongId()
                        || songsList.get(i).getTitle().equalsIgnoreCase(editRequestItem.getSongTitle())) {
                    spinnerSongs.setSelection(i);
                    break;
                }
            }
        } else if (getIntent().hasExtra("selected_song")) {
            SongModel preselected = (SongModel) getIntent().getSerializableExtra("selected_song");
            if (preselected != null) {
                int matchIdx = -1;
                for (int i = 0; i < songsList.size(); i++) {
                    SongModel item = songsList.get(i);
                    boolean sameYt = preselected.isYouTubeTrack()
                            && preselected.getYoutubeVideoId().equals(item.getYoutubeVideoId());
                    boolean sameId = !preselected.isYouTubeTrack() && item.getId() == preselected.getId();
                    boolean sameTitle = item.getTitle() != null
                            && item.getTitle().equalsIgnoreCase(preselected.getTitle());
                    if (sameYt || sameId || sameTitle) {
                        matchIdx = i;
                        break;
                    }
                }
                if (matchIdx == -1) {
                    songsList.add(0, preselected);
                    if (spinnerAdapter != null) spinnerAdapter.notifyDataSetChanged();
                    spinnerSongs.setSelection(0);
                } else {
                    spinnerSongs.setSelection(matchIdx);
                }
            }
        }
    }

    private void handleIntentExtras() {
        if (getIntent().hasExtra("edit_request")) {
            editRequestItem = (QueueRequestModel) getIntent().getSerializableExtra("edit_request");
        }

        if (editRequestItem != null) {
            tvFormHeaderTitle.setText("Edit Catatan Request");
            btnSubmitRequest.setText("Simpan Perubahan");
            if (cardPriorityOption != null) cardPriorityOption.setVisibility(View.GONE);
            etFormName.setText(editRequestItem.getRequesterName());
            lockedTableNumber = editRequestItem.getTableNumber();
            etFormNotes.setText(editRequestItem.getNotes());

            for (int i = 0; i < songsList.size(); i++) {
                if (songsList.get(i).getId() == editRequestItem.getSongId()) {
                    spinnerSongs.setSelection(i);
                    break;
                }
            }
            spinnerSongs.setEnabled(false);
        } else {
            etFormName.setText(prefs.getString(PengunjungActivity.KEY_USER_NAME, "Hasbi"));
            lockedTableNumber = prefs.getString(PengunjungActivity.KEY_TABLE_NUM, "Meja 04");
            refreshPriorityCardUI();
            selectPreselectedSongIfAny();
        }
    }

    private void refreshPriorityCardUI() {
        availablePriorityTokens = prefs.getInt(PengunjungActivity.KEY_PRIORITY_TOKENS, 0);
        if (cardPriorityOption == null) return;
        cardPriorityOption.setVisibility(View.VISIBLE);
        if (availablePriorityTokens > 0) {
            if (tvPriorityCardHeader != null) tvPriorityCardHeader.setText("TOKEN PRIORITY TERSEDIA");
            tvPriorityTokenInfo.setText("Naik ke posisi #1 & lewati jeda anti-spam (Sisa " + availablePriorityTokens + " token)");
            switchUsePriority.setVisibility(View.VISIBLE);
            switchUsePriority.setChecked(true);
            if (btnTopUpPriorityQris != null) btnTopUpPriorityQris.setVisibility(View.GONE);
        } else {
            if (tvPriorityCardHeader != null) tvPriorityCardHeader.setText("PRIORITY REQUEST (LEWATI ANTREAN)");
            tvPriorityTokenInfo.setText("Top-up Rp 5.000 via QRIS (80% Kafe / 20% Platform) atau gratis dari pesan menu");
            switchUsePriority.setChecked(false);
            switchUsePriority.setVisibility(View.GONE);
            if (btnTopUpPriorityQris != null) btnTopUpPriorityQris.setVisibility(View.VISIBLE);
        }
    }

    private void setupListeners() {
        btnFormBack.setOnClickListener(v -> finish());

        if (btnTopUpPriorityQris != null) {
            btnTopUpPriorityQris.setOnClickListener(v -> {
                String txCode = CafeOrderModel.generateOrderCode(System.currentTimeMillis());
                QrisPaymentHelper.showQrisPaymentDialog(
                        this,
                        txCode,
                        "Top-Up 1x Priority Song Pass",
                        5000,
                        () -> {
                            int cur = prefs.getInt(PengunjungActivity.KEY_PRIORITY_TOKENS, 0);
                            prefs.edit().putInt(PengunjungActivity.KEY_PRIORITY_TOKENS, cur + 1).apply();
                            refreshPriorityCardUI();
                            Toast.makeText(this, "Pembayaran QRIS berhasil! +1 Token Priority aktif.", Toast.LENGTH_SHORT).show();
                        }
                );
            });
        }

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
            } else {
                SongModel selectedSong = (SongModel) spinnerSongs.getSelectedItem();
                if (selectedSong == null) {
                    Toast.makeText(this, "Pilih lagu terlebih dahulu", Toast.LENGTH_SHORT).show();
                    return;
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
                boolean usePriority = availablePriorityTokens > 0
                        && switchUsePriority != null
                        && switchUsePriority.isChecked();

                // Cooldown anti-spam untuk request reguler gratis (Priority otomatis bypass)
                long nowMs = System.currentTimeMillis();
                if (!usePriority) {
                    long lastFreeMs = prefs.getLong(PengunjungActivity.KEY_LAST_FREE_REQUEST_MS, 0L);
                    long elapsed = nowMs - lastFreeMs;
                    if (lastFreeMs > 0L && elapsed < PengunjungActivity.FREE_REQUEST_COOLDOWN_MS) {
                        long remainSec = Math.max(1L, (PengunjungActivity.FREE_REQUEST_COOLDOWN_MS - elapsed) / 1000L);
                        Toast.makeText(this,
                                "Jeda anti-spam aktif (" + remainSec + " detik lagi). Gunakan Priority Request untuk langsung masuk antrean #1!",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                }

                newReq.setPriority(usePriority);
                newReq.setSessionId(prefs.getString(PengunjungActivity.KEY_VISITOR_SESSION_ID, ""));
                newReq.setCoverUrl(selectedSong.getCoverUrl());
                newReq.setAudioUrl(selectedSong.getAudioUrl());
                newReq.setYoutubeVideoId(selectedSong.getYoutubeVideoId());
                newReq.setTimestamp(nowMs);
                firebaseRepo.submitRequest(newReq);
                if (usePriority) {
                    prefs.edit().putInt(PengunjungActivity.KEY_PRIORITY_TOKENS, Math.max(0, availablePriorityTokens - 1)).apply();
                    Toast.makeText(this, "Lagu Priority berhasil masuk antrean teratas!", Toast.LENGTH_SHORT).show();
                } else {
                    prefs.edit().putLong(PengunjungActivity.KEY_LAST_FREE_REQUEST_MS, nowMs).apply();
                    Toast.makeText(this, "Lagu berhasil dikirim ke antrean kafe!", Toast.LENGTH_SHORT).show();
                }
                finish();
            }
        });
    }
}
