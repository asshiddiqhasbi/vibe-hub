package com.example.vibehub;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.GlobalHistogramBinarizer;
import com.google.zxing.common.HybridBinarizer;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;

import java.io.InputStream;
import java.util.Locale;
import java.util.UUID;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

public class VisitorCheckInActivity extends AppCompatActivity {

    public static final String KEY_VISITOR_CHECKED_IN = "is_visitor_checked_in";

    private SharedPreferences prefs;
    private ImageButton btnCheckinBack;
    private EditText etTableCode;
    private MaterialButton btnSimScanQr, btnUploadQr, btnCheckinSubmit;
    private ChipGroup chipGroupTables;

    private String selectedTable = "Meja 04";
    private boolean isUpdatingFromChip = false;

    private final ActivityResultLauncher<ScanOptions> qrLauncher = registerForActivityResult(
            new ScanContract(),
            result -> {
                if (result.getContents() != null) {
                    applyScannedTableCode(result.getContents());
                } else {
                    Toast.makeText(this, "Scan QR dibatalkan", Toast.LENGTH_SHORT).show();
                }
            }
    );

    private final ActivityResultLauncher<String> galleryQrLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    String decoded = decodeQrFromUri(uri);
                    if (decoded != null && !decoded.trim().isEmpty()) {
                        applyScannedTableCode(decoded);
                    } else {
                        Toast.makeText(this, "QR Code tidak ditemukan pada gambar ini", Toast.LENGTH_LONG).show();
                    }
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_visitor_checkin);

        prefs = getSharedPreferences(PengunjungActivity.PREFS_NAME, MODE_PRIVATE);

        initViews();
        setupTableChips();
        prefillExistingSession();
        setupListeners();
    }

    private void initViews() {
        btnCheckinBack = findViewById(R.id.btnCheckinBack);
        etTableCode = findViewById(R.id.etTableCode);
        btnSimScanQr = findViewById(R.id.btnSimScanQr);
        btnUploadQr = findViewById(R.id.btnUploadQr);
        chipGroupTables = findViewById(R.id.chipGroupTables);
        btnCheckinSubmit = findViewById(R.id.btnCheckinSubmit);
    }

    private void applyScannedTableCode(String rawContents) {
        String qrCodeResult = normalizeTableInput(rawContents);
        isUpdatingFromChip = true;
        selectedTable = qrCodeResult;
        etTableCode.setText(qrCodeResult);
        etTableCode.setSelection(qrCodeResult.length());
        highlightMatchingChip(qrCodeResult);
        isUpdatingFromChip = false;
        completeCheckIn(qrCodeResult);
    }

    private void setupTableChips() {
        int bgDefault = ContextCompat.getColor(this, R.color.vh_surface);
        int bgChecked = ContextCompat.getColor(this, R.color.vh_accent_green_soft);
        int strokeDefault = ContextCompat.getColor(this, R.color.vh_stroke);
        int strokeChecked = ContextCompat.getColor(this, R.color.vh_accent_green);
        int textPrimary = ContextCompat.getColor(this, R.color.vh_text_primary);

        int[][] states = new int[][]{
                new int[]{android.R.attr.state_checked},
                new int[]{}
        };

        ColorStateList bgColors = new ColorStateList(states, new int[]{bgChecked, bgDefault});
        ColorStateList strokeColors = new ColorStateList(states, new int[]{strokeChecked, strokeDefault});

        for (int i = 1; i <= 12; i++) {
            String label = String.format(Locale.getDefault(), "Meja %02d", i);
            Chip chip = new Chip(this);
            chip.setText(label);
            chip.setCheckable(true);
            chip.setCheckedIconVisible(false);
            chip.setTextColor(textPrimary);
            chip.setTextSize(12f);
            chip.setChipBackgroundColor(bgColors);
            chip.setChipStrokeColor(strokeColors);
            chip.setChipStrokeWidth(2f);
            chip.setTag(label);

            chip.setOnClickListener(v -> {
                isUpdatingFromChip = true;
                selectedTable = label;
                etTableCode.setText(label);
                etTableCode.setSelection(label.length());
                isUpdatingFromChip = false;
            });

            chipGroupTables.addView(chip);
        }
    }

    private void prefillExistingSession() {
        String existingTable = prefs.getString(PengunjungActivity.KEY_TABLE_NUM, "Meja 04");
        selectedTable = existingTable;
        etTableCode.setText(existingTable);
        highlightMatchingChip(existingTable);
    }

    private void highlightMatchingChip(String tableLabel) {
        for (int i = 0; i < chipGroupTables.getChildCount(); i++) {
            Chip c = (Chip) chipGroupTables.getChildAt(i);
            if (tableLabel.equalsIgnoreCase((String) c.getTag())) {
                c.setChecked(true);
                break;
            }
        }
    }

    private void setupListeners() {
        btnCheckinBack.setOnClickListener(v -> finish());

        etTableCode.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (isUpdatingFromChip) return;
                String normalized = normalizeTableInput(s.toString());
                selectedTable = normalized;
                highlightMatchingChip(normalized);
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        btnSimScanQr.setOnClickListener(v -> {
            ScanOptions options = new ScanOptions();
            options.setCaptureActivity(PortraitCaptureActivity.class);
            options.setDesiredBarcodeFormats(ScanOptions.QR_CODE);
            options.setPrompt("Arahkan kamera ke QR Meja (Vol+ untuk Lampu Flash)");
            options.setCameraId(0);
            options.setBeepEnabled(true);
            options.setOrientationLocked(true);
            qrLauncher.launch(options);
        });

        btnUploadQr.setOnClickListener(v -> galleryQrLauncher.launch("image/*"));

        btnCheckinSubmit.setOnClickListener(v -> {
            String raw = etTableCode.getText().toString().trim();
            if (raw.isEmpty()) {
                etTableCode.setError("Masukkan kode atau pilih nomor meja");
                return;
            }
            completeCheckIn(normalizeTableInput(raw));
        });
    }

    private void completeCheckIn(String finalTable) {
        String autoName = "Tamu " + finalTable;
        String prevTable = prefs.getString(PengunjungActivity.KEY_TABLE_NUM, "");
        String existingSessionId = prefs.getString(PengunjungActivity.KEY_VISITOR_SESSION_ID, "");

        // Buat sessionId baru jika belum punya sesi atau pindah ke meja berbeda.
        // Jika HP yang sama scan ulang meja yang sama (misal setelah timeout 10 menit), pertahankan sessionId-nya.
        String sessionId;
        if (existingSessionId == null || existingSessionId.trim().isEmpty()
                || !finalTable.equalsIgnoreCase(prevTable)) {
            sessionId = "SESS-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        } else {
            sessionId = existingSessionId;
        }

        prefs.edit()
                .putString(PengunjungActivity.KEY_USER_NAME, autoName)
                .putString(PengunjungActivity.KEY_TABLE_NUM, finalTable)
                .putString(PengunjungActivity.KEY_VISITOR_SESSION_ID, sessionId)
                .putBoolean(KEY_VISITOR_CHECKED_IN, true)
                .putLong(PengunjungActivity.KEY_SESSION_START_TIME, System.currentTimeMillis())
                .apply();

        Toast.makeText(this, "Check-In " + finalTable + " berhasil!", Toast.LENGTH_SHORT).show();
        startActivity(new Intent(VisitorCheckInActivity.this, PengunjungActivity.class));
        finish();
    }

    private String decodeQrFromUri(Uri uri) {
        try (InputStream is = getContentResolver().openInputStream(uri)) {
            if (is == null) return null;
            Bitmap bitmap = BitmapFactory.decodeStream(is);
            if (bitmap == null) return null;

            // Skala ulang bila terlalu besar agar cepat dan hemat memori
            int maxDim = 600;
            if (bitmap.getWidth() > maxDim || bitmap.getHeight() > maxDim) {
                float scale = Math.min((float) maxDim / bitmap.getWidth(), (float) maxDim / bitmap.getHeight());
                bitmap = Bitmap.createScaledBitmap(bitmap,
                        Math.round(bitmap.getWidth() * scale),
                        Math.round(bitmap.getHeight() * scale),
                        true);
            }

            int width = bitmap.getWidth();
            int height = bitmap.getHeight();
            int[] pixels = new int[width * height];
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height);

            RGBLuminanceSource source = new RGBLuminanceSource(width, height, pixels);
            Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
            hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);

            MultiFormatReader reader = new MultiFormatReader();
            try {
                Result res = reader.decode(new BinaryBitmap(new HybridBinarizer(source)), hints);
                return res.getText();
            } catch (Exception e) {
                // Fallback untuk gambar kontras rendah / foto layar
                Result res = reader.decode(new BinaryBitmap(new GlobalHistogramBinarizer(source)), hints);
                return res.getText();
            }
        } catch (Exception e) {
            return null;
        }
    }

    private String normalizeTableInput(String input) {
        String clean = input.trim();
        if (clean.isEmpty()) return "Meja 01";
        if (clean.matches("\\d{1,2}")) {
            int num = Integer.parseInt(clean);
            return String.format(Locale.getDefault(), "Meja %02d", num);
        }
        if (clean.toUpperCase(Locale.getDefault()).startsWith("MEJA-")) {
            String numPart = clean.substring(5).trim();
            if (numPart.matches("\\d{1,2}")) {
                return String.format(Locale.getDefault(), "Meja %02d", Integer.parseInt(numPart));
            }
        }
        return clean;
    }
}
