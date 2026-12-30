package com.example.vibehub.view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Custom View crop gambar persegi (1:1) interaktif dengan dukungan geser (pan) dan zoom (pinch).
 */
public class SquareCropImageView extends View {

    private Bitmap sourceBitmap;
    private final Matrix drawMatrix = new Matrix();
    private final float[] matrixValues = new float[9];
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ScaleGestureDetector scaleDetector;

    private float minScale = 1f;
    private float maxScale = 5f;
    private float lastTouchX, lastTouchY;
    private boolean isDragging = false;

    public SquareCropImageView(Context context) {
        this(context, null);
    }

    public SquareCropImageView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public SquareCropImageView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        gridPaint.setColor(Color.parseColor("#66FFFFFF"));
        gridPaint.setStrokeWidth(2f);
        borderPaint.setColor(Color.parseColor("#DDFFFFFF"));
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(4f);

        scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(@NonNull ScaleGestureDetector detector) {
                if (sourceBitmap == null) return false;
                float curScale = getCurrentScale();
                float factor = detector.getScaleFactor();
                float targetScale = Math.max(minScale, Math.min(maxScale, curScale * factor));
                float applied = targetScale / curScale;
                drawMatrix.postScale(applied, applied, detector.getFocusX(), detector.getFocusY());
                constrainMatrix();
                invalidate();
                return true;
            }
        });
    }

    public void setImageBitmap(@Nullable Bitmap bitmap) {
        this.sourceBitmap = bitmap;
        fitBitmapToSquare();
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = MeasureSpec.getSize(widthMeasureSpec);
        int h = MeasureSpec.getSize(heightMeasureSpec);
        int hMode = MeasureSpec.getMode(heightMeasureSpec);
        int size = (h > 0 && hMode != MeasureSpec.UNSPECIFIED) ? Math.min(w, h) : w;
        setMeasuredDimension(size, size);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        fitBitmapToSquare();
    }

    private void fitBitmapToSquare() {
        if (sourceBitmap == null || getWidth() <= 0 || getHeight() <= 0) return;
        float vw = getWidth();
        float vh = getHeight();
        float bw = sourceBitmap.getWidth();
        float bh = sourceBitmap.getHeight();
        minScale = Math.max(vw / bw, vh / bh);
        maxScale = minScale * 4.5f;

        drawMatrix.reset();
        drawMatrix.postScale(minScale, minScale);
        float dx = (vw - bw * minScale) * 0.5f;
        float dy = (vh - bh * minScale) * 0.5f;
        drawMatrix.postTranslate(dx, dy);
    }

    private float getCurrentScale() {
        drawMatrix.getValues(matrixValues);
        return matrixValues[Matrix.MSCALE_X];
    }

    private void constrainMatrix() {
        if (sourceBitmap == null || getWidth() <= 0 || getHeight() <= 0) return;
        drawMatrix.getValues(matrixValues);
        float scale = matrixValues[Matrix.MSCALE_X];
        float tx = matrixValues[Matrix.MTRANS_X];
        float ty = matrixValues[Matrix.MTRANS_Y];
        float scaledW = sourceBitmap.getWidth() * scale;
        float scaledH = sourceBitmap.getHeight() * scale;
        float vw = getWidth();
        float vh = getHeight();

        float minTx = vw - scaledW;
        float minTy = vh - scaledH;
        float clampedTx = Math.min(0f, Math.max(minTx, tx));
        float clampedTy = Math.min(0f, Math.max(minTy, ty));
        drawMatrix.postTranslate(clampedTx - tx, clampedTy - ty);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (sourceBitmap == null) return false;
        if (getParent() != null) {
            getParent().requestDisallowInterceptTouchEvent(true);
        }
        scaleDetector.onTouchEvent(event);

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                lastTouchX = event.getX();
                lastTouchY = event.getY();
                isDragging = true;
                break;
            case MotionEvent.ACTION_MOVE:
                if (isDragging && !scaleDetector.isInProgress()) {
                    float dx = event.getX() - lastTouchX;
                    float dy = event.getY() - lastTouchY;
                    drawMatrix.postTranslate(dx, dy);
                    constrainMatrix();
                    invalidate();
                    lastTouchX = event.getX();
                    lastTouchY = event.getY();
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                isDragging = false;
                break;
        }
        return true;
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(Color.parseColor("#141210"));
        if (sourceBitmap != null) {
            canvas.drawBitmap(sourceBitmap, drawMatrix, null);
        }
        float w = getWidth();
        float h = getHeight();
        // Rule-of-thirds crop guide
        canvas.drawLine(w / 3f, 0, w / 3f, h, gridPaint);
        canvas.drawLine(2f * w / 3f, 0, 2f * w / 3f, h, gridPaint);
        canvas.drawLine(0, h / 3f, w, h / 3f, gridPaint);
        canvas.drawLine(0, 2f * h / 3f, w, 2f * h / 3f, gridPaint);
        canvas.drawRect(2f, 2f, w - 2f, h - 2f, borderPaint);
    }

    @Nullable
    public Bitmap getCroppedBitmap(int outputSizePx) {
        if (sourceBitmap == null || getWidth() <= 0 || getHeight() <= 0) return null;
        Bitmap result = Bitmap.createBitmap(outputSizePx, outputSizePx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(result);
        float factor = (float) outputSizePx / (float) getWidth();
        Matrix outMatrix = new Matrix(drawMatrix);
        outMatrix.postScale(factor, factor);
        canvas.drawColor(Color.BLACK);
        canvas.drawBitmap(sourceBitmap, outMatrix, new Paint(Paint.FILTER_BITMAP_FLAG));
        return result;
    }
}
