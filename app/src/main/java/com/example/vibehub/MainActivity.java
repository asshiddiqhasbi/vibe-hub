package com.example.vibehub;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

public class MainActivity extends AppCompatActivity {

    private MaterialCardView cardModePengunjung;
    private MaterialCardView cardModeBarista;
    private MaterialButton btnMasukPengunjung;
    private MaterialButton btnMasukBarista;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        setupListeners();
    }

    private void initViews() {
        cardModePengunjung = findViewById(R.id.cardModePengunjung);
        cardModeBarista = findViewById(R.id.cardModeBarista);
        btnMasukPengunjung = findViewById(R.id.btnMasukPengunjung);
        btnMasukBarista = findViewById(R.id.btnMasukBarista);
    }

    private void setupListeners() {
        // Mode Pengunjung Action
        btnMasukPengunjung.setOnClickListener(v -> masukModePengunjung());
        cardModePengunjung.setOnClickListener(v -> masukModePengunjung());

        // Mode Barista Action
        btnMasukBarista.setOnClickListener(v -> masukModeBarista());
        cardModeBarista.setOnClickListener(v -> masukModeBarista());
    }

    private void masukModePengunjung() {
        Toast.makeText(this, "Memasuki Mode Pengunjung: Digital Jukebox Kafe", Toast.LENGTH_SHORT).show();
        // TODO: Navigasi ke PengunjungActivity / VibeQueue Dashboard
    }

    private void masukModeBarista() {
        Toast.makeText(this, "Memasuki Mode Barista: Host Music Player & Sound System", Toast.LENGTH_SHORT).show();
        // TODO: Navigasi ke BaristaActivity / MusicHub Host Dashboard
    }
}
