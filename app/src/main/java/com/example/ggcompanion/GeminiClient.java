package com.example.ggcompanion;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Gemini client used only to interpret searches over explicitly exposed debug variables. */
public final class GeminiClient {
    private static final String[] MODELS = {
            "gemini-3.5-flash-lite",
            "gemini-3.8-flash"
    };

    private GeminiClient() { }

    public static String generate(String apiKey, String prompt) throws Exception {
        JSONObject request = new JSONObject();
        request.put("contents", new JSONArray().put(new JSONObject()
                .put("role", "user")
                .put("parts", new JSONArray().put(new JSONObject().put("text", prompt)))));
        return call(apiKey, request);
    }

    public static JSONObject analyzeDebugQuery(String apiKey, String question, JSONArray variables) throws Exception {
        String instructions =
                "You are a helper for a developer's OWN game debug registry. " +
                "The registry contains only variables that the developer explicitly published from their own game code. " +
                "Never suggest reading another app's memory, process attachment, or changing values. " +
                "Return exactly one JSON object and no markdown, with fields: " +
                "{\"action\":\"SEARCH|NARROW|LIST|HELP\",\"nameContains\":\"substring or empty\"," +
                "\"operator\":\"ANY|EQ|GT|GTE|LT|LTE|CONTAINS\",\"value\":\"string or number as text\"," +
                "\"message\":\"short Korean explanation\"}. " +
                "Use SEARCH for a new filter, NARROW when the user asks to refine previous results, LIST to show all variables, HELP if unclear. " +
                "Use nameContains to identify a variable by its name. EQ is exact value equality; numeric operators compare numbers; " +
                "CONTAINS checks text. Do not invent variable names or values. If not enough information, use HELP.\n\n" +
                "REGISTERED DEBUG VARIABLES (JSON): " + variables.toString() + "\n\n" +
                "USER REQUEST: " + question;

        JSONObject request = new JSONObject();
        request.put("contents", new JSONArray().put(new JSONObject()
                .put("role", "user")
                .put("parts", new JSONArray().put(new JSONObject().put("text", instructions)))));
        request.put("generationConfig", new JSONObject().put("maxOutputTokens", 300));
        String response = call(apiKey, request);
        String json = extractJson(response);
        JSONObject parsed = new JSONObject(json);
        String action = parsed.optString("action", "HELP").toUpperCase();
        if (!action.equals("SEARCH") && !action.equals("NARROW")
                && !action.equals("LIST") && !action.equals("HELP")) {
            action = "HELP";
        }
        parsed.put("action", action);
        String op = parsed.optString("operator", "ANY").toUpperCase();
        if (!op.equals("ANY") && !op.equals("EQ") && !op.equals("GT")
                && !op.equals("GTE") && !op.equals("LT") && !op.equals("LTE")
                && !op.equals("CONTAINS")) op = "ANY";
        parsed.put("operator", op);
        return parsed;
    }

    private static String call(String apiKey, JSONObject body) throws Exception {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            throw new Exception("Gemini API 키가 비어 있어. 앱에서 키를 저장해 줘.");
        }
        String lastError = "알 수 없는 오류";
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

                    byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
                    connection.setFixedLengthStreamingMode(bytes.length);
                    try (OutputStream out = connection.getOutputStream()) {
                        out.write(bytes);
                    }
                    lastStatus = connection.getResponseCode();
                    InputStream stream = lastStatus >= 200 && lastStatus < 300
                            ? connection.getInputStream() : connection.getErrorStream();
                    String response = readAll(stream);

                    if (lastStatus >= 200 && lastStatus < 300) return extractText(response);
                    lastError = parseError(response);

