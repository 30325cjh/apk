package com.example.ggcompanion;

import android.app.Activity;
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

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String PREFS = "gemini_gg_preferences";

    private EditText apiKeyField;
    private SharedPreferences prefs;
    private final ExecutorService tester = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        buildUi();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(24));
        root.setBackgroundColor(Color.rgb(15, 21, 35));
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("Gemini Floating Assistant");
        title.setTextColor(Color.WHITE);
        title.setTextSize(24);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("화면 위에 떠 있는 Gemini 채팅 비서");
        subtitle.setTextColor(0xFF9EABC4);
        subtitle.setTextSize(13);
        LinearLayout.LayoutParams subLp = matchWrap();
        subLp.topMargin = dp(6);
        root.addView(subtitle, subLp);

        TextView keyLabel = label("Gemini API 키");
        LinearLayout.LayoutParams labelLp = matchWrap();
        labelLp.topMargin = dp(22);
        root.addView(keyLabel, labelLp);

        apiKeyField = new EditText(this);
        apiKeyField.setSingleLine(true);
        apiKeyField.setTextColor(Color.WHITE);
        apiKeyField.setHintTextColor(0xFF8390A8);
        apiKeyField.setHint("Google AI Studio API 키");
        apiKeyField.setInputType(129);
        apiKeyField.setText(prefs.getString("gemini_api_key", ""));
        apiKeyField.setPadding(dp(12), dp(10), dp(12), dp(10));
        apiKeyField.setBackground(round(0xFF1B2639, 12));
        LinearLayout.LayoutParams keyLp = matchWrap();
        keyLp.topMargin = dp(8);
        root.addView(apiKeyField, keyLp);

        Button save = button("API 키 저장");
        LinearLayout.LayoutParams saveLp = matchWrap();
        saveLp.topMargin = dp(8);
        root.addView(save, saveLp);
        save.setOnClickListener(v -> saveApiKey());

        Button test = button("Gemini 연결 테스트");
        LinearLayout.LayoutParams testLp = matchWrap();
        testLp.topMargin = dp(8);
        root.addView(test, testLp);
        test.setOnClickListener(v -> testApi());

        Button start = button("화면 위 Gemini 아이콘 켜기");
        LinearLayout.LayoutParams startLp = matchWrap();
        startLp.topMargin = dp(18);
        root.addView(start, startLp);
        start.setOnClickListener(v -> startOverlay());

        Button stop = button("화면 위 아이콘 끄기");
        LinearLayout.LayoutParams stopLp = matchWrap();
        stopLp.topMargin = dp(8);
        root.addView(stop, stopLp);
        stop.setOnClickListener(v ->
                stopService(new Intent(this, OverlayService.class)));

        TextView instructions = new TextView(this);
        instructions.setText(
                "\n사용 방법\n" +
                "1. Gemini API 키를 저장해.\n" +
                "2. 'Gemini 연결 테스트'를 눌러 API 응답을 확인해.\n" +
                "3. 화면 위 Gemini 아이콘을 켜.\n" +
                "4. 다른 앱 위에 나타난 AI 아이콘을 눌러 대화해.\n\n" +
                "연결 안정성\n" +
                "• 기본 모델 응답이 지연되면 보조 모델로 자동 전환해.\n" +
                "• 일시적인 서버 오류는 짧게 재시도해.\n" +
                "• API 키 오류와 사용량 한도 오류는 구분해서 알려줘.\n\n" +
                "이 버전은 일반 Gemini 채팅과 플로팅 창만 제공해."
        );
        instructions.setTextColor(0xFFB5C0D2);
        instructions.setTextSize(13);
        LinearLayout.LayoutParams infoLp = matchWrap();
        infoLp.topMargin = dp(18);
        root.addView(instructions, infoLp);

        setContentView(scroll);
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
            toast("먼저 Gemini API 키를 입력하고 저장해 줘.");
            return;
        }

        final String testKey = key;
        prefs.edit().putString("gemini_api_key", testKey).apply();
        toast("Gemini 연결을 테스트하고 있어.");
        tester.execute(() -> {
            try {
                String reply = GeminiClient.generate(testKey, "Reply with exactly: Gemini 연결 성공");
                runOnUiThread(() -> toast("Gemini 연결 성공: " + reply));
            } catch (Exception e) {
                String message = e.getMessage() == null ? "알 수 없는 오류" : e.getMessage();
                runOnUiThread(() -> toast("연결 실패: " + message));
            }
        });
    }

    private void startOverlay() {
        String typedKey = apiKeyField.getText().toString().trim();
        if (!typedKey.isEmpty()) {
            prefs.edit().putString("gemini_api_key", typedKey).apply();
        }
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
        toast("Gemini 플로팅 아이콘을 켰어.");
    }

    private TextView label(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(Color.WHITE);
        view.setTextSize(15);
        view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private Button button(String text) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextColor(Color.WHITE);
        button.setTextSize(14);
        button.setBackground(round(0xFF2E5D91, 12));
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

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onDestroy() {
        tester.shutdownNow();
        super.onDestroy();
    }
}
