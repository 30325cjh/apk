package com.example.ggcompanion;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Direct Gemini Developer API client with model fallback and bounded retries. */
public final class GeminiClient {
    private static final String[] MODELS = {
            "gemini-3.5-flash-lite",
            "gemini-3.8-flash"
    };

    private GeminiClient() { }

    public static String generate(String apiKey, String prompt) throws Exception {
        JSONArray contents = new JSONArray();
        contents.put(new JSONObject()
                .put("role", "user")
                .put("parts", new JSONArray()
                        .put(new JSONObject().put("text", prompt))));
        return generate(apiKey, contents);
    }

    public static String generate(String apiKey, JSONArray contents) throws Exception {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            throw new Exception("Gemini API 키가 비어 있어. 앱에서 키를 저장해 줘.");
        }
        if (contents == null || contents.length() == 0) {
            throw new Exception("보낼 메시지가 없어.");
        }

        JSONObject body = new JSONObject();
        body.put("contents", new JSONArray(contents.toString()));
        body.put("generationConfig", new JSONObject().put("maxOutputTokens", 700));

        String lastFailure = "알 수 없는 오류";
        int lastStatus = 0;

        for (String model : MODELS) {
            for (int attempt = 0; attempt < 2; attempt++) {
                HttpURLConnection connection = null;
                try {
                    URL url = new URL("https://generativelanguage.googleapis.com/v1beta/models/"
                            + model + ":generateContent");
                    connection = (HttpURLConnection) url.openConnection();
                    connection.setRequestMethod("POST");
                    connection.setConnectTimeout(15000);
                    connection.setReadTimeout(60000);
                    connection.setUseCaches(false);
                    connection.setDoOutput(true);
                    connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                    connection.setRequestProperty("x-goog-api-key", apiKey.trim());

                    byte[] payload = body.toString().getBytes(StandardCharsets.UTF_8);
                    connection.setFixedLengthStreamingMode(payload.length);
                    try (OutputStream output = connection.getOutputStream()) {
                        output.write(payload);
                    }

                    lastStatus = connection.getResponseCode();
                    InputStream stream = lastStatus >= 200 && lastStatus < 300
                            ? connection.getInputStream() : connection.getErrorStream();
                    String response = readAll(stream);

                    if (lastStatus >= 200 && lastStatus < 300) {
                        return extractText(response);
                    }

                    lastFailure = errorMessage(response);
                    if (lastStatus == 401 || lastStatus == 403 || lastStatus == 400) {
                        throw new Exception(friendlyError(lastStatus, lastFailure));
                    }

                    if (lastStatus == 404) {
                        // This key may not have access to this model; try the alternate model.
                        break;
                    }

                    if (!isTemporary(lastStatus)) {
                        throw new Exception(friendlyError(lastStatus, lastFailure));
                    }

                    if (attempt == 0) {
                        sleepBeforeRetry(connection, 1200L);
                    }
                } catch (java.net.SocketTimeoutException e) {
                    lastFailure = "서버 응답 시간이 초과됐어.";
                    if (attempt == 0) pause(1200L);
                } catch (java.io.IOException e) {
                    lastFailure = "네트워크 연결 오류: " + safeMessage(e);
                    if (attempt == 0) pause(1200L);
                } finally {
                    if (connection != null) connection.disconnect();
                }
            }
        }

        if (lastStatus == 429) {
            throw new Exception("Gemini 요청 한도에 도달했어(429). 잠시 후 다시 시도하거나 AI Studio의 사용량 한도를 확인해 줘.\n" + lastFailure);
        }
        if (lastStatus == 503 || lastStatus >= 500 || lastStatus == 408) {
            throw new Exception("Gemini 서버가 현재 요청을 처리하지 못했어. 두 모델을 차례로 재시도했지만 실패했어. 잠시 후 다시 시도해 줘.\n마지막 응답: HTTP " + lastStatus + " · " + lastFailure);
        }
        if (lastStatus == 404) {
            throw new Exception("이 API 키에서 사용할 수 있는 모델을 찾지 못했어(404). Google AI Studio에서 발급한 Gemini API 키인지 확인해 줘.\n" + lastFailure);
        }
        throw new Exception("Gemini 연결 실패" + (lastStatus > 0 ? " (HTTP " + lastStatus + ")" : "") + ": " + lastFailure);
    }

    private static boolean isTemporary(int status) {
        return status == 408 || status == 429 || status == 500
                || status == 502 || status == 503 || status == 504;
    }

    private static void sleepBeforeRetry(HttpURLConnection connection, long fallbackMs) {
        long waitMs = fallbackMs;
        try {
            String retryAfter = connection.getHeaderField("Retry-After");
            if (retryAfter != null) {
                long seconds = Long.parseLong(retryAfter.trim());
                waitMs = Math.max(1000L, Math.min(8000L, seconds * 1000L));
            }
        } catch (Exception ignored) { }
        pause(waitMs);
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static String extractText(String response) throws Exception {
        JSONObject root = new JSONObject(response);
        JSONArray candidates = root.optJSONArray("candidates");
        if (candidates == null || candidates.length() == 0) {
            JSONObject feedback = root.optJSONObject("promptFeedback");
            String reason = feedback == null ? "" : feedback.optString("blockReason", "");
            if (!reason.isEmpty()) throw new Exception("Gemini가 요청을 차단했어: " + reason);
            throw new Exception("Gemini 응답에 답변이 없어. 요청을 짧게 바꿔 다시 시도해 줘.");
        }

        JSONObject content = candidates.getJSONObject(0).optJSONObject("content");
        JSONArray parts = content == null ? null : content.optJSONArray("parts");
        if (parts == null) throw new Exception("Gemini 응답에 텍스트가 없어.");

        StringBuilder answer = new StringBuilder();
        for (int i = 0; i < parts.length(); i++) {
            JSONObject part = parts.optJSONObject(i);
            if (part != null) {
                String text = part.optString("text", "");
                if (!text.isEmpty()) {
                    if (answer.length() > 0) answer.append("\n");
                    answer.append(text);
                }
            }
        }
        if (answer.length() == 0) throw new Exception("Gemini가 빈 답변을 보냈어.");
        return answer.toString().trim();
    }

    private static String errorMessage(String response) {
        if (response == null || response.trim().isEmpty()) return "서버가 오류 내용을 보내지 않았어.";
        try {
            JSONObject root = new JSONObject(response);
            JSONObject error = root.optJSONObject("error");
            if (error != null) return error.optString("message", response);
        } catch (Exception ignored) { }
        return response.length() > 500 ? response.substring(0, 500) : response;
    }

    private static String friendlyError(int status, String message) {
        if (status == 401 || status == 403) {
            return "API 키 인증에 실패했어(" + status + "). 키를 다시 확인해 줘.\n" + message;
        }
        if (status == 400) {
            return "Gemini가 요청 형식을 거부했어(400).\n" + message;
        }
        return "Gemini 요청 실패(HTTP " + status + "): " + message;
    }

    private static String safeMessage(Exception e) {
        String message = e.getMessage();
        return message == null ? e.getClass().getSimpleName() : message;
    }

    private static String readAll(InputStream input) throws Exception {
        if (input == null) return "";
        try (InputStream in = input; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int count;
            while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
            return out.toString("UTF-8");
        }
    }
}