                    if (lastStatus == 400 || lastStatus == 401 || lastStatus == 403) {
                        throw new Exception(explainStatus(lastStatus, lastError));
                    }
                    if (lastStatus == 404) break;
                    if (!isRetryable(lastStatus)) {
                        throw new Exception(explainStatus(lastStatus, lastError));
                    }
                    if (attempt == 0) pause(retryDelay(connection, 1200L));
                } catch (java.net.SocketTimeoutException e) {
                    lastError = "요청 시간이 초과됐어.";
                    if (attempt == 0) pause(1200L);
                } catch (java.io.IOException e) {
                    lastError = e.getMessage() == null ? "네트워크 연결 오류" : e.getMessage();
                    if (attempt == 0) pause(1200L);
                } finally {
                    if (connection != null) connection.disconnect();
                }
            }
        }

        if (lastStatus == 429) {
            throw new Exception("Gemini 요청 한도(429)에 도달했어. 사용량 또는 모델 접근 권한을 확인해 줘. " + lastError);
        }
        if (lastStatus == 503 || lastStatus >= 500 || lastStatus == 408) {
            throw new Exception("Gemini 서버가 응답하지 않아. 두 모델로 재시도했지만 실패했어. HTTP "
                    + lastStatus + ": " + lastError);
        }
        if (lastStatus == 404) {
            throw new Exception("사용 가능한 Gemini 모델을 찾지 못했어(404). AI Studio API 키와 모델 접근 권한을 확인해 줘. " + lastError);
        }
        throw new Exception("Gemini 연결 실패" + (lastStatus > 0 ? " (HTTP " + lastStatus + ")" : "")
                + ": " + lastError);
    }

    private static boolean isRetryable(int status) {
        return status == 408 || status == 429 || status == 500
                || status == 502 || status == 503 || status == 504;
    }

    private static long retryDelay(HttpURLConnection connection, long fallback) {
        try {
            String value = connection.getHeaderField("Retry-After");
            if (value != null) return Math.max(1000L, Math.min(8000L, Long.parseLong(value.trim()) * 1000L));
        } catch (Exception ignored) { }
        return fallback;
    }

    private static void pause(long ms) {
        try { Thread.sleep(ms); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    private static String extractText(String response) throws Exception {
        JSONObject root = new JSONObject(response);
        JSONArray candidates = root.optJSONArray("candidates");
        if (candidates == null || candidates.length() == 0) {
            throw new Exception("Gemini 응답이 비어 있어.");
        }
        JSONObject content = candidates.getJSONObject(0).optJSONObject("content");
        JSONArray parts = content == null ? null : content.optJSONArray("parts");
        if (parts == null) throw new Exception("Gemini 응답에 텍스트가 없어.");
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < parts.length(); i++) {
            JSONObject part = parts.optJSONObject(i);
            if (part != null) {
                String text = part.optString("text", "");
                if (!text.isEmpty()) result.append(text);
            }
        }
        if (result.length() == 0) throw new Exception("Gemini가 빈 답변을 보냈어.");
        return result.toString().trim();
    }

    private static String extractJson(String text) throws Exception {
        String value = text.trim();
        if (value.startsWith("```")) {
            int firstLine = value.indexOf((char) 10);
            if (firstLine >= 0) value = value.substring(firstLine + 1);
            int closing = value.lastIndexOf("```");
            if (closing >= 0) value = value.substring(0, closing);
        }
        int start = value.indexOf('{');
        int end = value.lastIndexOf('}');
        if (start < 0 || end <= start) throw new Exception("Gemini가 검색 조건 JSON을 반환하지 않았어: " + value);
        return value.substring(start, end + 1);
    }

    private static String parseError(String response) {
        try {
            JSONObject root = new JSONObject(response);
            JSONObject error = root.optJSONObject("error");
            if (error != null) return error.optString("message", response);
        } catch (Exception ignored) { }
        return response == null ? "서버 오류" : response.substring(0, Math.min(400, response.length()));
    }

    private static String explainStatus(int status, String message) {
        if (status == 400) return "Gemini 요청 형식 오류(400): " + message;
        if (status == 401 || status == 403) return "API 키 인증/권한 오류(" + status + "): " + message;
        return "Gemini 요청 실패(HTTP " + status + "): " + message;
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
