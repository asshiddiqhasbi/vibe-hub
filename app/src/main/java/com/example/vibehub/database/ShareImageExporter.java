package com.example.vibehub.database;

import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.FileProvider;

import com.example.vibehub.model.CafeOrderModel;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Generator gambar PNG bergaya kartu kafe profesional untuk Struk Pesanan Digital
 * dan Laporan Shift Operasional Barista, siap dibagikan via Share Sheet / WhatsApp.
 */
public final class ShareImageExporter {

    private static final int CANVAS_WIDTH = 1080;
    private static final int PAD_X = 64;

    private static final int COLOR_BG_CREAM = Color.parseColor("#FAF6F0");
    private static final int COLOR_HEADER_ESPRESSO = Color.parseColor("#1C1410");
    private static final int COLOR_CARD_WHITE = Color.parseColor("#FFFFFF");
    private static final int COLOR_BORDER = Color.parseColor("#E7DDD1");
    private static final int COLOR_TEXT_PRIMARY = Color.parseColor("#1C1917");
    private static final int COLOR_TEXT_SECONDARY = Color.parseColor("#57534E");
    private static final int COLOR_TEXT_MUTED = Color.parseColor("#78716C");
    private static final int COLOR_ACCENT_AMBER = Color.parseColor("#D97706");
    private static final int COLOR_ACCENT_GREEN = Color.parseColor("#15803D");
    private static final int COLOR_PILL_GREEN_BG = Color.parseColor("#DCFCE7");
    private static final int COLOR_PILL_AMBER_BG = Color.parseColor("#FEF3C7");

    private ShareImageExporter() {}

    public static class ShiftReportData {
        public final String timestamp;
        public final String totalRevenue;
        public final String qrisSummary;
        public final String ordersMetric;
        public final String ordersSub;
        public final String songsMetric;
        public final String songsSub;
        public final String topMenus;
        public final String topSongs;
        public final String activeTables;

        public ShiftReportData(String timestamp,
                               String totalRevenue,
                               String qrisSummary,
                               String ordersMetric,
                               String ordersSub,
                               String songsMetric,
                               String songsSub,
                               String topMenus,
                               String topSongs,
                               String activeTables) {
            this.timestamp = safe(timestamp, "-");
            this.totalRevenue = safe(totalRevenue, "Rp 0");
            this.qrisSummary = safe(qrisSummary, "-");
            this.ordersMetric = safe(ordersMetric, "0 Pesanan");
            this.ordersSub = safe(ordersSub, "-");
            this.songsMetric = safe(songsMetric, "0 Lagu");
            this.songsSub = safe(songsSub, "-");
            this.topMenus = safe(topMenus, "Belum ada penjualan menu");
            this.topSongs = safe(topSongs, "Belum ada data lagu");
            this.activeTables = safe(activeTables, "Belum ada aktivitas meja");
        }
    }

