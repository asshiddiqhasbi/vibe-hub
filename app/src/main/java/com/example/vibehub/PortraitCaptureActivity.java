package com.example.vibehub;

import android.os.Bundle;

import com.journeyapps.barcodescanner.CaptureActivity;
import com.journeyapps.barcodescanner.DecoratedBarcodeView;
import com.journeyapps.barcodescanner.camera.CameraSettings;

/**
 * Custom CaptureActivity dengan orientasi Portrait dan Continuous AutoFocus
 * agar pemindaian QR Code meja kafe lebih cepat dan responsif.
 */
public class PortraitCaptureActivity extends CaptureActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        DecoratedBarcodeView scannerView = findViewById(com.google.zxing.client.android.R.id.zxing_barcode_scanner);
        if (scannerView != null) {
            CameraSettings settings = scannerView.getBarcodeView().getCameraSettings();
            settings.setAutoFocusEnabled(true);
            settings.setFocusMode(CameraSettings.FocusMode.CONTINUOUS);
            scannerView.getBarcodeView().setCameraSettings(settings);
        }
    }
}
