package com.example.vibehub;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.Locale;

public class VisitorCheckInActivity extends AppCompatActivity {

    public static final String KEY_VISITOR_CHECKED_IN = "is_visitor_checked_in";

    private SharedPreferences prefs;
    private ImageButton btnCheckinBack;
    private EditText etCheckinName;
    private Spinner spinnerTableNumber;
    private MaterialButton btnCheckinSubmit;

    private final ArrayList<String> tableList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_visitor_checkin);

        prefs = getSharedPreferences(PengunjungActivity.PREFS_NAME, MODE_PRIVATE);

        initViews();
        setupTableSpinner();
        prefillExistingSession();
        setupListeners();
    }

    private void initViews() {
        btnCheckinBack = findViewById(R.id.btnCheckinBack);
        etCheckinName = findViewById(R.id.etCheckinName);
        spinnerTableNumber = findViewById(R.id.spinnerTableNumber);
        btnCheckinSubmit = findViewById(R.id.btnCheckinSubmit);
    }

    private void setupTableSpinner() {
        for (int i = 1; i <= 15; i++) {
            tableList.add(String.format(Locale.getDefault(), "Meja %02d", i));
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                tableList
        );
        spinnerTableNumber.setAdapter(adapter);
    }

    private void prefillExistingSession() {
        String existingName = prefs.getString(PengunjungActivity.KEY_USER_NAME, "");
        String existingTable = prefs.getString(PengunjungActivity.KEY_TABLE_NUM, "Meja 04");
        if (!existingName.isEmpty()) {
            etCheckinName.setText(existingName);
        }
        int idx = tableList.indexOf(existingTable);
        if (idx >= 0) {
            spinnerTableNumber.setSelection(idx);
        }
    }

    private void setupListeners() {
        btnCheckinBack.setOnClickListener(v -> finish());

        btnCheckinSubmit.setOnClickListener(v -> {
            String name = etCheckinName.getText().toString().trim();
            String table = (String) spinnerTableNumber.getSelectedItem();

            if (name.isEmpty()) {
                etCheckinName.setError("Nama panggilan wajib diisi");
                return;
            }

            prefs.edit()
                    .putString(PengunjungActivity.KEY_USER_NAME, name)
                    .putString(PengunjungActivity.KEY_TABLE_NUM, table)
                    .putBoolean(KEY_VISITOR_CHECKED_IN, true)
                    .apply();

            Toast.makeText(this, "Check-In " + table + " berhasil!", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(VisitorCheckInActivity.this, PengunjungActivity.class));
            finish();
        });
    }
}