    public static void shareOrderReceiptPng(@NonNull Context context, @NonNull CafeOrderModel order) {
        try {
            Bitmap bitmap = renderOrderReceiptBitmap(order);
            String fileName = "struk_" + sanitizeFileName(order.getOrderCode()) + ".png";
            String caption = "Struk Digital VibeHub Roastery (" + order.getOrderCode()
                    + ") - " + order.getTableNumber() + " - Total " + order.getFormattedTotal();
            shareBitmap(context, bitmap, fileName, "Bagikan Struk Pesanan (PNG)", caption);
        } catch (Exception e) {
            Toast.makeText(context, "Gagal membuat gambar struk: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    public static void shareShiftReportPng(@NonNull Context context, @NonNull ShiftReportData data) {
        try {
            Bitmap bitmap = renderShiftReportBitmap(data);
            String stamp = new SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(new Date());
            String fileName = "laporan_shift_vibehub_" + stamp + ".png";
            String caption = "Laporan Shift Operasional VibeHub Roastery (" + data.timestamp + ") - Omzet " + data.totalRevenue;
            shareBitmap(context, bitmap, fileName, "Bagikan Laporan Shift (PNG)", caption);
        } catch (Exception e) {
            Toast.makeText(context, "Gagal membuat gambar laporan: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private static Bitmap renderOrderReceiptBitmap(@NonNull CafeOrderModel order) {
        int contentW = CANVAS_WIDTH - (PAD_X * 2) - 80;

        TextPaint itemsPaint = makeTextPaint(34, COLOR_TEXT_PRIMARY, false);
        String itemsText = safe(order.getItemsSummary(), "-").replace(", ", "\n");
        StaticLayout itemsLayout = makeLayout(itemsText, itemsPaint, contentW);

        TextPaint notesPaint = makeTextPaint(28, COLOR_TEXT_SECONDARY, false);
        String notesRaw = order.getNotes() != null ? order.getNotes().trim() : "";
        boolean hasNotes = !notesRaw.isEmpty();
        StaticLayout notesLayout = hasNotes ? makeLayout("Catatan: \"" + notesRaw + "\"", notesPaint, contentW - 40) : null;

        int headerH = 260;
        int metaH = 230;
        int itemsSectionH = 90 + itemsLayout.getHeight() + 36;
        int notesSectionH = hasNotes ? (notesLayout.getHeight() + 68) : 0;
        int totalSectionH = 175;
        int footerH = 135;
        int totalH = headerH + 40 + metaH + itemsSectionH + notesSectionH + totalSectionH + footerH;

        Bitmap bitmap = Bitmap.createBitmap(CANVAS_WIDTH, totalH, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(COLOR_BG_CREAM);

        // Header Espresso
        Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bgPaint.setColor(COLOR_HEADER_ESPRESSO);
        canvas.drawRect(0, 0, CANVAS_WIDTH, headerH, bgPaint);

        // Gold accent top bar
        bgPaint.setColor(COLOR_ACCENT_AMBER);
        canvas.drawRect(0, 0, CANVAS_WIDTH, 14, bgPaint);

        Paint titlePaint = makePaint(48, Color.WHITE, true);
        canvas.drawText("VIBEHUB ROASTERY", PAD_X, 112, titlePaint);

        Paint subHeaderPaint = makePaint(28, Color.parseColor("#D6CFC7"), false);
        canvas.drawText("Struk Digital Pesanan Kafe", PAD_X, 158, subHeaderPaint);

        // Order code pill in header
        String codeText = "ORDER #" + order.getOrderCode();
        Paint badgeTextPaint = makePaint(28, COLOR_HEADER_ESPRESSO, true);
        float badgeW = badgeTextPaint.measureText(codeText) + 52;
        RectF badgeRect = new RectF(PAD_X, 184, PAD_X + badgeW, 236);
        bgPaint.setColor(COLOR_ACCENT_AMBER);
        canvas.drawRoundRect(badgeRect, 26, 26, bgPaint);
        canvas.drawText(codeText, PAD_X + 26, 220, badgeTextPaint);

        // Main white receipt card
        int cardTop = headerH + 36;
        int cardBottom = totalH - footerH + 16;
        RectF cardRect = new RectF(PAD_X, cardTop, CANVAS_WIDTH - PAD_X, cardBottom);
        drawCard(canvas, cardRect, 32);

        int innerX = PAD_X + 40;
        int innerRight = CANVAS_WIDTH - PAD_X - 40;
        int y = cardTop + 62;

        // Payment badge & time
        String payLabel = order.getPaymentBadgeLabel();
        int pillBg = order.isPaid() ? COLOR_PILL_GREEN_BG : COLOR_PILL_AMBER_BG;
        int pillFg = order.isPaid() ? COLOR_ACCENT_GREEN : COLOR_ACCENT_AMBER;
        drawPill(canvas, innerX, y - 34, payLabel, pillBg, pillFg);

        Paint timePaint = makePaint(26, COLOR_TEXT_MUTED, false);
        timePaint.setTextAlign(Paint.Align.RIGHT);
        String timeStr = safe(order.getCreatedAt(), new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date()));
        canvas.drawText(timeStr, innerRight, y - 4, timePaint);

        y += 58;
        drawKeyValue(canvas, innerX, innerRight, y, "Meja / Pemesan",
                safe(order.getTableNumber(), "-") + " • " + safe(order.getCustomerName(), "Tamu"));
        y += 52;
        drawKeyValue(canvas, innerX, innerRight, y, "Status Dapur", order.getStatusLabel());

        y += 40;
        drawDashedDivider(canvas, innerX, innerRight, y);
        y += 48;

        // Items section
        Paint sectionLabel = makePaint(24, COLOR_TEXT_MUTED, true);
        canvas.drawText("RINCIAN PESANAN", innerX, y, sectionLabel);
        y += 28;

        canvas.save();
        canvas.translate(innerX, y);
        itemsLayout.draw(canvas);
        canvas.restore();
        y += itemsLayout.getHeight() + 34;

        // Notes box if present
        if (hasNotes && notesLayout != null) {
            RectF noteRect = new RectF(innerX, y, innerRight, y + notesLayout.getHeight() + 40);
            Paint noteBg = new Paint(Paint.ANTI_ALIAS_FLAG);
            noteBg.setColor(COLOR_BG_CREAM);
            canvas.drawRoundRect(noteRect, 18, 18, noteBg);

            canvas.save();
            canvas.translate(innerX + 20, y + 20);
            notesLayout.draw(canvas);
            canvas.restore();
            y += notesLayout.getHeight() + 66;
        }

        drawDashedDivider(canvas, innerX, innerRight, y);
        y += 66;

        // Total row
        Paint totalLabelPaint = makePaint(30, COLOR_TEXT_SECONDARY, true);
        canvas.drawText("TOTAL PEMBAYARAN", innerX, y, totalLabelPaint);

        Paint totalValPaint = makePaint(46, COLOR_TEXT_PRIMARY, true);
        totalValPaint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(order.getFormattedTotal(), innerRight, y + 4, totalValPaint);

        // Footer
        Paint footerPaint = makePaint(24, COLOR_TEXT_MUTED, false);
        footerPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("Terima kasih telah menikmati kopi & musik di VibeHub Roastery",
                CANVAS_WIDTH / 2f, totalH - 64, footerPaint);
        Paint footerSub = makePaint(22, COLOR_ACCENT_AMBER, true);
        footerSub.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("Smart Cafe Jukebox & Ordering System",
                CANVAS_WIDTH / 2f, totalH - 30, footerSub);

        return bitmap;
    }

    private static Bitmap renderShiftReportBitmap(@NonNull ShiftReportData data) {
        int cardInnerW = CANVAS_WIDTH - (PAD_X * 2) - 80;
        TextPaint bodyPaint = makeTextPaint(30, COLOR_TEXT_PRIMARY, false);
        TextPaint subPaint = makeTextPaint(26, COLOR_TEXT_SECONDARY, false);

        StaticLayout qrisLayout = makeLayout(data.qrisSummary, subPaint, cardInnerW);
        StaticLayout topMenusLayout = makeLayout(data.topMenus, bodyPaint, cardInnerW);
        StaticLayout topSongsLayout = makeLayout(data.topSongs, bodyPaint, cardInnerW);
        StaticLayout activeTableLayout = makeLayout(data.activeTables, subPaint, cardInnerW);

        int headerH = 240;
        int heroCardH = 190 + qrisLayout.getHeight();
        int kpiRowH = 210;
        int menusCardH = 110 + topMenusLayout.getHeight();
        int musicCardH = 135 + topSongsLayout.getHeight() + activeTableLayout.getHeight();
        int footerH = 110;
        int gaps = 36 * 5;

        int totalH = headerH + heroCardH + kpiRowH + menusCardH + musicCardH + footerH + gaps;

        Bitmap bitmap = Bitmap.createBitmap(CANVAS_WIDTH, totalH, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(COLOR_BG_CREAM);

        // Espresso Header
        Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bgPaint.setColor(COLOR_HEADER_ESPRESSO);
        canvas.drawRect(0, 0, CANVAS_WIDTH, headerH, bgPaint);

        bgPaint.setColor(COLOR_ACCENT_AMBER);
        canvas.drawRect(0, 0, CANVAS_WIDTH, 14, bgPaint);

        Paint titlePaint = makePaint(44, Color.WHITE, true);
        canvas.drawText("LAPORAN SHIFT OPERASIONAL", PAD_X, 106, titlePaint);

        Paint brandPaint = makePaint(28, COLOR_ACCENT_AMBER, true);
        canvas.drawText("VIBEHUB ROASTERY • BARISTA POS", PAD_X, 154, brandPaint);

        Paint stampPaint = makePaint(24, Color.parseColor("#D6CFC7"), false);
        canvas.drawText("Dicetak: " + data.timestamp, PAD_X, 198, stampPaint);

        int y = headerH + 36;
        int cardRight = CANVAS_WIDTH - PAD_X;

        // 1. Hero Revenue Card
        RectF heroRect = new RectF(PAD_X, y, cardRight, y + heroCardH);
        drawCard(canvas, heroRect, 28);

        int ix = PAD_X + 40;
        Paint labelPaint = makePaint(24, COLOR_TEXT_MUTED, true);
        canvas.drawText("TOTAL OMZET KAFE SHIFT INI", ix, y + 54, labelPaint);

        Paint heroValPaint = makePaint(56, COLOR_ACCENT_GREEN, true);
        canvas.drawText(data.totalRevenue, ix, y + 124, heroValPaint);

        canvas.save();
        canvas.translate(ix, y + 148);
        qrisLayout.draw(canvas);
        canvas.restore();

        y += heroCardH + 36;

        // 2. Two-column KPI Row
        int colGap = 28;
        int colW = (CANVAS_WIDTH - (PAD_X * 2) - colGap) / 2;

        RectF leftKpi = new RectF(PAD_X, y, PAD_X + colW, y + kpiRowH);
        drawCard(canvas, leftKpi, 28);
        canvas.drawText("VOLUME PESANAN", PAD_X + 32, y + 50, labelPaint);
        Paint kpiBig = makePaint(40, COLOR_TEXT_PRIMARY, true);
        canvas.drawText(data.ordersMetric, PAD_X + 32, y + 110, kpiBig);
        StaticLayout orderSubL = makeLayout(data.ordersSub, makeTextPaint(24, COLOR_TEXT_SECONDARY, false), colW - 64);
        canvas.save();
        canvas.translate(PAD_X + 32, y + 130);
        orderSubL.draw(canvas);
        canvas.restore();

        int rightColX = PAD_X + colW + colGap;
        RectF rightKpi = new RectF(rightColX, y, cardRight, y + kpiRowH);
        drawCard(canvas, rightKpi, 28);
        canvas.drawText("INTERAKSI JUKEBOX", rightColX + 32, y + 50, labelPaint);
        canvas.drawText(data.songsMetric, rightColX + 32, y + 110, kpiBig);
        StaticLayout songSubL = makeLayout(data.songsSub, makeTextPaint(24, COLOR_TEXT_SECONDARY, false), colW - 64);
        canvas.save();
        canvas.translate(rightColX + 32, y + 130);
        songSubL.draw(canvas);
        canvas.restore();

        y += kpiRowH + 36;

        // 3. Top Menus Card
        RectF menusRect = new RectF(PAD_X, y, cardRight, y + menusCardH);
        drawCard(canvas, menusRect, 28);
        canvas.drawText("TOP MENU TERLARIS", ix, y + 54, labelPaint);
        canvas.save();
        canvas.translate(ix, y + 76);
        topMenusLayout.draw(canvas);
        canvas.restore();

        y += menusCardH + 36;

        // 4. Top Songs & Active Tables Card
        RectF musicRect = new RectF(PAD_X, y, cardRight, y + musicCardH);
        drawCard(canvas, musicRect, 28);
        canvas.drawText("TOP LAGU & PARTISIPASI MEJA", ix, y + 54, labelPaint);
        canvas.save();
        canvas.translate(ix, y + 76);
        topSongsLayout.draw(canvas);
        canvas.restore();

        canvas.save();
        canvas.translate(ix, y + 96 + topSongsLayout.getHeight());
        activeTableLayout.draw(canvas);
        canvas.restore();

        // Footer
        Paint footerPaint = makePaint(23, COLOR_TEXT_MUTED, false);
        footerPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("VibeHub Roastery • Laporan Otomatis Shift Barista",
                CANVAS_WIDTH / 2f, totalH - 44, footerPaint);

        return bitmap;
    }

    private static void shareBitmap(@NonNull Context context,
                                    @NonNull Bitmap bitmap,
                                    @NonNull String fileName,
                                    @NonNull String chooserTitle,
                                    @NonNull String caption) throws Exception {
        File dir = new File(context.getCacheDir(), "shared_exports");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IllegalStateException("Tidak dapat membuat folder cache ekspor");
        }
        File outFile = new File(dir, fileName);
        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.flush();
        }
        bitmap.recycle();

        String authority = context.getPackageName() + ".fileprovider";
        Uri uri = FileProvider.getUriForFile(context, authority, outFile);

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("image/png");
        shareIntent.putExtra(Intent.EXTRA_STREAM, uri);
        shareIntent.putExtra(Intent.EXTRA_TEXT, caption);
        shareIntent.setClipData(ClipData.newRawUri("VibeHub Export", uri));
        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        context.startActivity(Intent.createChooser(shareIntent, chooserTitle));
    }

    private static void drawCard(Canvas canvas, RectF rect, float radius) {
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setColor(COLOR_CARD_WHITE);
        canvas.drawRoundRect(rect, radius, radius, fill);

        Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(2.5f);
        stroke.setColor(COLOR_BORDER);
        canvas.drawRoundRect(rect, radius, radius, stroke);
    }

    private static void drawPill(Canvas canvas, float x, float y, String text, int bgColor, int fgColor) {
        Paint textPaint = makePaint(24, fgColor, true);
        float w = textPaint.measureText(text) + 40;
        RectF rect = new RectF(x, y, x + w, y + 48);
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(bgColor);
        canvas.drawRoundRect(rect, 24, 24, bg);
        canvas.drawText(text, x + 20, y + 32, textPaint);
    }

    private static void drawKeyValue(Canvas canvas, int leftX, int rightX, int y, String key, String value) {
        Paint kPaint = makePaint(28, COLOR_TEXT_MUTED, false);
        canvas.drawText(key, leftX, y, kPaint);

        Paint vPaint = makePaint(28, COLOR_TEXT_PRIMARY, true);
        vPaint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(value, rightX, y, vPaint);
    }

    private static void drawDashedDivider(Canvas canvas, int leftX, int rightX, int y) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(COLOR_BORDER);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3f);
        p.setPathEffect(new DashPathEffect(new float[]{14f, 10f}, 0f));
        canvas.drawLine(leftX, y, rightX, y, p);
    }

    private static Paint makePaint(float sizePx, int color, boolean bold) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTextSize(sizePx);
        p.setColor(color);
        p.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        return p;
    }

    private static TextPaint makeTextPaint(float sizePx, int color, boolean bold) {
        TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        tp.setTextSize(sizePx);
        tp.setColor(color);
        tp.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        return tp;
    }

    private static StaticLayout makeLayout(String text, TextPaint paint, int width) {
        return StaticLayout.Builder.obtain(text, 0, text.length(), paint, Math.max(100, width))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(8f, 1.0f)
                .setIncludePad(false)
                .build();
    }

    private static String safe(String s, String fallback) {
        return (s == null || s.trim().isEmpty()) ? fallback : s.trim();
    }

    private static String sanitizeFileName(String s) {
        if (s == null || s.trim().isEmpty()) return "order";
        return s.replaceAll("[^a-zA-Z0-9_-]", "_");
    }
}
