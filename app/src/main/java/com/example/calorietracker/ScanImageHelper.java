package com.example.calorietracker;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Environment;

import androidx.core.content.FileProvider;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;

public final class ScanImageHelper {

    private static final int PREVIEW_MAX_DIMENSION = 900;
    private static final int LABEL_MAX_DIMENSION = 1600;
    private static final int FOOD_MAX_DIMENSION = 1280;
    private static final int FOOD_MODEL_SIZE = 768;

    private ScanImageHelper() {
    }

    public static Uri createTempImageUri(Context context, String prefix) throws IOException {
        File picturesDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        if (picturesDir == null) {
            throw new IOException("Pictures directory is not available.");
        }
        if (!picturesDir.exists() && !picturesDir.mkdirs()) {
            throw new IOException("Could not create pictures directory.");
        }

        File imageFile = File.createTempFile(prefix + "_", ".jpg", picturesDir);
        return FileProvider.getUriForFile(
                context,
                BuildConfig.APPLICATION_ID + ".fileprovider",
                imageFile
        );
    }

    public static Bitmap decodeScaledBitmap(Context context, Uri uri, int maxDimension) throws IOException {
        BitmapFactory.Options boundsOptions = new BitmapFactory.Options();
        boundsOptions.inJustDecodeBounds = true;
        try (InputStream inputStream = context.getContentResolver().openInputStream(uri)) {
            if (inputStream == null) {
                throw new IOException("Could not open image.");
            }
            BitmapFactory.decodeStream(inputStream, null, boundsOptions);
        }

        BitmapFactory.Options decodeOptions = new BitmapFactory.Options();
        decodeOptions.inPreferredConfig = Bitmap.Config.ARGB_8888;
        decodeOptions.inSampleSize = calculateInSampleSize(boundsOptions, maxDimension);
        Bitmap decodedBitmap;
        try (InputStream inputStream = context.getContentResolver().openInputStream(uri)) {
            if (inputStream == null) {
                throw new IOException("Could not open image.");
            }
            decodedBitmap = BitmapFactory.decodeStream(inputStream, null, decodeOptions);
        }

        if (decodedBitmap == null) {
            throw new IOException("Could not decode image.");
        }
        return scaleDown(decodedBitmap, maxDimension);
    }

    public static Bitmap createPreviewBitmap(Bitmap source) {
        return scaleDown(source, PREVIEW_MAX_DIMENSION);
    }

    public static Bitmap prepareLabelBitmap(Bitmap source) {
        Bitmap baseBitmap = scaleDown(source, LABEL_MAX_DIMENSION);
        if (Math.min(baseBitmap.getWidth(), baseBitmap.getHeight()) < 900) {
            float scale = 900f / Math.min(baseBitmap.getWidth(), baseBitmap.getHeight());
            int width = Math.round(baseBitmap.getWidth() * scale);
            int height = Math.round(baseBitmap.getHeight() * scale);
            baseBitmap = Bitmap.createScaledBitmap(baseBitmap, width, height, true);
        }

        Bitmap enhancedBitmap = Bitmap.createBitmap(
                baseBitmap.getWidth(),
                baseBitmap.getHeight(),
                Bitmap.Config.ARGB_8888
        );

        ColorMatrix grayscaleMatrix = new ColorMatrix();
        grayscaleMatrix.setSaturation(0f);

        float contrast = 1.18f;
        float brightness = 10f;
        ColorMatrix contrastMatrix = new ColorMatrix(new float[]{
                contrast, 0, 0, 0, brightness,
                0, contrast, 0, 0, brightness,
                0, 0, contrast, 0, brightness,
                0, 0, 0, 1, 0
        });
        contrastMatrix.postConcat(grayscaleMatrix);

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        paint.setColorFilter(new ColorMatrixColorFilter(contrastMatrix));
        Canvas canvas = new Canvas(enhancedBitmap);
        canvas.drawBitmap(baseBitmap, 0, 0, paint);
        return enhancedBitmap;
    }

    public static byte[] prepareFoodInferenceBytes(Bitmap source, boolean tighterCrop) {
        Bitmap scaledBitmap = scaleDown(source, FOOD_MAX_DIMENSION);
        Bitmap croppedBitmap = centerCropSquare(scaledBitmap, tighterCrop ? 0.82f : 1f);
        Bitmap modelBitmap = Bitmap.createScaledBitmap(croppedBitmap, FOOD_MODEL_SIZE, FOOD_MODEL_SIZE, true);

        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        modelBitmap.compress(Bitmap.CompressFormat.JPEG, 90, outputStream);
        return outputStream.toByteArray();
    }

    private static int calculateInSampleSize(BitmapFactory.Options options, int maxDimension) {
        int sampleSize = 1;
        int width = options.outWidth;
        int height = options.outHeight;

        while (width / sampleSize > maxDimension || height / sampleSize > maxDimension) {
            sampleSize *= 2;
        }
        return Math.max(1, sampleSize);
    }

    private static Bitmap scaleDown(Bitmap source, int maxDimension) {
        int width = source.getWidth();
        int height = source.getHeight();
        int largestSide = Math.max(width, height);
        if (largestSide <= maxDimension) {
            return source;
        }

        float ratio = maxDimension / (float) largestSide;
        int targetWidth = Math.max(1, Math.round(width * ratio));
        int targetHeight = Math.max(1, Math.round(height * ratio));
        return Bitmap.createScaledBitmap(source, targetWidth, targetHeight, true);
    }

    private static Bitmap centerCropSquare(Bitmap source, float cropRatio) {
        int width = source.getWidth();
        int height = source.getHeight();
        int side = Math.min(width, height);
        int croppedSide = Math.max(1, Math.round(side * cropRatio));
        int left = Math.max(0, (width - croppedSide) / 2);
        int top = Math.max(0, (height - croppedSide) / 2);
        return Bitmap.createBitmap(source, left, top, croppedSide, croppedSide);
    }
}
