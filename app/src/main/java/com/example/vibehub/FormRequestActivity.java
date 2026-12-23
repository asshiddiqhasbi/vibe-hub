package com.example.vibehub;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.vibehub.database.DatabaseHelper;
import com.example.vibehub.database.FirebaseRepository;
import com.example.vibehub.model.QueueRequestModel;
import com.example.vibehub.model.SongModel;
import com.google.android.material.button.MaterialButton;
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
    private EditText etFormName, etFormTable, etFormNotes;
    private MaterialButton btnSubmitRequest;
    private ArrayAdapter<SongModel> spinnerAdapter;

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
        etFormTable = findViewById(R.id.etFormTable);
        etFormNotes = findViewById(R.id.etFormNotes);
        btnSubmitRequest = findViewById(R.id.btnSubmitRequest);
    }

    private void loadSongsSpinner() {
        songsList = db.getAllSongs();
        spinnerAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                songsList
        );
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
            etFormName.setText(editRequestItem.getRequesterName());
            etFormTable.setText(editRequestItem.getTableNumber());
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
            etFormTable.setText(prefs.getString(PengunjungActivity.KEY_TABLE_NUM, "Meja 04"));
            selectPreselectedSongIfAny();
        }
    }

    private void setupListeners() {
        btnFormBack.setOnClickListener(v -> finish());

        btnSubmitRequest.setOnClickListener(v -> {
            String name = etFormName.getText().toString().trim();
            String table = etFormTable.getText().toString().trim();
            String notes = etFormNotes.getText().toString().trim();

            if (name.isEmpty()) {
                etFormName.setError("Nama wajib diisi");
                return;
            }
            if (table.isEmpty()) {
                etFormTable.setError("Nomor meja wajib diisi");
                return;
            }

            prefs.edit()
                    .putString(PengunjungActivity.KEY_USER_NAME, name)
                    .putString(PengunjungActivity.KEY_TABLE_NUM, table)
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
                newReq.setCoverUrl(selectedSong.getCoverUrl());
                newReq.setAudioUrl(selectedSong.getAudioUrl());
                newReq.setYoutubeVideoId(selectedSong.getYoutubeVideoId());
                newReq.setTimestamp(System.currentTimeMillis());
                firebaseRepo.submitRequest(newReq);
                Toast.makeText(this, "Lagu berhasil dikirim ke antrean kafe!", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }
}
