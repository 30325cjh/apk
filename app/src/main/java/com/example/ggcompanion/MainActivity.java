package com.example.ggcompanion;

import android.Manifest;
import android.app.Activity;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;

public class MainActivity extends Activity {
    private static final String PREFS = "gg_gemini_settings";
    private static final String PREF_API_KEY = "gemini_api_key";
    private static final int REQUEST_STORAGE = 4102;
    private static final String MODEL = "gemini-3.8-flash";
    private static final int MAX_RESULTS = 5000;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private JSONArray history = new JSONArray();
    private EditText apiKeyInput;
    private EditText promptInput;
    private TextView resultView;
    private TextView statusView;
    private Button analyzeButton;
    private Button exportButton;
    private String lastScript = "";
    private SharedPreferences preferences;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        preferences = getSharedPreferences(PREFS, MODE_PRIVATE);
        buildScreen();
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(16, 21, 34));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(22), dp(18), dp(28));
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("GG Gemini Companion");
        title.setTextColor(Color.WHITE);
        title.setTextSize(25);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("LDPlayer · 오프라인 게임용 AI 스크립트 도우미");
        subtitle.setTextColor(0xFF9EABC4);
        subtitle.setTextSize(13);
        addGap(root, 5);
        root.addView(subtitle);

        LinearLayout keyCard = card();
        addGap(root, 18);
        root.addView(keyCard);
        addLabel(keyCard, "1. Gemini API 키");

        apiKeyInput = new EditText(this);
        apiKeyInput.setSingleLine(true);
        apiKeyInput.setTextColor(Color.WHITE);
        apiKeyInput.setHintTextColor(0xFF8491A9);
        apiKeyInput.setHint("Google AI Studio API 키");
        apiKeyInput.setText(preferences.getString(PREF_API_KEY, ""));
        apiKeyInput.setInputType(129);
        addGap(keyCard, 6);
        keyCard.addView(apiKeyInput, matchWrap());

        Button saveKey = makeButton("API 키 저장", 0xFF334B70);
        addGap(keyCard, 8);
        keyCard.addView(saveKey, matchWrap());
        saveKey.setOnClickListener(v -> saveApiKey());

        LinearLayout requestCard = card();
        addGap(root, 14);
        root.addView(requestCard);
        addLabel(requestCard, "2. 바꾸고 싶은 내용을 말해줘");

        promptInput = new EditText(this);
        promptInput.setTextColor(Color.WHITE);
        promptInput.setHintTextColor(0xFF8491A9);
        promptInput.setHint("예: 현재 코인 250000을 10000000으로 바꿔줘");
        promptInput.setGravity(Gravity.TOP | Gravity.START);
        promptInput.setMinLines(3);
        promptInput.setMaxLines(6);
        promptInput.setPadding(dp(12), dp(10), dp(12), dp(10));
        promptInput.setBackground(roundDrawable(0xFF111B2B, 10));
        addGap(requestCard, 6);
        requestCard.addView(promptInput, matchWrap());

        analyzeButton = makeButton("Gemini에게 분석 요청", 0xFF2477B8);
        addGap(requestCard, 10);
        requestCard.addView(analyzeButton, matchWrap());
        analyzeButton.setOnClickListener(v -> analyzeRequest());

        LinearLayout outputCard = card();
        addGap(root, 14);
        root.addView(outputCard);
        addLabel(outputCard, "3. 분석 결과");

        resultView = new TextView(this);
        resultView.setText("요청을 입력하면 Gemini가 필요한 정보를 확인해.");
        resultView.setTextColor(0xFFE1E8F4);
        resultView.setTextSize(14);
        resultView.setTextIsSelectable(true);
        addGap(outputCard, 8);
        outputCard.addView(resultView, matchWrap());

        exportButton = makeButton("Lua 스크립트 내보내기", 0xFF2C775F);
        exportButton.setEnabled(false);
        addGap(outputCard, 12);
        outputCard.addView(exportButton, matchWrap());
        exportButton.setOnClickListener(v -> exportScript());

        Button openGameGuardian = makeButton("GameGuardian 열기", 0xFF46516A);
        addGap(outputCard, 8);
        outputCard.addView(openGameGuardian, matchWrap());
        openGameGuardian.setOnClickListener(v -> openGameGuardian());

        LinearLayout infoCard = card();
        addGap(root, 14);
        root.addView(infoCard);
        addLabel(infoCard, "실행 방법");
        TextView info = new TextView(this);
        info.setText(
                "① 대상 게임을 실행하고 GameGuardian에서 해당 게임을 선택해.\n" +
                "② 이 앱에서 현재 값과 목표 값을 말해줘.\n" +
                "③ Lua 파일을 내보낸 뒤 GameGuardian 검색 탭 → 메뉴 → Execute script에서 파일을 선택해.\n" +
                "④ 결과 개수와 변경 내용을 확인한 다음 GG 안에서 적용을 승인해.\n\n" +
                "이 앱은 게임 메모리를 직접 수정하지 않아. GG의 Lua 엔진이 작업을 수행하며, 실제 적용은 네가 확인해야 해."
        );
        info.setTextColor(0xFFB2BED2);
        info.setTextSize(12);
        addGap(infoCard, 7);
        infoCard.addView(info, matchWrap());

        statusView = new TextView(this);
        statusView.setText("대기 중");
        statusView.setTextColor(0xFF7F8DA7);
        statusView.setTextSize(11);
        statusView.setGravity(Gravity.CENTER);
        addGap(root, 16);
        root.addView(statusView, matchWrap());

        setContentView(scroll);
    }

    private void saveApiKey() {
        String key = apiKeyInput.getText().toString().trim();
        if (key.isEmpty()) {
            toast("API 키를 입력해 줘.");
            return;
        }
        preferences.edit().putString(PREF_API_KEY, key).apply();
        setStatus("API 키가 이 에뮬레이터에 저장됐어.");
        toast("API 키 저장 완료");
    }

    private void analyzeRequest() {
        String apiKey = preferences.getString(PREF_API_KEY, "");
        if (apiKey.isEmpty()) {
            toast("먼저 Gemini API 키를 저장해 줘.");
            return;
        }

        String prompt = promptInput.getText().toString().trim();
        if (prompt.isEmpty()) {
            toast("요청 내용을 입력해 줘.");
            return;
        }

        hideKeyboard();
        exportButton.setEnabled(false);
        lastScript = "";
        resultView.setText("Gemini가 요청을 분석하고 있어...");
        setStatus("Gemini 연결 중");
        analyzeButton.setEnabled(false);

        try {
            if (history.length() > 12) history = new JSONArray();
            history.put(new JSONObject()
                    .put("role", "user")
                    .put("parts", new JSONArray().put(new JSONObject().put("text", prompt))));
        } catch (JSONException e) {
            analyzeButton.setEnabled(true);
            resultView.setText("대화 내용을 준비하지 못했어: " + e.getMessage());
            return;
        }

        final JSONArray requestHistory;
        try {
            requestHistory = new JSONArray(history.toString());
        } catch (JSONException e) {
            analyzeButton.setEnabled(true);
            resultView.setText("대화 기록을 복사하지 못했어.");
            return;
        }

        executor.execute(() -> {
            try {
                String raw = callGemini(apiKey, requestHistory);
                JSONObject response = parseModelJson(raw);
                String state = response.optString("state", "need_info");
                String message = response.optString("message", "응답을 받았지만 설명이 비어 있어.");
                String target = response.optString("target", "대상 값");
                String oldValue = response.optString("oldValue", "").trim();
                String newValue = response.optString("newValue", "").trim();
                String dataType = response.optString("dataType", "DWORD").toUpperCase(Locale.ROOT);

                runOnUiThread(() -> {
                    try {
                        history.put(new JSONObject()
                                .put("role", "model")
                                .put("parts", new JSONArray().put(new JSONObject().put("text", raw))));
                    } catch (JSONException ignored) {
                    }

                    String display = message;
                    if ("ready".equalsIgnoreCase(state)) {
                        if (!isNumeric(oldValue) || !isNumeric(newValue) || !isSupportedType(dataType)) {
                            display += "\n\n안전한 숫자 형식 또는 자료형이 확인되지 않아 스크립트를 만들지 않았어. 현재 값과 변경 값을 숫자로 다시 알려줘.";
                            lastScript = "";
                            exportButton.setEnabled(false);
                        } else {
                            lastScript = makeLuaScript(target, oldValue, newValue, dataType);
                            display += "\n\n대상: " + target +
                                    "\n현재 값: " + oldValue +
                                    "\n변경 값: " + newValue +
                                    "\n자료형: " + dataType +
                                    "\n\n스크립트를 내보낼 수 있어. GG에서 실행하기 전에 대상 게임이 선택되어 있는지 확인해.";
                            exportButton.setEnabled(true);
                        }
                    } else {
                        lastScript = "";
                        exportButton.setEnabled(false);
                    }
                    resultView.setText(display);
                    setStatus("분석 완료");
                    analyzeButton.setEnabled(true);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    resultView.setText("분석 실패: " + e.getMessage());
                    setStatus("요청 실패");
                    analyzeButton.setEnabled(true);
                    exportButton.setEnabled(false);
                });
            }
        });
    }

    private String callGemini(String apiKey, JSONArray contents) throws Exception {
        URL url = new URL("https://generativelanguage.googleapis.com/v1beta/models/" +
                MODEL + ":generateContent");
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("POST");
        connection.setConnectTimeout(20000);
        connection.setReadTimeout(45000);
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        connection.setRequestProperty("x-goog-api-key", apiKey);

        JSONObject body = new JSONObject();
        body.put("systemInstruction", new JSONObject().put("parts",
                new JSONArray().put(new JSONObject().put("text", systemPrompt()))));
        body.put("contents", contents);
        body.put("generationConfig", new JSONObject()
                .put("responseMimeType", "application/json")
                .put("temperature", 0.2));

        try (OutputStream os = connection.getOutputStream()) {
            os.write(body.toString().getBytes(StandardCharsets.UTF_8));
        }

        int status = connection.getResponseCode();
        InputStream stream = status >= 200 && status < 300
                ? connection.getInputStream() : connection.getErrorStream();
        String responseText = readAll(stream);
        connection.disconnect();

        if (status < 200 || status >= 300) {
            String details = responseText;
            try {
                JSONObject error = new JSONObject(responseText);
                details = error.optJSONObject("error") != null
                        ? error.getJSONObject("error").optString("message", responseText)
                        : responseText;
            } catch (Exception ignored) {
            }
            throw new Exception("HTTP " + status + " · " + details);
        }

        JSONObject envelope = new JSONObject(responseText);
        JSONArray candidates = envelope.optJSONArray("candidates");
        if (candidates == null || candidates.length() == 0) {
            throw new Exception("Gemini 응답에 candidates가 없어. API 키나 모델 접근 권한을 확인해 줘.");
        }
        JSONObject content = candidates.getJSONObject(0).optJSONObject("content");
        JSONArray parts = content == null ? null : content.optJSONArray("parts");
        if (parts == null || parts.length() == 0) {
            throw new Exception("Gemini 응답 내용이 비어 있어.");
        }
        return parts.getJSONObject(0).optString("text", "");
    }

    private String systemPrompt() {
        return "너는 오프라인 개인용 싱글플레이 Android 게임의 GameGuardian 값 변경 작업을 돕는 분석 도우미다. " +
                "사용자의 자연어 요청을 분석하되, 실제 메모리를 읽었다고 주장하지 마라. " +
                "현재 값(oldValue)이 대화에 없으면 절대 추측하지 말고 사용자에게 현재 화면에 보이는 정확한 숫자를 물어라. " +
                "변경 값(newValue)도 명확하지 않으면 질문하라. " +
                "정수 카운터의 자료형이 따로 제시되지 않으면 DWORD를 기본값으로 제안하고, 소수 값은 FLOAT를 제안하되 불확실성을 설명하라. " +
                "온라인 멀티플레이, 서버 측 값, 다른 플레이어에게 영향을 주는 요청은 진행하지 말고 오프라인 로컬 게임만 지원한다고 답하라. " +
                "정확한 숫자 한 개를 찾고 바꾸는 단순한 작업만 지원한다. " +
                "반드시 JSON 객체 하나만 반환하라. 형식은 " +
                "{\"state\":\"ready|need_info|blocked\",\"message\":\"한국어 설명\",\"target\":\"값 이름\",\"oldValue\":\"현재 숫자 또는 빈 문자열\",\"newValue\":\"변경 숫자 또는 빈 문자열\",\"dataType\":\"DWORD|QWORD|FLOAT|DOUBLE|WORD|BYTE\"}. " +
                "스크립트 코드나 Lua 코드는 생성하지 말고, 값만 구조화해 반환하라.";
    }

    private JSONObject parseModelJson(String raw) throws JSONException {
        String text = raw == null ? "" : raw.trim();
        int first = text.indexOf('{');
        int last = text.lastIndexOf('}');
        if (first < 0 || last <= first) {
            throw new JSONException("Gemini 응답에서 JSON 객체를 찾지 못했어: " + text);
        }
        return new JSONObject(text.substring(first, last + 1));
    }

    private String makeLuaScript(String target, String oldValue, String newValue, String dataType) {
        String typeConstant = "TYPE_" + dataType;
        String safeTarget = target == null ? "대상 값" :
                target.replaceAll("[^가-힣A-Za-z0-9 _().-]", " ")
                        .replaceAll("\\s+", " ").trim();
        if (safeTarget.isEmpty()) safeTarget = "대상 값";
        if (safeTarget.length() > 80) safeTarget = safeTarget.substring(0, 80);

        return "-- GG Gemini Companion generated script\n" +
                "-- Target: " + safeTarget + "\n" +
                "-- Only run for your offline single-player game.\n" +
                "local target = gg.getTargetPackage()\n" +
                "if target == nil then\n" +
                "  gg.alert('GameGuardian에서 대상 게임 프로세스를 먼저 선택해 주세요.')\n" +
                "  return\n" +
                "end\n" +
                "gg.clearResults()\n" +
                "gg.searchNumber('" + oldValue + "', gg." + typeConstant + ", false, gg.SIGN_EQUAL, 0, -1, 0)\n" +
                "local count = gg.getResultsCount()\n" +
                "if count == 0 then\n" +
                "  gg.alert('현재 값과 일치하는 결과를 찾지 못했습니다. 게임 안의 값과 자료형을 확인해 주세요.')\n" +
                "  return\n" +
                "end\n" +
                "if count > " + MAX_RESULTS + " then\n" +
                "  gg.alert('검색 결과가 " + MAX_RESULTS + "개를 초과해 변경을 중단했습니다. 더 정확한 현재 값을 사용해 주세요.')\n" +
                "  return\n" +
                "end\n" +
                "local answer = gg.alert('대상: " + safeTarget + "\\n검색 결과: ' .. tostring(count) .. '개\\n현재 값: " + oldValue + "\\n변경 값: " + newValue + "\\n\\n이 값들을 변경할까요?', '변경', '취소')\n" +
                "if answer ~= 1 then\n" +
                "  gg.clearResults()\n" +
                "  return\n" +
                "end\n" +
                "gg.getResults(count)\n" +
                "local changed = gg.editAll('" + newValue + "', gg." + typeConstant + ")\n" +
                "gg.alert('완료: ' .. tostring(changed) .. '개 항목을 변경했습니다.')\n" +
                "gg.clearResults()\n";
    }

    private boolean isNumeric(String value) {
        return value != null && Pattern.matches("[-+]?(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)", value);
    }

    private boolean isSupportedType(String type) {
        return "DWORD".equals(type) || "QWORD".equals(type) ||
                "FLOAT".equals(type) || "DOUBLE".equals(type) ||
                "WORD".equals(type) || "BYTE".equals(type);
    }

    private void exportScript() {
        if (lastScript.isEmpty()) {
            toast("먼저 Gemini 분석을 완료해 줘.");
            return;
        }
        if (Build.VERSION.SDK_INT <= 28 &&
                checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQUEST_STORAGE);
            return;
        }
        writeScriptFile();
    }

    private void writeScriptFile() {
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        String fileName = "GeminiGG_" + stamp + ".lua";
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
                values.put(MediaStore.Downloads.MIME_TYPE, "text/plain");
                values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/GeminiGG");
                Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri == null) throw new Exception("Downloads 파일을 만들지 못했어.");
                try (OutputStream output = getContentResolver().openOutputStream(uri)) {
                    if (output == null) throw new Exception("파일 스트림을 열지 못했어.");
                    output.write(lastScript.getBytes(StandardCharsets.UTF_8));
                }
            } else {
                File folder = new File(Environment.getExternalStoragePublicDirectory(
                        Environment.DIRECTORY_DOWNLOADS), "GeminiGG");
                if (!folder.exists() && !folder.mkdirs()) {
                    throw new Exception("Downloads/GeminiGG 폴더를 만들지 못했어.");
                }
                File file = new File(folder, fileName);
                try (FileOutputStream output = new FileOutputStream(file)) {
                    output.write(lastScript.getBytes(StandardCharsets.UTF_8));
                }
            }
            setStatus("저장 완료: Downloads/GeminiGG/" + fileName);
            resultView.append("\n\n저장 완료: Downloads/GeminiGG/" + fileName +
                    "\n이제 GameGuardian의 Execute script에서 이 파일을 선택해.");
            toast("Lua 파일 저장 완료");
        } catch (Exception e) {
            setStatus("파일 저장 실패");
            toast("파일 저장 실패: " + e.getMessage());
        }
    }

    private void openGameGuardian() {
        Intent launcher = new Intent(Intent.ACTION_MAIN);
        launcher.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = getPackageManager().queryIntentActivities(launcher, 0);
        for (ResolveInfo info : apps) {
            String label = String.valueOf(info.loadLabel(getPackageManager())).toLowerCase(Locale.ROOT);
            String packageName = info.activityInfo.packageName.toLowerCase(Locale.ROOT);
            if (label.contains("gameguardian") || packageName.contains("gameguardian")) {
                Intent open = new Intent(Intent.ACTION_MAIN);
                open.addCategory(Intent.CATEGORY_LAUNCHER);
                open.setClassName(info.activityInfo.packageName, info.activityInfo.name);
                try {
                    startActivity(open);
                    return;
                } catch (Exception ignored) {
                }
            }
        }
        toast("GameGuardian을 자동으로 찾지 못했어. LDPlayer에서 직접 실행해 줘.");
    }

    private String readAll(InputStream input) throws Exception {
        if (input == null) return "";
        StringBuilder result = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) result.append(line);
        }
        return result.toString();
    }

    private void hideKeyboard() {
        try {
            InputMethodManager manager = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            manager.hideSoftInputFromWindow(promptInput.getWindowToken(), 0);
        } catch (Exception ignored) {
        }
    }

    private void setStatus(String text) {
        if (statusView != null) statusView.setText(text);
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }

    private LinearLayout card() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(14), dp(14), dp(14), dp(14));
        layout.setBackground(roundDrawable(0xFF1B2639, 16));
        return layout;
    }

    private void addLabel(LinearLayout parent, String text) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextColor(Color.WHITE);
        label.setTextSize(15);
        label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        parent.addView(label, matchWrap());
    }

    private Button makeButton(String text, int color) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextColor(Color.WHITE);
        button.setAllCaps(false);
        button.setTextSize(14);
        button.setBackground(roundDrawable(color, 12));
        button.setPadding(dp(10), dp(7), dp(10), dp(7));
        return button;
    }

    private GradientDrawable roundDrawable(int color, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        return drawable;
    }

    private void addGap(LinearLayout parent, int heightDp) {
        View gap = new View(this);
        parent.addView(gap, new LinearLayout.LayoutParams(1, dp(heightDp)));
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_STORAGE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                writeScriptFile();
            } else {
                toast("파일 저장 권한이 필요해.");
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
