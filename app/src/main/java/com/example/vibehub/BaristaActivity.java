package com.example.vibehub;

import android.animation.ObjectAnimator;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.IBinder;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.ImageButton;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.vibehub.adapter.BaristaQueueAdapter;
import com.example.vibehub.database.FirebaseRepository;
import com.example.vibehub.model.QueueRequestModel;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BaristaActivity extends AppCompatActivity implements BaristaAudioService.ServiceListener {

    private FirebaseRepository firebaseRepo;
    private ValueEventListener queueListener;
    private BaristaAudioService audioService;
    private boolean isBound = false;

    private ImageButton btnBaristaBack, btnHostRestart, btnHostPlayPause, btnHostNext;
    private MaterialCardView cardBaristaVinyl;
    private TextView tvVinylInitial, tvHostTitle, tvHostArtist, tvHostRequester, tvHostElapsed, tvHostDuration;
    private TextView tvHostQueueCount, tvHostEmptyQueue;
    private SeekBar seekBarHost;
    private RecyclerView rvBaristaQueue;

    private BaristaQueueAdapter adapter;
    private final ArrayList<QueueRequestModel> queueList = new ArrayList<>();
    private QueueRequestModel currentPlaying;
    private String lastStartedKey = "";

    private ObjectAnimator vinylAnimator;

    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            BaristaAudioService.LocalBinder binder = (BaristaAudioService.LocalBinder) service;
            audioService = binder.getService();
            audioService.addListener(BaristaActivity.this);
            isBound = true;

            if (currentPlaying != null && !audioService.isPlaying() && audioService.getElapsedSeconds() == 0) {
                lastStartedKey = currentPlaying.getFirebaseKey() != null ? currentPlaying.getFirebaseKey() : "";
                startTrackInService(currentPlaying);
            } else {
                updatePlaybackUI(audioService.isPlaying(), audioService.getElapsedSeconds(), audioService.getDurationSeconds());
            }
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            isBound = false;
            audioService = null;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_barista);

        firebaseRepo = new FirebaseRepository();

        initViews();
        setupVinylAnimation();
        setupRecyclerView();
        setupListeners();

        Intent serviceIntent = new Intent(this, BaristaAudioService.class);
        bindService(serviceIntent, serviceConnection, Context.BIND_AUTO_CREATE);
    }

    @Override
    protected void onStart() {
        super.onStart();
        attachFirebaseListener();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (queueListener != null) {
            firebaseRepo.removeListener(queueListener);
            queueListener = null;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (vinylAnimator != null) vinylAnimator.cancel();
        if (isBound && audioService != null) {
            audioService.removeListener(this);
            unbindService(serviceConnection);
            isBound = false;
        }
    }

    private void attachFirebaseListener() {
        if (queueListener != null) return;
        queueListener = firebaseRepo.listenToQueue(new FirebaseRepository.QueueListener() {
            @Override
            public void onQueueUpdated(QueueRequestModel nowPlaying,
                                       List<QueueRequestModel> queuedList,
                                       List<QueueRequestModel> allItems) {
                currentPlaying = nowPlaying;

                queueList.clear();
                queueList.addAll(queuedList);

                runOnUiThread(() -> {
                    updateHostUI();
                    if (currentPlaying != null && currentPlaying.getFirebaseKey() != null
                            && !currentPlaying.getFirebaseKey().equals(lastStartedKey)
                            && isBound) {
                        lastStartedKey = currentPlaying.getFirebaseKey();
                        startTrackInService(currentPlaying);
                    }
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> Toast.makeText(BaristaActivity.this,
                        "Koneksi Firebase: " + message, Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void initViews() {
        btnBaristaBack = findViewById(R.id.btnBaristaBack);
        cardBaristaVinyl = findViewById(R.id.cardBaristaVinyl);
        tvVinylInitial = findViewById(R.id.tvVinylInitial);
        tvHostTitle = findViewById(R.id.tvHostTitle);
        tvHostArtist = findViewById(R.id.tvHostArtist);
        tvHostRequester = findViewById(R.id.tvHostRequester);
        seekBarHost = findViewById(R.id.seekBarHost);
        tvHostElapsed = findViewById(R.id.tvHostElapsed);
        tvHostDuration = findViewById(R.id.tvHostDuration);
        btnHostRestart = findViewById(R.id.btnHostRestart);
        btnHostPlayPause = findViewById(R.id.btnHostPlayPause);
        btnHostNext = findViewById(R.id.btnHostNext);
        tvHostQueueCount = findViewById(R.id.tvHostQueueCount);
        rvBaristaQueue = findViewById(R.id.rvBaristaQueue);
        tvHostEmptyQueue = findViewById(R.id.tvHostEmptyQueue);
    }

    private void setupVinylAnimation() {
        vinylAnimator = ObjectAnimator.ofFloat(cardBaristaVinyl, "rotation", 0f, 360f);
        vinylAnimator.setDuration(8000);
        vinylAnimator.setRepeatCount(ObjectAnimator.INFINITE);
        vinylAnimator.setInterpolator(new LinearInterpolator());
    }

    private void setupRecyclerView() {
        rvBaristaQueue.setLayoutManager(new LinearLayoutManager(this));
        adapter = new BaristaQueueAdapter(this, queueList, new BaristaQueueAdapter.OnBaristaActionListener() {
            @Override
            public void onPlayNowClick(QueueRequestModel item) {
                String currentKey = currentPlaying != null ? currentPlaying.getFirebaseKey() : null;
                firebaseRepo.playSpecificRequestNow(item.getFirebaseKey(), currentKey);
                Toast.makeText(BaristaActivity.this, "Memutar sekarang: " + item.getSongTitle(), Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onSkipClick(QueueRequestModel item) {
                firebaseRepo.deleteRequest(item.getFirebaseKey());
                Toast.makeText(BaristaActivity.this, "Lagu dilewati dari antrean", Toast.LENGTH_SHORT).show();
            }
        });
        rvBaristaQueue.setAdapter(adapter);
    }

    private void setupListeners() {
        btnBaristaBack.setOnClickListener(v -> finish());

        btnHostPlayPause.setOnClickListener(v -> {
            if (currentPlaying == null) {
                Toast.makeText(this, "Tidak ada lagu yang diputar", Toast.LENGTH_SHORT).show();
                return;
            }
            if (isBound && audioService != null) {
                audioService.togglePlayPause();
            }
        });

        btnHostRestart.setOnClickListener(v -> {
            if (isBound && audioService != null) {
                audioService.seekToSeconds(0);
            }
        });

        btnHostNext.setOnClickListener(v -> advanceAndPlayNext());

        seekBarHost.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && isBound && audioService != null) {
                    tvHostElapsed.setText(formatTime(progress));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                if (isBound && audioService != null) {
                    audioService.seekToSeconds(seekBar.getProgress());
                }
            }
        });
    }

    private void updateHostUI() {
        if (currentPlaying != null) {
            tvHostTitle.setText(currentPlaying.getSongTitle());
            tvHostArtist.setText(currentPlaying.getArtist() + " • " + currentPlaying.getGenre());
            tvHostRequester.setText("Request " + currentPlaying.getTableNumber() + " • " + currentPlaying.getRequesterName());
            tvHostDuration.setText(currentPlaying.getFormattedDuration());
            String initial = (currentPlaying.getSongTitle() != null && !currentPlaying.getSongTitle().isEmpty())
                    ? currentPlaying.getSongTitle().substring(0, 1).toUpperCase()
                    : "♪";
            tvVinylInitial.setText(initial);
            seekBarHost.setMax(currentPlaying.getDurationSeconds());
        } else {
            tvHostTitle.setText("Belum Ada Lagu Aktif");
            tvHostArtist.setText("Menunggu request dari pengunjung");
            tvHostRequester.setText("Sound System Idle");
            tvVinylInitial.setText("♪");
            tvHostElapsed.setText("00:00");
            tvHostDuration.setText("00:00");
        }

        adapter.notifyDataSetChanged();
        tvHostQueueCount.setText(queueList.size() + " Lagu Antre");
        tvHostEmptyQueue.setVisibility(queueList.isEmpty() ? View.VISIBLE : View.GONE);
        rvBaristaQueue.setVisibility(queueList.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void startTrackInService(QueueRequestModel track) {
        Intent intent = new Intent(this, BaristaAudioService.class);
        intent.setAction(BaristaAudioService.ACTION_PLAY);
        intent.putExtra(BaristaAudioService.EXTRA_TITLE, track.getSongTitle());
        intent.putExtra(BaristaAudioService.EXTRA_ARTIST, track.getArtist());
        intent.putExtra(BaristaAudioService.EXTRA_DURATION, track.getDurationSeconds());
        if (track.getAudioUrl() != null) {
            intent.putExtra(BaristaAudioService.EXTRA_AUDIO_URL, track.getAudioUrl());
        }
        ContextCompat.startForegroundService(this, intent);
    }

    private void advanceAndPlayNext() {
        QueueRequestModel next = firebaseRepo.advanceNextTrack(currentPlaying, queueList);
        if (next != null) {
            Toast.makeText(this, "Auto-Play: " + next.getSongTitle(), Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Semua antrean sudah selesai diputar", Toast.LENGTH_SHORT).show();
        }
    }

    private void updatePlaybackUI(boolean isPlaying, int elapsedSec, int durationSec) {
        btnHostPlayPause.setImageResource(isPlaying ? R.drawable.ic_pause : R.drawable.ic_play);
        seekBarHost.setMax(durationSec > 0 ? durationSec : 240);
        seekBarHost.setProgress(elapsedSec);
        tvHostElapsed.setText(formatTime(elapsedSec));

        if (isPlaying) {
            if (!vinylAnimator.isStarted()) vinylAnimator.start();
            else if (vinylAnimator.isPaused()) vinylAnimator.resume();
        } else {
            if (vinylAnimator.isRunning()) vinylAnimator.pause();
        }
    }

    private String formatTime(int totalSeconds) {
        int mins = totalSeconds / 60;
        int secs = totalSeconds % 60;
        return String.format(Locale.getDefault(), "%02d:%02d", mins, secs);
    }

    @Override
    public void onStateChanged(boolean isPlaying, int elapsedSeconds, int durationSeconds) {
        runOnUiThread(() -> updatePlaybackUI(isPlaying, elapsedSeconds, durationSeconds));
    }

    @Override
    public void onTrackCompleted() {
        runOnUiThread(this::advanceAndPlayNext);
    }
}
