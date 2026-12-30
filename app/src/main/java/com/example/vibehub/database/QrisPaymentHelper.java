package com.example.vibehub.database;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.CountDownTimer;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.example.vibehub.R;
import com.example.vibehub.model.CafeOrderModel;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;
import com.journeyapps.barcodescanner.BarcodeEncoder;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Helper terpusat untuk simulasi pembayaran QRIS Dinamis (Menu Kafe & Top-Up Token Priority)
 * serta tampilan Struk Digital Pesanan yang dapat dibagikan.
 */
public final class QrisPaymentHelper {

    private QrisPaymentHelper() {}

    public static void showQrisPaymentDialog(Context context,
                                             String txCode,
                                             String itemDescription,
                                             int amountIdr,
                                             Runnable onPaymentConfirmed) {
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_qris_payment, null);
        TextView tvDesc = view.findViewById(R.id.tvQrisItemDesc);
        TextView tvAmount = view.findViewById(R.id.tvQrisAmount);
        TextView tvTimer = view.findViewById(R.id.tvQrisTimer);
        ImageView ivBarcode = view.findViewById(R.id.ivQrisBarcode);

        NumberFormat nf = NumberFormat.getInstance(new Locale("id", "ID"));
        tvDesc.setText(itemDescription + " (" + txCode + ")");
        tvAmount.setText("Rp " + nf.format(amountIdr));

        // Payload QRIS simulasi standar EMVCo merchant VibeHub Roastery
        String qrisPayload = "00020101021226580014ID.VIBEHUB.WWW011893600914" + txCode
                + "52045812530336054" + amountIdr + "5802ID5916VIBEHUB ROASTERY6007BANDUNG6304A1B2";
        try {
            MultiFormatWriter writer = new MultiFormatWriter();
            BitMatrix matrix = writer.encode(qrisPayload, BarcodeFormat.QR_CODE, 520, 520);
            BarcodeEncoder encoder = new BarcodeEncoder();
            Bitmap qrBitmap = encoder.createBitmap(matrix);
            ivBarcode.setImageBitmap(qrBitmap);
        } catch (Exception ignored) {}

        CountDownTimer timer = new CountDownTimer(5 * 60 * 1000L, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                int totalSec = (int) (millisUntilFinished / 1000L);
                int mins = totalSec / 60;
                int secs = totalSec % 60;
                tvTimer.setText(String.format(Locale.getDefault(),
                        "Menunggu pembayaran • Berlaku %02d:%02d", mins, secs));
            }

            @Override
            public void onFinish() {
                tvTimer.setText("Kode QRIS kedaluwarsa, silakan ulangi");
            }
        };

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle("Pembayaran QRIS Dinamis")
                .setView(view)
                .setPositiveButton("Simulasi Bayar Lunas →", (d, which) -> {
                    timer.cancel();
                    if (onPaymentConfirmed != null) {
                        onPaymentConfirmed.run();
                    }
                })
                .setNegativeButton("Batal", (d, which) -> timer.cancel())
                .setOnCancelListener(d -> timer.cancel())
                .create();

        dialog.show();
        timer.start();
    }

    public static void showOrderReceiptDialog(Context context, CafeOrderModel order) {
        if (order == null) return;
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_order_receipt, null);

        TextView tvCode = view.findViewById(R.id.tvReceiptCode);
        TextView tvPayStatus = view.findViewById(R.id.tvReceiptPayStatus);
        TextView tvMeta = view.findViewById(R.id.tvReceiptMeta);
        TextView tvItems = view.findViewById(R.id.tvReceiptItems);
        TextView tvNotes = view.findViewById(R.id.tvReceiptNotes);
        TextView tvOrderStatus = view.findViewById(R.id.tvReceiptOrderStatus);
        TextView tvTotal = view.findViewById(R.id.tvReceiptTotal);

        tvCode.setText("STRUK #" + order.getOrderCode());
        tvPayStatus.setText(order.getPaymentBadgeLabel());
        if (order.isPaid()) {
            tvPayStatus.setBackgroundResource(R.drawable.bg_pill_green);
            tvPayStatus.setTextColor(ContextCompat.getColor(context, R.color.vh_accent_green));
        } else {
            tvPayStatus.setBackgroundResource(R.drawable.bg_pill_amber);
            tvPayStatus.setTextColor(ContextCompat.getColor(context, R.color.vh_accent_amber));
        }

        String timePart = order.getCreatedAt() != null && !order.getCreatedAt().isEmpty()
                ? " • " + order.getCreatedAt() : "";
        tvMeta.setText(order.getTableNumber() + " • " + order.getCustomerName() + timePart);
        tvItems.setText(order.getItemsSummary() != null ? order.getItemsSummary().replace(", ", "\n") : "-");

        if (order.getNotes() != null && !order.getNotes().trim().isEmpty()) {
            tvNotes.setVisibility(View.VISIBLE);
            tvNotes.setText("Catatan: “" + order.getNotes().trim() + "”");
        } else {
            tvNotes.setVisibility(View.GONE);
        }

        tvOrderStatus.setText("Status Dapur: " + order.getStatusLabel());
        tvTotal.setText(order.getFormattedTotal());

        new MaterialAlertDialogBuilder(context)
                .setTitle("Struk Digital VibeHub")
                .setView(view)
                .setNeutralButton("Bagikan Struk", (d, which) -> {
                    String shareText = "STRUK VIBEHUB ROASTERY (" + order.getOrderCode() + ")\n"
                            + "Meja: " + order.getTableNumber() + " (" + order.getCustomerName() + ")\n"
                            + "Pembayaran: " + order.getPaymentBadgeLabel() + "\n"
                            + "Status: " + order.getStatusLabel() + "\n\n"
                            + "Pesanan:\n" + (order.getItemsSummary() != null ? order.getItemsSummary().replace(", ", "\n") : "-")
                            + "\nTotal: " + order.getFormattedTotal();
                    Intent sendIntent = new Intent(Intent.ACTION_SEND);
                    sendIntent.putExtra(Intent.EXTRA_TEXT, shareText);
                    sendIntent.setType("text/plain");
                    context.startActivity(Intent.createChooser(sendIntent, "Bagikan Struk Pesanan"));
                })
                .setPositiveButton("Tutup", null)
                .show();
    }
}
