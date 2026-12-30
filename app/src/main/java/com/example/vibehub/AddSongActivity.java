package com.example.vibehub;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.vibehub.adapter.SongCatalogAdapter;
import com.example.vibehub.database.FirebaseRepository;
import com.example.vibehub.database.YouTubeSearchHelper;
import com.example.vibehub.model.SongModel;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

/**
 * Halaman Tambah Katalog Kafe untuk Barista (YouTube-First 1-Klik Tambah,
 * plus opsi lanjutan input MP3 manual yang tersembunyi).
 */
public class AddSongActivity extends AppCompatActivity {

    private FirebaseRepository firebaseRepo;
    private ImageButton btnAddSongBack;
    private Spinner spinnerAddSongGenre;
    private EditText etAddSongYtQuery;
    private ProgressBar progressAddSongYt;
    private TextView tvAddSongYtHint, btnToggleManualSong;
    private RecyclerView rvAddSongYtResults;
    private MaterialCardView cardManualSongForm;

    private EditText etAddSongTitle, etAddSongArtist, etAddSongDuration, etAddSongCoverUrl, etAddSongAudioUrl;
    private MaterialButton btnSaveNewSong;

    private SongCatalogAdapter ytAdapter;
    private final ArrayList<SongModel> ytResults = new ArrayList<>();
    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable searchRunnable;
    private int searchGen = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_song);

        firebaseRepo = new FirebaseRepository();

        initViews();
        setupGenreSpinner();
        setupYouTubeResults();
        setupListeners();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (searchRunnable != null) searchHandler.removeCallbacks(searchRunnable);
    }

    private void initViews() {
        btnAddSongBack = findViewById(R.id.btnAddSongBack);
        spinnerAddSongGenre = findViewById(R.id.spinnerAddSongGenre);
        etAddSongYtQuery = findViewById(R.id.etAddSongYtQuery);
        progressAddSongYt = findViewById(R.id.progressAddSongYt);
        tvAddSongYtHint = findViewById(R.id.tvAddSongYtHint);
        rvAddSongYtResults = findViewById(R.id.rvAddSongYtResults);
        btnToggleManualSong = findViewById(R.id.btnToggleManualSong);
        cardManualSongForm = findViewById(R.id.cardManualSongForm);

        etAddSongTitle = findViewById(R.id.etAddSongTitle);
        etAddSongArtist = findViewById(R.id.etAddSongArtist);
        etAddSongDuration = findViewById(R.id.etAddSongDuration);
        etAddSongCoverUrl = findViewById(R.id.etAddSongCoverUrl);
        etAddSongAudioUrl = findViewById(R.id.etAddSongAudioUrl);
        btnSaveNewSong = findViewById(R.id.btnSaveNewSong);
    }

    private void setupGenreSpinner() {
        String[] genres = new String[]{"Indo Pop", "Indie", "Akustik", "Chill / R&B"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                R.layout.item_spinner_dark,
                genres
        );
        adapter.setDropDownViewResource(R.layout.item_spinner_dropdown_dark);
        spinnerAddSongGenre.setAdapter(adapter);
    }

    private void setupYouTubeResults() {
        rvAddSongYtResults.setLayoutManager(new LinearLayoutManager(this));
        ytAdapter = new SongCatalogAdapter(this, ytResults, song -> {
            String chosenGenre = (String) spinnerAddSongGenre.getSelectedItem();
            song.setGenre(chosenGenre != null ? chosenGenre : "Indie");
            song.setId((int) (System.currentTimeMillis() % 100000));
            song.setAccentColorHex("#7A4B31");
            firebaseRepo.addSongToCatalog(song);
            Toast.makeText(this, "\"" + song.getTitle() + "\" ditambahkan ke Katalog Kafe!", Toast.LENGTH_SHORT).show();
            finish();
        });
        rvAddSongYtResults.setAdapter(ytAdapter);
    }

    private void setupListeners() {
        btnAddSongBack.setOnClickListener(v -> finish());

        etAddSongYtQuery.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                triggerYouTubeSearch(s.toString().trim());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        btnToggleManualSong.setOnClickListener(v -> {
            boolean showing = cardManualSongForm.getVisibility() == View.VISIBLE;
            cardManualSongForm.setVisibility(showing ? View.GONE : View.VISIBLE);
            btnToggleManualSong.setText(showing
                    ? "Butuh input link MP3 manual? Ketuk di sini ↓"
                    : "Sembunyikan form manual ↑");
        });

        btnSaveNewSong.setOnClickListener(v -> {
            String title = etAddSongTitle.getText().toString().trim();
            String artist = etAddSongArtist.getText().toString().trim();
            String genre = (String) spinnerAddSongGenre.getSelectedItem();
            String durStr = etAddSongDuration.getText().toString().trim();
            String coverUrl = etAddSongCoverUrl.getText().toString().trim();
            String audioUrl = etAddSongAudioUrl.getText().toString().trim();

            if (title.isEmpty()) {
                etAddSongTitle.setError("Judul lagu wajib diisi");
                return;
            }
            if (artist.isEmpty()) {
                etAddSongArtist.setError("Nama artis wajib diisi");
                return;
            }

            int durationSec = 210;
            try {
                if (!durStr.isEmpty()) durationSec = Math.max(30, Integer.parseInt(durStr));
            } catch (NumberFormatException ignored) {}

            int id = (int) (System.currentTimeMillis() % 100000);
            SongModel song = new SongModel(id, title, artist, genre, durationSec, "#7A4B31");
            song.setCoverUrl(coverUrl);
            song.setAudioUrl(audioUrl);

            firebaseRepo.addSongToCatalog(song);
            Toast.makeText(this, "Lagu manual ditambahkan ke katalog kafe!", Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    private void triggerYouTubeSearch(String query) {
        if (searchRunnable != null) searchHandler.removeCallbacks(searchRunnable);
        final int gen = ++searchGen;

        if (query.length() < 2) {
            progressAddSongYt.setVisibility(View.GONE);
            ytResults.clear();
            ytAdapter.notifyDataSetChanged();
            rvAddSongYtResults.setVisibility(View.GONE);
            tvAddSongYtHint.setVisibility(View.VISIBLE);
            tvAddSongYtHint.setText("Ketik minimal 2 huruf untuk mencari lagu YouTube.\nKetuk lagu untuk langsung menambahkan ke katalog kafe.");
            return;
        }

        progressAddSongYt.setVisibility(View.VISIBLE);
        searchRunnable = () -> YouTubeSearchHelper.searchYouTubeTracks(query, new YouTubeSearchHelper.YouTubeSearchCallback() {
            @Override
            public void onSuccess(List<SongModel> songs) {
                if (gen != searchGen) return;
                progressAddSongYt.setVisibility(View.GONE);
                ytResults.clear();
                if (songs != null && !songs.isEmpty()) {
                    ytResults.addAll(songs);
                    ytAdapter.notifyDataSetChanged();
                    rvAddSongYtResults.setVisibility(View.VISIBLE);
                    tvAddSongYtHint.setVisibility(View.GONE);
                } else {
                    rvAddSongYtResults.setVisibility(View.GONE);
                    tvAddSongYtHint.setVisibility(View.VISIBLE);
                    tvAddSongYtHint.setText("Tidak ada hasil YouTube untuk \"" + query + "\".");
                }
            }

            @Override
            public void onError(String errorMessage) {
                if (gen != searchGen) return;
                progressAddSongYt.setVisibility(View.GONE);
                rvAddSongYtResults.setVisibility(View.GONE);
                tvAddSongYtHint.setVisibility(View.VISIBLE);
                tvAddSongYtHint.setText(errorMessage);
            }
        });
        searchHandler.postDelayed(searchRunnable, 400);
    }
}
