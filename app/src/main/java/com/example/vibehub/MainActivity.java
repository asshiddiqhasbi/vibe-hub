package com.example.vibehub;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ImageButton;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

public class MainActivity extends AppCompatActivity {

    private MaterialCardView cardModePengunjung;
    private MaterialCardView cardModeBarista;
    private MaterialButton btnMasukPengunjung;
    private MaterialButton btnMasukBarista;
    private ImageButton btnAboutApp;
    private ImageButton btnToggleTheme;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        updateThemeIcon();
        setupListeners();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateSessionButtons();
        updateThemeIcon();
    }

    private void initViews() {
        cardModePengunjung = findViewById(R.id.cardModePengunjung);
        cardModeBarista = findViewById(R.id.cardModeBarista);
        btnMasukPengunjung = findViewById(R.id.btnMasukPengunjung);
        btnMasukBarista = findViewById(R.id.btnMasukBarista);
        btnAboutApp = findViewById(R.id.btnAboutApp);
        btnToggleTheme = findViewById(R.id.btnToggleTheme);
    }

    private void updateThemeIcon() {
        if (btnToggleTheme != null) {
            boolean isDark = ThemeHelper.isDarkActive(this);
            btnToggleTheme.setImageResource(isDark ? R.drawable.ic_theme_sun : R.drawable.ic_theme_moon);
        }
    }

    private void updateSessionButtons() {
        SharedPreferences prefs = getSharedPreferences(PengunjungActivity.PREFS_NAME, MODE_PRIVATE);
        boolean isBaristaLoggedIn = prefs.getBoolean(BaristaLoginActivity.KEY_BARISTA_LOGGED_IN, false);
        btnMasukBarista.setText(isBaristaLoggedIn ? "Buka Konsol Barista →" : "Login Barista →");
    }

    private void setupListeners() {
        if (btnToggleTheme != null) {
            btnToggleTheme.setOnClickListener(v -> ThemeHelper.toggleTheme(this));
        }
        btnAboutApp.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, AboutActivity.class)));

        btnMasukPengunjung.setOnClickListener(v -> masukModePengunjung());
        cardModePengunjung.setOnClickListener(v -> masukModePengunjung());

        btnMasukBarista.setOnClickListener(v -> masukModeBarista());
        cardModeBarista.setOnClickListener(v -> masukModeBarista());
    }

    private void masukModePengunjung() {
        startActivity(new Intent(MainActivity.this, VisitorCheckInActivity.class));
    }

    private void masukModeBarista() {
        SharedPreferences prefs = getSharedPreferences(PengunjungActivity.PREFS_NAME, MODE_PRIVATE);
        boolean isLoggedIn = prefs.getBoolean(BaristaLoginActivity.KEY_BARISTA_LOGGED_IN, false);
        if (isLoggedIn) {
            startActivity(new Intent(MainActivity.this, BaristaActivity.class));
        } else {
            startActivity(new Intent(MainActivity.this, BaristaLoginActivity.class));
        }
    }
}
