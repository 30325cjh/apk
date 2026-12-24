package com.example.ggcompanion;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class OverlayService extends Service {
    public static final String ACTION_START = "com.example.ggcompanion.START";
    public static final String ACTION_STOP = "com.example.ggcompanion.STOP";

    private static final String PREFS = "gemini_gg_preferences";
    private static final String CHANNEL = "own_game_debug_assistant";

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    private WindowManager windowManager;
    private WindowManager.LayoutParams windowParams;
    private LinearLayout root;
    private LinearLayout panel;
    private TextView connectionStatus;
    private TextView conversation;
    private ScrollView conversationScroll;
    private EditText messageInput;
    private Button sendButton;
    private boolean overlayAdded;
    private boolean panelOpen;
    private boolean sending;
    private DebugBridgeServer debugServer;

    @Override
    public void onCreate() {
        super.onCreate();
        startForeground(21, buildNotification());
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        debugServer = new DebugBridgeServer(this);
        debugServer.start();
        createOverlay();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        return START_STICKY;
    }

    private Notification buildNotification() {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL, "자체 게임 디버그 비서", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Gemini 플로팅 채팅과 개발용 변수 수신 서버를 유지합니다.");
            manager.createNotificationChannel(channel);
        }
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL)
                : new Notification.Builder(this);
        return builder.setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Gemini 개발용 디버그 비서 실행 중")
                .setContentText("명시적으로 공개된 게임 변수만 확인합니다.")
                .setOngoing(true)
                .build();
    }

    private void createOverlay() {
        if (overlayAdded || (Build.VERSION.SDK_INT >= 23
                && !android.provider.Settings.canDrawOverlays(this))) return;

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.RIGHT);
        root.setPadding(dp(4), dp(4), dp(4), dp(4));
        root.setBackgroundColor(Color.TRANSPARENT);

        TextView bubble = new TextView(this);
        bubble.setText("DBG");
        bubble.setTextColor(Color.WHITE);
        bubble.setTextSize(13);
        bubble.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        bubble.setGravity(Gravity.CENTER);
        bubble.setBackground(circle(0xFF2878C8));
        LinearLayout.LayoutParams bubbleLp = new LinearLayout.LayoutParams(dp(56), dp(56));
        bubbleLp.gravity = Gravity.RIGHT;
        root.addView(bubble, bubbleLp);

        bubble.setOnTouchListener(new View.OnTouchListener() {
            private float downX, downY;
            private int startX, startY;
            private boolean moved;

            @Override
            public boolean onTouch(View view, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = event.getRawX();
                        downY = event.getRawY();
                        startX = windowParams.x;
                        startY = windowParams.y;
                        moved = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = event.getRawX() - downX;
                        float dy = event.getRawY() - downY;
                        if (Math.abs(dx) > dp(5) || Math.abs(dy) > dp(5)) moved = true;
                        if (moved) {
                            windowParams.x = Math.max(0, startX - (int) dx);
                            windowParams.y = Math.max(0, startY + (int) dy);
                            try { windowManager.updateViewLayout(root, windowParams); }
                            catch (Exception ignored) { }
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!moved) togglePanel();
                        return true;
                    default:
                        return false;
                }
            }
        });

        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(12), dp(12), dp(12), dp(12));
        panel.setBackground(rounded(0xF21A2436, 16));
        LinearLayout.LayoutParams panelLp = new LinearLayout.LayoutParams(dp(304), -2);
        panelLp.topMargin = dp(8);
        panelLp.gravity = Gravity.RIGHT;
        root.addView(panel, panelLp);
        panel.setVisibility(View.GONE);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        panel.addView(header, matchWrap());

        TextView heading = new TextView(this);
        heading.setText("Gemini 게임 변수 디버거");
        heading.setTextColor(Color.WHITE);
        heading.setTextSize(14);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        header.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));

        TextView close = new TextView(this);
        close.setText("×");
        close.setTextColor(0xFFD7E1F0);
        close.setTextSize(24);
        close.setGravity(Gravity.CENTER);
        header.addView(close, new LinearLayout.LayoutParams(dp(32), dp(32)));
        close.setOnClickListener(v -> closePanel());

        connectionStatus = new TextView(this);
        connectionStatus.setText("내 게임 변수 브리지 · 127.0.0.1:" + DebugBridgeServer.PORT);
        connectionStatus.setTextColor(0xFF9CB1CC);
        connectionStatus.setTextSize(10);
        LinearLayout.LayoutParams statusLp = matchWrap();
        statusLp.topMargin = dp(4);
        panel.addView(connectionStatus, statusLp);

        conversationScroll = new ScrollView(this);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(-1, dp(220));
        scrollLp.topMargin = dp(8);
        panel.addView(conversationScroll, scrollLp);

        conversation = new TextView(this);
        conversation.setText("개발 중인 내 게임이 공개한 변수만 Gemini로 찾아볼 수 있어.\n예: player.coins가 1250인 변수를 찾아 줘.");
        conversation.setTextColor(0xFFE5EBF5);
        conversation.setTextSize(12);
        conversation.setPadding(dp(8), dp(8), dp(8), dp(8));
        conversationScroll.addView(conversation, new ScrollView.LayoutParams(-1, -2));

        messageInput = new EditText(this);
        messageInput.setTextColor(Color.WHITE);
        messageInput.setHintTextColor(0xFF8491A9);
        messageInput.setHint("변수 이름이나 찾을 조건을 입력");
        messageInput.setTextSize(13);
        messageInput.setMinLines(2);
        messageInput.setMaxLines(4);
        messageInput.setGravity(Gravity.TOP | Gravity.START);
        messageInput.setPadding(dp(9), dp(8), dp(9), dp(8));
        messageInput.setBackground(rounded(0xFF101827, 10));
        LinearLayout.LayoutParams inputLp = matchWrap();
        inputLp.topMargin = dp(8);
        panel.addView(messageInput, inputLp);

        sendButton = makeButton("변수 검색", 0xFF2477B8);
        LinearLayout.LayoutParams sendLp = matchWrap();
        sendLp.topMargin = dp(7);
        panel.addView(sendButton, sendLp);
        sendButton.setOnClickListener(v -> sendMessage());

        TextView note = new TextView(this);
        note.setText("읽기 전용 · 변수 값 변경은 개발 중인 게임에서 직접 테스트");
        note.setTextColor(0xFF9CAAC0);
        note.setTextSize(10);
        LinearLayout.LayoutParams noteLp = matchWrap();
        noteLp.topMargin = dp(6);
        panel.addView(note, noteLp);

        windowParams = new WindowManager.LayoutParams(
                -2, -2,
                Build.VERSION.SDK_INT >= 26
                        ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        windowParams.gravity = Gravity.TOP | Gravity.RIGHT;
        windowParams.x = dp(16);
        windowParams.y = dp(150);
        try {
            windowManager.addView(root, windowParams);
            overlayAdded = true;
        } catch (Exception e) {
            setStatus("화면 위 표시 권한을 확인해 줘.");
        }
    }

    private void togglePanel() {
        if (panelOpen) {
            closePanel();
            return;
        }
        panelOpen = true;
        panel.setVisibility(View.VISIBLE);
        windowParams.flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL;
        windowParams.width = dp(320);
        windowParams.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
        try { windowManager.updateViewLayout(root, windowParams); }
        catch (Exception ignored) { }
        setStatus("디버그 변수 수신 준비 · 127.0.0.1:" + DebugBridgeServer.PORT);
    }

    private void closePanel() {
        panelOpen = false;
        if (panel != null) panel.setVisibility(View.GONE);
        if (windowParams != null && overlayAdded) {
            windowParams.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;
            windowParams.width = -2;
            try { windowManager.updateViewLayout(root, windowParams); }
            catch (Exception ignored) { }
        }
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (messageInput != null) imm.hideSoftInputFromWindow(messageInput.getWindowToken(), 0);
        } catch (Exception ignored) { }
    }

    private void sendMessage() {
        if (sending) return;
        String question = messageInput.getText().toString().trim();
        if (question.isEmpty()) return;
        String key = getSharedPreferences(PREFS, MODE_PRIVATE).getString("gemini_api_key", "");
        if (key.isEmpty()) {
            append("시스템", "앱에서 Gemini API 키를 먼저 저장해 줘.");
            return;
        }

        final JSONArray registered = DebugVariableStore.getAll(this);
        if (registered.length() == 0) {
            append("시스템", "등록된 게임 변수가 없어. 앱에서 예시 변수를 추가하거나 개발 중인 게임이 127.0.0.1:"
                    + DebugBridgeServer.PORT + "/variables 로 명시적 디버그 변수를 보내도록 연결해 줘.");
            return;
        }

        messageInput.setText("");
        append("나", question);
        sending = true;
        sendButton.setEnabled(false);
        setStatus("Gemini가 검색 조건을 해석하고 있어...");

        worker.execute(() -> {
            try {
                JSONObject criteria = GeminiClient.analyzeDebugQuery(key, question, registered);
                String action = criteria.optString("action", "HELP");
                String explanation = criteria.optString("message", "");
                final String resultText;

                if ("HELP".equals(action)) {
                    resultText = explanation.isEmpty()
                            ? "변수 이름과 찾을 조건을 말해 줘. 예: coins 값이 1250인 변수를 찾아 줘."
                            : explanation;
                } else if ("LIST".equals(action)) {
                    criteria.put("action", "SEARCH").put("operator", "ANY").put("nameContains", "").put("value", "");
                    JSONArray found = DebugVariableStore.query(this, criteria);
                    resultText = formatResults(explanation, found);
                } else {
                    JSONArray found = DebugVariableStore.query(this, criteria);
                    resultText = formatResults(explanation, found);
                }

                main.post(() -> {
                    append("Gemini", resultText);
                    setStatus("변수 " + DebugVariableStore.getAll(this).length()
                            + "개 등록 · 검색 결과 표시 완료");
                    sending = false;
                    sendButton.setEnabled(true);
                });
            } catch (Exception e) {
                String error = e.getMessage() == null ? "Gemini 요청에 실패했어." : e.getMessage();
                main.post(() -> {
                    append("시스템", error);
                    setStatus("Gemini 검색 실패");
                    sending = false;
                    sendButton.setEnabled(true);
                });
            }
        });
    }

    private String formatResults(String explanation, JSONArray found) {
        StringBuilder result = new StringBuilder();
        if (!explanation.isEmpty()) result.append(explanation).append("\n");
        result.append("검색 결과: ").append(found.length()).append("개");
        int limit = Math.min(found.length(), 30);
        for (int i = 0; i < limit; i++) {
            JSONObject row = found.optJSONObject(i);
            if (row != null) {
                result.append("\n• ").append(row.optString("name"))
                        .append(" = ").append(row.optString("value"))
                        .append(" [").append(row.optString("type")).append("]");
            }
        }
        if (found.length() > limit) result.append("\n나머지 ").append(found.length() - limit).append("개는 앱의 변수 목록에서 확인해 줘.");
        if (found.length() == 0) result.append("\n일치하는 변수가 없어. 게임이 최신 디버그 변수를 보냈는지 확인해 줘.");
        return result.toString();
    }

    private void append(String speaker, String text) {
        if (conversation == null) return;
        conversation.append("\n\n" + speaker + ": " + text);
        if (conversationScroll != null) {
            conversationScroll.post(() -> conversationScroll.fullScroll(View.FOCUS_DOWN));
        }
    }

    private void setStatus(String value) {
        if (connectionStatus != null) connectionStatus.setText(value);
    }

    private Button makeButton(String label, int color) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextColor(Color.WHITE);
        button.setTextSize(13);
        button.setBackground(rounded(color, 10));
        return button;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(-1, -2);
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private GradientDrawable circle(int color) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setStroke(dp(2), 0xFFB5D9FF);
        return drawable;
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    public void onDestroy() {
        worker.shutdownNow();
        if (debugServer != null) debugServer.stop();
        if (overlayAdded && root != null && windowManager != null) {
            try { windowManager.removeView(root); }
            catch (Exception ignored) { }
        }
        stopForeground(true);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
