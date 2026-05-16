package com.example.calorietracker;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.core.content.ContextCompat;

public class NutritionRingView extends View {

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect valueBounds = new Rect();
    private final Rect labelBounds = new Rect();
    private final RectF ringBounds = new RectF();

    private float progressValue = 0.7f;
    private int ringColor;
    private String valueText = "0";
    private String labelText = "kcal";

    public NutritionRingView(Context context) {
        super(context);
        init();
    }

    public NutritionRingView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public NutritionRingView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        ringColor = ContextCompat.getColor(getContext(), R.color.app_primary);

        trackPaint.setColor(ContextCompat.getColor(getContext(), R.color.app_border));
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);

        progressPaint.setColor(ringColor);
        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);

        valuePaint.setColor(ContextCompat.getColor(getContext(), R.color.app_text));
        valuePaint.setTextAlign(Paint.Align.CENTER);
        valuePaint.setFakeBoldText(true);

        labelPaint.setColor(ContextCompat.getColor(getContext(), R.color.app_text_muted));
        labelPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setRingData(String valueText, String labelText, float progressValue, int ringColor) {
        this.valueText = valueText;
        this.labelText = labelText;
        this.progressValue = progressValue;
        this.ringColor = ringColor;
        progressPaint.setColor(ringColor);
        invalidate();
    }

    public void setProgressValue(float progressValue) {
        this.progressValue = progressValue;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int width = getWidth();
        int height = getHeight();
        int size = Math.min(width, height);
        boolean large = size >= dp(180);
        float stroke = large ? dp(12) : dp(7);
        float padding = stroke + dp(8);
        float centerX = width / 2f;
        float centerY = height / 2f;

        trackPaint.setStrokeWidth(stroke);
        progressPaint.setStrokeWidth(stroke);

        ringBounds.set(
                centerX - size / 2f + padding,
                centerY - size / 2f + padding,
                centerX + size / 2f - padding,
                centerY + size / 2f - padding
        );

        canvas.drawArc(ringBounds, -220f, 300f, false, trackPaint);
        canvas.drawArc(ringBounds, -220f, 300f * progressValue, false, progressPaint);

        valuePaint.setTextSize(large ? dp(34) : dp(18));
        labelPaint.setTextSize(large ? dp(14) : dp(11));

        valuePaint.getTextBounds(valueText, 0, valueText.length(), valueBounds);
        labelPaint.getTextBounds(labelText, 0, labelText.length(), labelBounds);

        float valueY = centerY + (large ? dp(6) : dp(2));
        float labelY = valueY + labelBounds.height() + dp(12);

        canvas.drawText(valueText, centerX, valueY, valuePaint);
        canvas.drawText(labelText, centerX, labelY, labelPaint);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
