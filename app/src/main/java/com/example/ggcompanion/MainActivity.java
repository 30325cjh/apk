package com.example.ggcompanion;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.Manifest;
import android.content.pm.PackageManager;
import android.provider.MediaStore;
import android.content.ContentValues;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

public class MainActivity extends Activity {
    private static final String PREFS = "gemini_gg_preferences";
    private static final int REQ_STORAGE = 774;
    private EditText apiKeyField;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        ensureBridgeToken();
        buildUi();
    }

    private void ensureBridgeToken() {
        if (prefs.getString("bridge_token", "").isEmpty()) {
            prefs.edit().putString("bridge_token", UUID.randomUUID().toString().replace("-", "")).apply();
        }
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(24));
        root.setBackgroundColor(Color.rgb(15, 21, 35));

        TextView title = new TextView(this);
        title.setText("GG Gemini Companion");
        title.setTextColor(Color.WHITE);
        title.setTextSize(25);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("GameGuardian에 Gemini 채팅을 연결하는 오버레이");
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
        save.setOnClickListener(v -> {
            String key = apiKeyField.getText().toString().trim();
            if (key.isEmpty()) {
                toast("API 키를 입력해 줘.");
                return;
            }
            prefs.edit().putString("gemini_api_key", key).apply();
            toast("API 키를 이 에뮬레이터에 저장했어.");
        });

        Button start = button("화면 위 Gemini 아이콘 켜기");
        LinearLayout.LayoutParams startLp = matchWrap();
        startLp.topMargin = dp(18);
        root.addView(start, startLp);
        start.setOnClickListener(v -> startOverlay());

        Button export = button("GameGuardian 연결 스크립트 내보내기");
        LinearLayout.LayoutParams exportLp = matchWrap();
        exportLp.topMargin = dp(8);
        root.addView(export, exportLp);
        export.setOnClickListener(v -> exportConnector());

        Button open = button("GameGuardian 열기");
        LinearLayout.LayoutParams openLp = matchWrap();
        openLp.topMargin = dp(8);
        root.addView(open, openLp);
        open.setOnClickListener(v -> openGameGuardian());

        Button stop = button("화면 위 아이콘 끄기");
        LinearLayout.LayoutParams stopLp = matchWrap();
        stopLp.topMargin = dp(8);
        root.addView(stop, stopLp);
        stop.setOnClickListener(v -> {
            Intent intent = new Intent(this, OverlayService.class);
            intent.setAction(OverlayService.ACTION_STOP);
            startService(intent);
        });

        TextView instructions = new TextView(this);
        instructions.setText(
                "\n처음 한 번만 연결하면 돼.\n" +
                "1. API 키를 저장하고 화면 위 Gemini 아이콘을 켜.\n" +
                "2. 연결 스크립트를 내보내.\n" +
                "3. GameGuardian → 검색 탭 → 메뉴 → Execute script에서 gg_gemini_bridge.lua를 실행해.\n" +
                "4. 게임 화면 위 Gemini 아이콘을 눌러 숫자 검색을 요청해.\n" +
                "5. GG가 검색 결과를 띄우면 네가 원하는 항목을 직접 수정해.\n\n" +
                "주의: 이 버전은 정확한 숫자 검색과 검색 범위 좁히기를 지원해. Gemini가 게임 메모리를 직접 읽는 건 아니며, 검색 실행은 GG가 담당해. 자동 값 수정은 하지 않아."
        );
        instructions.setTextColor(0xFFB5C0D2);
        instructions.setTextSize(13);
        LinearLayout.LayoutParams infoLp = matchWrap();
        infoLp.topMargin = dp(18);
        root.addView(instructions, infoLp);

        setContentView(root);
    }

    private void startOverlay() {
        if (apiKeyField.getText().toString().trim().isEmpty() &&
                prefs.getString("gemini_api_key", "").isEmpty()) {
            toast("먼저 Gemini API 키를 저장해 줘.");
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            Intent permission = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(permission);
            toast("다른 앱 위에 표시 권한을 허용한 뒤 이 화면에서 다시 눌러 줘.");
            return;
        }
        String typedKey = apiKeyField.getText().toString().trim();
        if (!typedKey.isEmpty()) prefs.edit().putString("gemini_api_key", typedKey).apply();
        Intent intent = new Intent(this, OverlayService.class);
        intent.setAction(OverlayService.ACTION_START);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent);
        else startService(intent);
        toast("Gemini 플로팅 아이콘을 켰어.");
    }

    private void exportConnector() {
        if (Build.VERSION.SDK_INT <= 28 &&
                checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_STORAGE);
            return;
        }
        writeConnectorFile();
    }

    private void writeConnectorFile() {
        String token = prefs.getString("bridge_token", "");
        try {
            java.io.InputStream in = getAssets().open("gg_gemini_bridge.lua");
            java.io.ByteArrayOutputStream buffer = new java.io.ByteArrayOutputStream();
            byte[] data = new byte[4096];
            int n;
            while ((n = in.read(data)) != -1) buffer.write(data, 0, n);
            in.close();
            String script = buffer.toString("UTF-8").replace("__BRIDGE_TOKEN__", token);
            String fileName = "gg_gemini_bridge.lua";

            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
                values.put(MediaStore.Downloads.MIME_TYPE, "text/plain");
                values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/GeminiGG");
                Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri == null) throw new Exception("Downloads 파일을 만들지 못했어.");
                try (OutputStream output = getContentResolver().openOutputStream(uri)) {
                    if (output == null) throw new Exception("파일을 열지 못했어.");
                    output.write(script.getBytes(StandardCharsets.UTF_8));
                }
            } else {
                java.io.File folder = new java.io.File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "GeminiGG");
                if (!folder.exists() && !folder.mkdirs()) throw new Exception("Downloads 폴더를 만들지 못했어.");
                java.io.File file = new java.io.File(folder, fileName);
                try (OutputStream output = new java.io.FileOutputStream(file)) {
                    output.write(script.getBytes(StandardCharsets.UTF_8));
                }
            }
            toast("Downloads/GeminiGG/gg_gemini_bridge.lua 저장 완료");
        } catch (Exception e) {
            toast("스크립트 저장 실패: " + e.getMessage());
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_STORAGE && grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            writeConnectorFile();
        } else if (requestCode == REQ_STORAGE) {
            toast("스크립트 파일을 저장하려면 저장 권한이 필요해.");
        }
    }

    private void openGameGuardian() {
        Intent launch = new Intent(Intent.ACTION_MAIN);
        launch.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = getPackageManager().queryIntentActivities(launch, 0);
        for (ResolveInfo info : apps) {
            String label = String.valueOf(info.loadLabel(getPackageManager())).toLowerCase();
            String pkg = info.activityInfo.packageName.toLowerCase();
            if (label.contains("gameguardian") || pkg.contains("gameguardian")) {
                Intent open = new Intent(Intent.ACTION_MAIN);
                open.addCategory(Intent.CATEGORY_LAUNCHER);
                open.setClassName(info.activityInfo.packageName, info.activityInfo.name);
                try {
                    startActivity(open);
                    return;
                } catch (Exception ignored) { }
            }
        }
        toast("GameGuardian을 자동으로 찾지 못했어. LDPlayer에서 직접 실행해 줘.");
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
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setTextSize(14);
        b.setBackground(round(0xFF2E5D91, 12));
        return b;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(-1, -2);
    }

    private int dp(float value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }
}
