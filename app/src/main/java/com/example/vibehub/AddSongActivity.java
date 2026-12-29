package com.example.vibehub;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.vibehub.database.FirebaseRepository;
import com.example.vibehub.database.YouTubeSearchHelper;
import com.example.vibehub.model.SongModel;
import com.google.android.material.button.MaterialButton;

public class AddSongActivity extends AppCompatActivity {

    private FirebaseRepository firebaseRepo;
    private ImageButton btnAddSongBack;
    private EditText etAddSongTitle, etAddSongArtist, etAddSongDuration, etAddSongCoverUrl, etAddSongAudioUrl;
    private Spinner spinnerAddSongGenre;
    private MaterialButton btnSaveNewSong;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_song);

        firebaseRepo = new FirebaseRepository();

        initViews();
        setupGenreSpinner();
        setupListeners();
    }

    private void initViews() {
        btnAddSongBack = findViewById(R.id.btnAddSongBack);
        etAddSongTitle = findViewById(R.id.etAddSongTitle);
        etAddSongArtist = findViewById(R.id.etAddSongArtist);
        spinnerAddSongGenre = findViewById(R.id.spinnerAddSongGenre);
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

    private void setupListeners() {
        btnAddSongBack.setOnClickListener(v -> finish());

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
            SongModel song = new SongModel(id, title, artist, genre, durationSec, "#8B5CF6");

            String ytId = YouTubeSearchHelper.extractVideoIdFromUrl(audioUrl);
            if (ytId != null && !ytId.isEmpty()) {
                song.setYoutubeVideoId(ytId);
                song.setAudioUrl("");
                song.setCoverUrl(coverUrl.isEmpty()
                        ? "https://i.ytimg.com/vi/" + ytId + "/hqdefault.jpg"
                        : coverUrl);
            } else {
                song.setCoverUrl(coverUrl);
                song.setAudioUrl(audioUrl);
            }

            firebaseRepo.addSongToCatalog(song);
            Toast.makeText(this, "Lagu ditambahkan ke katalog kafe!", Toast.LENGTH_SHORT).show();
            finish();
        });
    }
}
