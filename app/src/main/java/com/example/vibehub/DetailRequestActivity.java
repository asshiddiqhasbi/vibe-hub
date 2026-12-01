package com.example.vibehub;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.vibehub.database.FirebaseRepository;
import com.example.vibehub.model.QueueRequestModel;
import com.google.android.material.button.MaterialButton;

public class DetailRequestActivity extends AppCompatActivity {

    private FirebaseRepository firebaseRepo;
    private QueueRequestModel requestItem;

    private ImageButton btnDetailBack;
    private TextView tvDetailStatus, tvDetailSongTitle, tvDetailArtist, tvDetailRequester, tvDetailTable, tvDetailVotes, tvDetailNotes, tvDetailCreatedAt;
    private MaterialButton btnShareTicket, btnDetailEdit, btnDetailCancel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail_request);

        firebaseRepo = new FirebaseRepository();
        requestItem = (QueueRequestModel) getIntent().getSerializableExtra("request_item");

        if (requestItem == null) {
            finish();
            return;
        }

        initViews();
        bindData();
        setupListeners();
    }

    private void initViews() {
        btnDetailBack = findViewById(R.id.btnDetailBack);
        tvDetailStatus = findViewById(R.id.tvDetailStatus);
        tvDetailSongTitle = findViewById(R.id.tvDetailSongTitle);
        tvDetailArtist = findViewById(R.id.tvDetailArtist);
        tvDetailRequester = findViewById(R.id.tvDetailRequester);
        tvDetailTable = findViewById(R.id.tvDetailTable);
        tvDetailVotes = findViewById(R.id.tvDetailVotes);
        tvDetailNotes = findViewById(R.id.tvDetailNotes);
        tvDetailCreatedAt = findViewById(R.id.tvDetailCreatedAt);
        btnShareTicket = findViewById(R.id.btnShareTicket);
        btnDetailEdit = findViewById(R.id.btnDetailEdit);
        btnDetailCancel = findViewById(R.id.btnDetailCancel);
    }

    private void bindData() {
        tvDetailSongTitle.setText(requestItem.getSongTitle());
        tvDetailArtist.setText(requestItem.getArtist() + " • " + requestItem.getGenre() + " • " + requestItem.getFormattedDuration());
        tvDetailRequester.setText(requestItem.getRequesterName());
        tvDetailTable.setText(requestItem.getTableNumber());
        tvDetailVotes.setText(requestItem.getVotes() + " Votes");
        tvDetailCreatedAt.setText("Waktu Request: " + requestItem.getCreatedAt());

        if (requestItem.getNotes() != null && !requestItem.getNotes().trim().isEmpty()) {
            tvDetailNotes.setText("\"" + requestItem.getNotes().trim() + "\"");
        } else {
            tvDetailNotes.setText("Tidak ada catatan khusus.");
        }

        if (requestItem.isPlaying()) {
            tvDetailStatus.setText("SEDANG DIPUTAR");
            tvDetailStatus.setBackgroundResource(R.drawable.bg_pill_cyan);
            tvDetailStatus.setTextColor(ContextCompat.getColor(this, R.color.vh_accent_cyan));
        } else if (requestItem.isFinished()) {
            tvDetailStatus.setText("SELESAI DIPUTAR");
            tvDetailStatus.setBackgroundResource(R.drawable.bg_pill_green);
            tvDetailStatus.setTextColor(ContextCompat.getColor(this, R.color.vh_accent_green));
        } else {
            tvDetailStatus.setText("DALAM ANTREAN");
            tvDetailStatus.setBackgroundResource(R.drawable.bg_pill_amber);
            tvDetailStatus.setTextColor(ContextCompat.getColor(this, R.color.vh_accent_amber));
        }

        boolean canModify = requestItem.isMyRequest() && requestItem.isQueued();
        btnDetailEdit.setVisibility(canModify ? View.VISIBLE : View.GONE);
        btnDetailCancel.setVisibility(canModify ? View.VISIBLE : View.GONE);
    }

    private void setupListeners() {
        btnDetailBack.setOnClickListener(v -> finish());

        btnShareTicket.setOnClickListener(v -> {
            String shareText = "Tiket Request Lagu VibeHub Kafe\n"
                    + "Lagu: " + requestItem.getSongTitle() + " - " + requestItem.getArtist() + "\n"
                    + "Pemesan: " + requestItem.getRequesterName() + " (" + requestItem.getTableNumber() + ")\n"
                    + "Status: " + requestItem.getStatus() + "\n"
                    + "Dukung laguku di antrean kafe!";

            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
            startActivity(Intent.createChooser(shareIntent, "Bagikan Tiket Request"));
        });

        btnDetailEdit.setOnClickListener(v -> {
            Intent intent = new Intent(DetailRequestActivity.this, FormRequestActivity.class);
            intent.putExtra("edit_request", requestItem);
            startActivity(intent);
            finish();
        });

        btnDetailCancel.setOnClickListener(v -> {
            firebaseRepo.deleteRequest(requestItem.getFirebaseKey());
            Toast.makeText(this, "Request lagu berhasil dibatalkan", Toast.LENGTH_SHORT).show();
            finish();
        });
    }
}
