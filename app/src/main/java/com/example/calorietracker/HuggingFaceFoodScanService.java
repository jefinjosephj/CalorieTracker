package com.example.calorietracker;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.URLEncoder;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public final class HuggingFaceFoodScanService {

    private static final String HF_ROUTER_PREFIX = "https://router.huggingface.co/hf-inference/models/";
    private static final String HF_LEGACY_PREFIX = "https://api-inference.huggingface.co/models/";
    private static final String HF_WEB_MODEL_PREFIX = "https://huggingface.co/";

    private HuggingFaceFoodScanService() {
    }

    public static boolean isConfigured() {
        return !BuildConfig.HF_API_TOKEN.trim().isEmpty()
                && !BuildConfig.HF_MODEL_URL.trim().isEmpty();
    }

    public static PredictionResult predictFood(byte[] imageBytes) throws IOException, JSONException {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(resolveInferenceUrl(BuildConfig.HF_MODEL_URL));
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(30000);
            connection.setRequestProperty("Authorization", "Bearer " + BuildConfig.HF_API_TOKEN);
            connection.setRequestProperty("Content-Type", "application/octet-stream");
            connection.setRequestProperty("Accept", "application/json");

            try (OutputStream outputStream = connection.getOutputStream()) {
                outputStream.write(imageBytes);
                outputStream.flush();
            }

            int responseCode = connection.getResponseCode();
            InputStream responseStream = responseCode >= 200 && responseCode < 300
                    ? connection.getInputStream()
                    : connection.getErrorStream();
            String responseBody = readFully(responseStream);
            if (responseCode < 200 || responseCode >= 300) {
                throw new IOException(buildErrorMessage(responseCode, responseBody));
            }
            return parsePrediction(responseBody);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static String resolveInferenceUrl(String configuredValue) {
        String value = configuredValue == null ? "" : configuredValue.trim();
        if (value.isEmpty()) {
            return value;
        }

        if (value.startsWith(HF_ROUTER_PREFIX)) {
            return value;
        }

        if (value.startsWith(HF_LEGACY_PREFIX)) {
            String modelId = value.substring(HF_LEGACY_PREFIX.length()).trim();
            return HF_ROUTER_PREFIX + encodeModelId(modelId);
        }

        if (value.startsWith(HF_WEB_MODEL_PREFIX)) {
            String modelId = value.substring(HF_WEB_MODEL_PREFIX.length()).trim();
            if (modelId.startsWith("models/")) {
                modelId = modelId.substring("models/".length());
            }
            int queryIndex = modelId.indexOf('?');
            if (queryIndex >= 0) {
                modelId = modelId.substring(0, queryIndex);
            }
            return HF_ROUTER_PREFIX + encodeModelId(modelId);
        }

        return HF_ROUTER_PREFIX + encodeModelId(value);
    }

    private static String encodeModelId(String modelId) {
        try {
            return URLEncoder.encode(modelId.trim(), StandardCharsets.UTF_8.name())
                    .replace("%2F", "/");
        } catch (UnsupportedEncodingException exception) {
            throw new IllegalStateException("UTF-8 encoding is not supported on this device.", exception);
        }
    }

    private static String buildErrorMessage(int responseCode, String responseBody) {
        String trimmed = responseBody == null ? "" : responseBody.trim();
        String lower = trimmed.toLowerCase(Locale.US);

        if (responseCode == 401 || responseCode == 403) {
            return "authentication failed. Check that the Hugging Face token has inference access.";
        }
        if (responseCode == 404) {
            return "the configured food model endpoint was not found. Check the model id or Hugging Face URL.";
        }
        if (lower.contains("loading")) {
            return "the food model is still loading. Please try again in a few seconds.";
        }
        if (lower.contains("currently unavailable")) {
            return "the food model is currently unavailable. Please try again shortly.";
        }
        if (trimmed.startsWith("<!DOCTYPE html") || trimmed.startsWith("<html")) {
            return "the configured food model URL did not return a valid inference response.";
        }
        if (trimmed.isEmpty()) {
            return "Hugging Face request failed with code " + responseCode + ".";
        }
        return "Hugging Face request failed: " + responseCode + " " + trimmed;
    }

    private static PredictionResult parsePrediction(String responseBody) throws JSONException, IOException {
        String trimmed = responseBody == null ? "" : responseBody.trim();
        if (trimmed.isEmpty()) {
            throw new IOException("Empty response from Hugging Face");
        }

        if (trimmed.startsWith("{")) {
            JSONObject object = new JSONObject(trimmed);
            if (object.has("error")) {
                throw new IOException(object.optString("error"));
            }
            if (object.has("label")) {
                return new PredictionResult(
                        object.optString("label", ""),
                        object.optDouble("score", 0.0)
                );
            }
            throw new IOException("Unexpected response: " + trimmed);
        }

        JSONArray array = new JSONArray(trimmed);
        if (array.length() == 0) {
            throw new IOException("No prediction returned");
        }

        JSONObject bestMatch = array.getJSONObject(0);
        return new PredictionResult(
                bestMatch.optString("label", ""),
                bestMatch.optDouble("score", 0.0)
        );
    }

    private static String readFully(InputStream inputStream) throws IOException {
        if (inputStream == null) {
            return "";
        }

        try (InputStream stream = inputStream;
             ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            byte[] chunk = new byte[4096];
            int read;
            while ((read = stream.read(chunk)) != -1) {
                buffer.write(chunk, 0, read);
            }
            return buffer.toString();
        }
    }

    public static final class PredictionResult {
        private final String label;
        private final double confidence;

        public PredictionResult(String label, double confidence) {
            this.label = label;
            this.confidence = confidence;
        }

        public String getLabel() {
            return label;
        }

        public double getConfidence() {
            return confidence;
        }
    }
}
