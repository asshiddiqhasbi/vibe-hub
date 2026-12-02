package com.example.vibehub;

import android.os.Bundle;
import android.widget.ImageButton;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

public class AboutActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);

        ImageButton btnAboutBack = findViewById(R.id.btnAboutBack);
        MaterialButton btnAboutClose = findViewById(R.id.btnAboutClose);

        btnAboutBack.setOnClickListener(v -> finish());
        btnAboutClose.setOnClickListener(v -> finish());
    }
}
