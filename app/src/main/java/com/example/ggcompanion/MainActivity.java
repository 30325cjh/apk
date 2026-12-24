package com.example.ggcompanion;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String PREFS = "gemini_gg_preferences";

    private SharedPreferences prefs;
    private EditText apiKeyField;
    private EditText variableNameField;
    private EditText variableTypeField;
    private EditText variableValueField;
    private EditText deleteNameField;
    private TextView tokenView;
    private TextView variablesView;
    private final ExecutorService tester = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        ensureDebugToken();
        buildUi();
        refreshVariables();
    }

    private void ensureDebugToken() {
        if (prefs.getString("debug_bridge_token", "").isEmpty()) {
            prefs.edit().putString("debug_bridge_token",
                    UUID.randomUUID().toString().replace("-", "")).apply();
        }
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(22), dp(18), dp(28));
        root.setBackgroundColor(Color.rgb(15, 21, 35));
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("Gemini Game Debugger");
        title.setTextColor(Color.WHITE);
        title.setTextSize(24);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("내가 개발한 게임에서 명시적으로 공개한 변수만 검색하는 디버그 도구");
        subtitle.setTextColor(0xFF9EABC4);
        subtitle.setTextSize(13);
        LinearLayout.LayoutParams subLp = matchWrap();
        subLp.topMargin = dp(6);
        root.addView(subtitle, subLp);

        section(root, "1. Gemini 연결");
        apiKeyField = editText("Google AI Studio API 키", true);
        apiKeyField.setInputType(129);
        apiKeyField.setText(prefs.getString("gemini_api_key", ""));
        root.addView(apiKeyField, matchWrap());

        Button saveKey = button("API 키 저장");
        root.addView(saveKey, top(matchWrap(), 7));
        saveKey.setOnClickListener(v -> saveApiKey());

        Button test = button("Gemini 연결 테스트");
        root.addView(test, top(matchWrap(), 7));
        test.setOnClickListener(v -> testApi());

        Button start = button("플로팅 디버거 켜기");
        root.addView(start, top(matchWrap(), 14));
        start.setOnClickListener(v -> startOverlay());

        Button stop = button("플로팅 디버거 끄기");
        root.addView(stop, top(matchWrap(), 7));
        stop.setOnClickListener(v -> stopService(new Intent(this, OverlayService.class)));

        section(root, "2. 내 게임 연결 정보");
        TextView bridgeInfo = bodyText("개발 중인 내 게임이 아래 주소로 명시적 변수 목록을 보내면 Gemini가 검색해 줘.\n주소: http://127.0.0.1:"
                + DebugBridgeServer.PORT + "/variables\n상태 확인: GET http://127.0.0.1:"
                + DebugBridgeServer.PORT + "/health");
        root.addView(bridgeInfo, matchWrap());

        tokenView = bodyText("디버그 키: " + prefs.getString("debug_bridge_token", ""));
        tokenView.setTextIsSelectable(true);
        root.addView(tokenView, top(matchWrap(), 8));

        Button copyToken = button("디버그 키 복사");
        root.addView(copyToken, top(matchWrap(), 6));
        copyToken.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            clipboard.setPrimaryClip(ClipData.newPlainText("debug key",
                    prefs.getString("debug_bridge_token", "")));
            toast("디버그 키를 복사했어.");
        });

        section(root, "3. 변수 직접 등록 / 업데이트");
        variableNameField = editText("변수 이름 예: player.coins", false);
        root.addView(variableNameField, matchWrap());
        variableTypeField = editText("자료형: number / text / boolean", false);
        variableTypeField.setText("number");
        root.addView(variableTypeField, top(matchWrap(), 6));
        variableValueField = editText("변수 값 예: 1250", false);
        root.addView(variableValueField, top(matchWrap(), 6));

        Button upsert = button("변수 등록 또는 값 업데이트");
        root.addView(upsert, top(matchWrap(), 7));
        upsert.setOnClickListener(v -> saveVariable());

        Button demo = button("예시 변수 7개 추가");
        root.addView(demo, top(matchWrap(), 7));
        demo.setOnClickListener(v -> {
            try {
                DebugVariableStore.addDemoData(this);
                refreshVariables();
                toast("예시 변수 7개를 등록했어.");
            } catch (Exception e) {
                toast(e.getMessage());
            }
        });

        section(root, "4. 등록된 변수");
        variablesView = bodyText("");
        root.addView(variablesView, matchWrap());

        Button refresh = button("변수 목록 새로고침");
        root.addView(refresh, top(matchWrap(), 7));
        refresh.setOnClickListener(v -> refreshVariables());

        deleteNameField = editText("삭제할 변수 이름", false);
        root.addView(deleteNameField, top(matchWrap(), 10));
        Button delete = button("선택한 변수 삭제");
        root.addView(delete, top(matchWrap(), 6));
        delete.setOnClickListener(v -> {
            String name = deleteNameField.getText().toString().trim();
            if (name.isEmpty()) {
                toast("삭제할 변수 이름을 입력해 줘.");
                return;
            }
            DebugVariableStore.remove(this, name);
            refreshVariables();
            toast("변수를 삭제했어.");
        });

        TextView footer = bodyText("\n사용 범위: 개발자가 자기 게임 코드에서 이름·자료형·값을 직접 공개한 변수. 다른 앱의 메모리를 읽거나 수정하지 않아.");
        footer.setTextColor(0xFF9EABC4);
        root.addView(footer, top(matchWrap(), 14));

        setContentView(scroll);
    }

    private void section(LinearLayout root, String text) {
        TextView heading = new TextView(this);
        heading.setText(text);
        heading.setTextColor(0xFF80BCFF);
        heading.setTextSize(15);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        root.addView(heading, top(matchWrap(), 22));
    }

    private EditText editText(String hint, boolean singleLine) {
        EditText field = new EditText(this);
        field.setSingleLine(singleLine);
        field.setTextColor(Color.WHITE);
        field.setHintTextColor(0xFF8390A8);
        field.setHint(hint);
        field.setTextSize(13);
        field.setPadding(dp(12), dp(9), dp(12), dp(9));
        field.setBackground(round(0xFF1B2639, 10));
        return field;
    }

    private TextView bodyText(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(0xFFCBD5E5);
        view.setTextSize(12);
        view.setPadding(dp(3), dp(5), dp(3), dp(5));
        return view;
    }

    private void saveApiKey() {
        String key = apiKeyField.getText().toString().trim();
        if (key.isEmpty()) {
            toast("API 키를 입력해 줘.");
            return;
        }
        prefs.edit().putString("gemini_api_key", key).apply();
        toast("Gemini API 키를 저장했어.");
    }

    private void testApi() {
        String key = apiKeyField.getText().toString().trim();
        if (key.isEmpty()) key = prefs.getString("gemini_api_key", "");
        if (key.isEmpty()) {
            toast("먼저 Gemini API 키를 저장해 줘.");
            return;
        }
        prefs.edit().putString("gemini_api_key", key).apply();
        final String apiKey = key;
        toast("Gemini 연결 테스트 중...");
        tester.execute(() -> {
            try {
                String answer = GeminiClient.generate(apiKey,
                        "Reply with exactly: GEMINI_CONNECTION_OK");
                runOnUiThread(() -> toast("Gemini 연결 성공: " + answer));
            } catch (Exception e) {
                String message = e.getMessage() == null ? "알 수 없는 오류" : e.getMessage();
                runOnUiThread(() -> toast("Gemini 연결 실패: " + message));
            }
        });
    }

    private void startOverlay() {
        String typed = apiKeyField.getText().toString().trim();
        if (!typed.isEmpty()) prefs.edit().putString("gemini_api_key", typed).apply();
        if (prefs.getString("gemini_api_key", "").isEmpty()) {
            toast("먼저 Gemini API 키를 저장해 줘.");
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            Intent permission = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(permission);
            toast("다른 앱 위에 표시 권한을 허용한 뒤 다시 눌러 줘.");
            return;
        }
        Intent intent = new Intent(this, OverlayService.class);
        intent.setAction(OverlayService.ACTION_START);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent);
        else startService(intent);
        toast("플로팅 디버거와 로컬 변수 수신 서버를 시작했어.");
    }

    private void saveVariable() {
        String name = variableNameField.getText().toString().trim();
        String type = variableTypeField.getText().toString().trim();
        String value = variableValueField.getText().toString().trim();
        try {
            DebugVariableStore.upsert(this, name, type, value);
            refreshVariables();
            toast("변수를 등록 또는 업데이트했어.");
        } catch (Exception e) {
            toast(e.getMessage());
        }
    }

    private void refreshVariables() {
        if (variablesView == null) return;
        JSONArray values = DebugVariableStore.getAll(this);
        StringBuilder text = new StringBuilder("등록된 변수: ").append(values.length()).append("개");
        int limit = Math.min(values.length(), 80);
        for (int i = 0; i < limit; i++) {
            JSONObject row = values.optJSONObject(i);
            if (row != null) text.append("\n• ").append(row.optString("name"))
                    .append(" = ").append(row.optString("value"))
                    .append(" [").append(row.optString("type")).append("]");
        }
        if (values.length() > limit) text.append("\n... 나머지 ").append(values.length() - limit).append("개");
        variablesView.setText(text.toString());
    }

    private Button button(String text) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextColor(Color.WHITE);
        button.setTextSize(13);
        button.setBackground(round(0xFF2E5D91, 11));
        return button;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(-1, -2);
    }

    private LinearLayout.LayoutParams top(LinearLayout.LayoutParams params, int margin) {
        params.topMargin = dp(margin);
        return params;
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshVariables();
    }

    @Override
    protected void onDestroy() {
        tester.shutdownNow();
        super.onDestroy();
    }
}
