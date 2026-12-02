package com.example.vibehub;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.vibehub.database.FirebaseRepository;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class BaristaLoginActivity extends AppCompatActivity {

    public static final String KEY_BARISTA_LOGGED_IN = "is_barista_logged_in";
    public static final String KEY_BARISTA_USER = "barista_username";
    private static final String DEFAULT_PIN = "123456";

    private SharedPreferences prefs;
    private ImageButton btnLoginBack;
    private EditText etBaristaUsername, etBaristaPin;
    private MaterialButton btnBaristaSubmitLogin;
    private TextView btnFillDemoBarista;

    private String cloudPin = DEFAULT_PIN;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_barista_login);

        prefs = getSharedPreferences(PengunjungActivity.PREFS_NAME, MODE_PRIVATE);

        initViews();
        fetchCloudPin();
        setupListeners();
    }

    private void initViews() {
        btnLoginBack = findViewById(R.id.btnLoginBack);
        etBaristaUsername = findViewById(R.id.etBaristaUsername);
        etBaristaPin = findViewById(R.id.etBaristaPin);
        btnBaristaSubmitLogin = findViewById(R.id.btnBaristaSubmitLogin);
        btnFillDemoBarista = findViewById(R.id.btnFillDemoBarista);
    }

    private void fetchCloudPin() {
        DatabaseReference pinRef = FirebaseDatabase.getInstance(FirebaseRepository.DB_URL)
                .getReference("config_kafe")
                .child("barista_pin");
        pinRef.get().addOnSuccessListener(snapshot -> {
            if (snapshot.exists()) {
                String val = String.valueOf(snapshot.getValue());
                if (!val.trim().isEmpty()) {
                    cloudPin = val.trim();
                }
            } else {
                pinRef.setValue(DEFAULT_PIN);
            }
        });
    }

    private void setupListeners() {
        btnLoginBack.setOnClickListener(v -> finish());

        btnFillDemoBarista.setOnClickListener(v -> {
            etBaristaUsername.setText("barista");
            etBaristaPin.setText(cloudPin);
        });

        btnBaristaSubmitLogin.setOnClickListener(v -> {
            String username = etBaristaUsername.getText().toString().trim();
            String pin = etBaristaPin.getText().toString().trim();

            if (username.isEmpty()) {
                etBaristaUsername.setError("Username barista wajib diisi");
                return;
            }
            if (pin.isEmpty()) {
                etBaristaPin.setError("PIN wajib diisi");
                return;
            }

            boolean validUser = username.equalsIgnoreCase("barista") || username.equalsIgnoreCase("admin");
            boolean validPin = pin.equals(cloudPin) || pin.equals(DEFAULT_PIN);

            if (validUser && validPin) {
                prefs.edit()
                        .putBoolean(KEY_BARISTA_LOGGED_IN, true)
                        .putString(KEY_BARISTA_USER, username)
                        .apply();
                Toast.makeText(this, "Login Barista berhasil!", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(BaristaLoginActivity.this, BaristaActivity.class));
                finish();
            } else {
                Toast.makeText(this, "Username atau PIN salah! (Demo: barista / 123456)", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
