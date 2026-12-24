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
    private static final String CHANNEL = "gemini_floating_assistant";

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final JSONArray history = new JSONArray();

    private WindowManager windowManager;
    private WindowManager.LayoutParams windowParams;
    private LinearLayout root;
    private LinearLayout panel;
    private TextView bubble;
    private TextView conversation;
    private TextView connectionStatus;
    private EditText messageInput;
    private Button sendButton;
    private ScrollView conversationScroll;
    private boolean overlayAdded;
    private boolean panelOpen;
    private boolean sending;

    @Override
    public void onCreate() {
        super.onCreate();
        startForeground(21, buildNotification());
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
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
                    CHANNEL, "Gemini 플로팅 비서", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("화면 위 Gemini 채팅 아이콘을 유지합니다.");
            manager.createNotificationChannel(channel);
        }
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL)
                : new Notification.Builder(this);
        return builder
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Gemini 비서 실행 중")
                .setContentText("화면 위 AI 아이콘을 누르면 채팅할 수 있어요.")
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

        bubble = new TextView(this);
        bubble.setText("AI");
        bubble.setTextColor(Color.WHITE);
        bubble.setTextSize(17);
        bubble.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        bubble.setGravity(Gravity.CENTER);
        bubble.setBackground(circle(0xFF2878C8));
        LinearLayout.LayoutParams bubbleLp = new LinearLayout.LayoutParams(dp(54), dp(54));
        bubbleLp.gravity = Gravity.RIGHT;
        root.addView(bubble, bubbleLp);

        bubble.setOnTouchListener(new View.OnTouchListener() {
            private float downRawX;
            private float downRawY;
            private int startX;
            private int startY;
            private boolean moved;

            @Override
            public boolean onTouch(View view, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        downRawX = event.getRawX();
                        downRawY = event.getRawY();
                        startX = windowParams.x;
                        startY = windowParams.y;
                        moved = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = event.getRawX() - downRawX;
                        float dy = event.getRawY() - downRawY;
                        if (Math.abs(dx) > dp(5) || Math.abs(dy) > dp(5)) moved = true;
                        if (moved) {
                            windowParams.x = Math.max(0, startX - (int) dx);
                            windowParams.y = Math.max(0, startY + (int) dy);
                            try {
                                windowManager.updateViewLayout(root, windowParams);
                            } catch (Exception ignored) { }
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
        LinearLayout.LayoutParams panelLp = new LinearLayout.LayoutParams(dp(300), -2);
        panelLp.topMargin = dp(8);
        panelLp.gravity = Gravity.RIGHT;
        root.addView(panel, panelLp);
        panel.setVisibility(View.GONE);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        panel.addView(header, matchWrap());

        TextView heading = new TextView(this);
        heading.setText("Gemini 비서");
        heading.setTextColor(Color.WHITE);
        heading.setTextSize(15);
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
        connectionStatus.setText("메시지를 보내면 Gemini 연결을 확인해요.");
        connectionStatus.setTextColor(0xFF9CB1CC);
        connectionStatus.setTextSize(10);
        LinearLayout.LayoutParams statusLp = matchWrap();
        statusLp.topMargin = dp(4);
        panel.addView(connectionStatus, statusLp);

        conversationScroll = new ScrollView(this);
        conversationScroll.setFillViewport(false);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(-1, dp(210));
        scrollLp.topMargin = dp(8);
        panel.addView(conversationScroll, scrollLp);

        conversation = new TextView(this);
        conversation.setText("안녕! 무엇을 도와줄까?");
        conversation.setTextColor(0xFFE5EBF5);
        conversation.setTextSize(12);
        conversation.setPadding(dp(8), dp(8), dp(8), dp(8));
        conversationScroll.addView(conversation,
                new ScrollView.LayoutParams(-1, -2));

        messageInput = new EditText(this);
        messageInput.setTextColor(Color.WHITE);
        messageInput.setHintTextColor(0xFF8491A9);
        messageInput.setHint("Gemini에게 메시지 입력");
        messageInput.setTextSize(13);
        messageInput.setMinLines(2);
        messageInput.setMaxLines(4);
        messageInput.setGravity(Gravity.TOP | Gravity.START);
        messageInput.setPadding(dp(9), dp(8), dp(9), dp(8));
        messageInput.setBackground(rounded(0xFF101827, 10));
        LinearLayout.LayoutParams inputLp = matchWrap();
        inputLp.topMargin = dp(8);
        panel.addView(messageInput, inputLp);

        sendButton = makeButton("보내기", 0xFF2477B8);
        LinearLayout.LayoutParams sendLp = matchWrap();
        sendLp.topMargin = dp(7);
        panel.addView(sendButton, sendLp);
        sendButton.setOnClickListener(v -> sendMessage());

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
        windowParams.width = dp(316);
        windowParams.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
        try {
            windowManager.updateViewLayout(root, windowParams);
        } catch (Exception ignored) { }
        setStatus("Gemini 채팅 준비 완료");
    }

    private void closePanel() {
        panelOpen = false;
        if (panel != null) panel.setVisibility(View.GONE);
        if (windowParams != null && overlayAdded) {
            windowParams.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;
            windowParams.width = -2;
            try {
                windowManager.updateViewLayout(root, windowParams);
            } catch (Exception ignored) { }
        }
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (messageInput != null) imm.hideSoftInputFromWindow(messageInput.getWindowToken(), 0);
        } catch (Exception ignored) { }
    }

    private void sendMessage() {
        if (sending) return;
        String text = messageInput.getText().toString().trim();
        if (text.isEmpty()) return;

        String key = getSharedPreferences(PREFS, MODE_PRIVATE)
                .getString("gemini_api_key", "");
        if (key.isEmpty()) {
            append("시스템", "먼저 앱에서 Gemini API 키를 저장해 줘.");
            return;
        }

        final JSONArray requestContents;
        try {
            synchronized (history) {
                requestContents = new JSONArray(history.toString());
            }
            requestContents.put(new JSONObject()
                    .put("role", "user")
                    .put("parts", new JSONArray()
                            .put(new JSONObject().put("text", text))));
        } catch (Exception e) {
            append("시스템", "메시지를 준비하지 못했어.");
            return;
        }

        messageInput.setText("");
        append("나", text);
        sending = true;
        sendButton.setEnabled(false);
        setStatus("Gemini 연결 중 · 모델 자동 전환 확인");

        worker.execute(() -> {
            try {
                String answer = GeminiClient.generate(key, requestContents);
                synchronized (history) {
                    history.put(new JSONObject()
                            .put("role", "user")
                            .put("parts", new JSONArray()
                                    .put(new JSONObject().put("text", text))));
                    history.put(new JSONObject()
                            .put("role", "model")
                            .put("parts", new JSONArray()
                                    .put(new JSONObject().put("text", answer))));
                    while (history.length() > 20) {
                        history.remove(0);
                    }
                }
                main.post(() -> {
                    append("Gemini", answer);
                    setStatus("연결 성공");
                    sending = false;
                    sendButton.setEnabled(true);
                });
            } catch (Exception e) {
                String error = e.getMessage() == null ? "Gemini 요청에 실패했어." : e.getMessage();
                main.post(() -> {
                    append("시스템", error);
                    setStatus("Gemini 연결 실패");
                    sending = false;
                    sendButton.setEnabled(true);
                });
            }
        });
    }

    private void append(String speaker, String text) {
        if (conversation == null) return;
        conversation.append("\n\n" + speaker + ": " + text);
        if (conversationScroll != null) {
            conversationScroll.post(() -> conversationScroll.fullScroll(View.FOCUS_DOWN));
        }
    }

    private void setStatus(String text) {
        if (connectionStatus != null) connectionStatus.setText(text);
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
        if (overlayAdded && root != null && windowManager != null) {
            try {
                windowManager.removeView(root);
            } catch (Exception ignored) { }
        }
        stopForeground(true);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
