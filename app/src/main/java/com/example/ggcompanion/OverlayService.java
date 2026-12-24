package com.example.ggcompanion;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;

public class OverlayService extends Service {
    public static final String ACTION_START = "com.example.ggcompanion.START";
    public static final String ACTION_STOP = "com.example.ggcompanion.STOP";
    private static final String PREFS = "gemini_gg_preferences";
    private static final String MODEL = "gemini-3.8-flash";
    private static final int PORT = 18787;
    private static final String CHANNEL = "gg_gemini_overlay";

    private final ExecutorService workers = Executors.newFixedThreadPool(2);
    private final ArrayDeque<String> commands = new ArrayDeque<>();
    private final Object queueLock = new Object();
    private final android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());

    private WindowManager windowManager;
    private WindowManager.LayoutParams windowParams;
    private LinearLayout root;
    private LinearLayout panel;
    private TextView bubble;
    private TextView conversation;
    private TextView connectionStatus;
    private EditText messageInput;
    private Button sendButton;
    private boolean overlayAdded = false;
    private boolean panelOpen = false;
    private ServerSocket bridgeSocket;
    private Thread bridgeThread;
    private volatile boolean bridgeRunning = false;
    private volatile long lastPollAt = 0L;
    private String latestScan = "아직 GameGuardian 검색 결과가 없습니다.";
    private JSONArray history = new JSONArray();

    @Override
    public void onCreate() {
        super.onCreate();
        startForeground(21, buildNotification());
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        createOverlay();
        startBridge();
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
                    CHANNEL, "GG Gemini 연결", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("GameGuardian과 Gemini 사이의 로컬 연결을 유지합니다.");
            manager.createNotificationChannel(channel);
        }
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL)
                : new Notification.Builder(this);
        return builder
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("GG Gemini Companion 실행 중")
                .setContentText("화면 위 Gemini 아이콘과 GameGuardian 연결을 유지하고 있어요.")
                .setOngoing(true)
                .build();
    }

    private void createOverlay() {
        if (overlayAdded || Build.VERSION.SDK_INT >= 23 &&
                !android.provider.Settings.canDrawOverlays(this)) return;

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
            private float downRawX, downRawY;
            private int startX, startY;
            private boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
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
                            try { windowManager.updateViewLayout(root, windowParams); } catch (Exception ignored) { }
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!moved) togglePanel();
                        return true;
                }
                return false;
            }
        });

        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(12), dp(12), dp(12), dp(12));
        panel.setBackground(rounded(0xF21A2436, 16));
        LinearLayout.LayoutParams panelLp = new LinearLayout.LayoutParams(dp(292), -2);
        panelLp.topMargin = dp(8);
        panelLp.gravity = Gravity.RIGHT;
        root.addView(panel, panelLp);
        panel.setVisibility(View.GONE);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        panel.addView(header, matchWrap());

        TextView heading = new TextView(this);
        heading.setText("Gemini × GameGuardian");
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
        connectionStatus.setText("GG 연결 확인 중 · 127.0.0.1:" + PORT);
        connectionStatus.setTextColor(0xFF9CB1CC);
        connectionStatus.setTextSize(10);
        LinearLayout.LayoutParams statusLp = matchWrap();
        statusLp.topMargin = dp(4);
        panel.addView(connectionStatus, statusLp);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(-1, dp(190));
        scrollLp.topMargin = dp(8);
        panel.addView(scroll, scrollLp);

        conversation = new TextView(this);
        conversation.setText("Gemini에게 게임 내 숫자 검색을 요청해 봐.\n예: 현재 코인 1250을 찾아줘.");
        conversation.setTextColor(0xFFE5EBF5);
        conversation.setTextSize(12);
        conversation.setPadding(dp(8), dp(8), dp(8), dp(8));
        scroll.addView(conversation, new ScrollView.LayoutParams(-1, -2));

        messageInput = new EditText(this);
        messageInput.setTextColor(Color.WHITE);
        messageInput.setHintTextColor(0xFF8491A9);
        messageInput.setHint("현재 게임에 표시된 숫자를 포함해 질문");
        messageInput.setTextSize(13);
        messageInput.setMinLines(2);
        messageInput.setMaxLines(4);
        messageInput.setGravity(Gravity.TOP | Gravity.START);
        messageInput.setPadding(dp(9), dp(8), dp(9), dp(8));
        messageInput.setBackground(rounded(0xFF101827, 10));
        LinearLayout.LayoutParams inputLp = matchWrap();
        inputLp.topMargin = dp(8);
        panel.addView(messageInput, inputLp);

        sendButton = makeButton("Gemini에게 물어보기", 0xFF2477B8);
        LinearLayout.LayoutParams sendLp = matchWrap();
        sendLp.topMargin = dp(7);
        panel.addView(sendButton, sendLp);
        sendButton.setOnClickListener(v -> sendMessage());

        TextView note = new TextView(this);
        note.setText("검색만 자동 실행 · 값 수정은 GameGuardian에서 직접");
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
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        windowParams.gravity = Gravity.TOP | Gravity.RIGHT;
        windowParams.x = dp(16);
        windowParams.y = dp(150);
        try {
            windowManager.addView(root, windowParams);
            overlayAdded = true;
        } catch (Exception e) {
            setStatus("화면 위 표시 권한 또는 WindowManager 연결을 확인해 주세요.");
        }
    }

    private void togglePanel() {
        if (panelOpen) closePanel();
        else {
            panelOpen = true;
            panel.setVisibility(View.VISIBLE);
            windowParams.flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN |
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL;
            windowParams.width = dp(308);
            windowParams.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
            try { windowManager.updateViewLayout(root, windowParams); } catch (Exception ignored) { }
            updateConnectionStatus();
        }
    }

    private void closePanel() {
        panelOpen = false;
        if (panel != null) panel.setVisibility(View.GONE);
        windowParams.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;
        windowParams.width = -2;
        try { windowManager.updateViewLayout(root, windowParams); } catch (Exception ignored) { }
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(messageInput.getWindowToken(), 0);
        } catch (Exception ignored) { }
    }

    private void sendMessage() {
        String text = messageInput.getText().toString().trim();
        if (text.isEmpty()) return;
        String key = getSharedPreferences(PREFS, MODE_PRIVATE).getString("gemini_api_key", "");
        if (key.isEmpty()) {
            append("시스템", "메인 앱에서 Gemini API 키를 먼저 저장해 줘.");
            return;
        }
        messageInput.setText("");
        append("나", text);
        sendButton.setEnabled(false);
        connectionStatus.setText("Gemini 분석 중...");
        String scanContext = latestScan;
        workers.execute(() -> {
            try {
                JSONObject plan = requestPlan(key, text, scanContext);
                String action = plan.optString("action", "ask").toLowerCase(Locale.ROOT);
                String message = plan.optString("message", "요청을 분석했어.");
                if ("search".equals(action) || "refine".equals(action)) {
                    String value = plan.optString("searchValue", "").trim();
                    String type = plan.optString("dataType", "AUTO").toUpperCase(Locale.ROOT);
                    String mode = "refine".equals(action) ? "REFINE" :
                            plan.optString("mode", "NEW").toUpperCase(Locale.ROOT);
                    if (!isSafeNumber(value) || !isType(type)) {
                        action = "ask";
                        message = "검색할 현재 숫자나 자료형이 정확하지 않아. 게임 화면에 표시된 현재 값을 숫자로 알려줘.";
                    } else {
                        String command = "SEARCH\t" + value + "\t" + type + "\t" +
                                ("REFINE".equals(mode) ? "REFINE" : "NEW");
                        synchronized (queueLock) { commands.addLast(command); }
                        String connection = System.currentTimeMillis() - lastPollAt < 7000
                                ? "GameGuardian 연결됨"
                                : "GameGuardian 스크립트 대기 중";
                        message += "\n\n검색 요청을 보냈어. " + connection +
                                "\n검색 결과가 GameGuardian에 표시되면 직접 수정할 항목을 골라 줘.";
                    }
                } else if ("stop".equals(action)) {
                    synchronized (queueLock) { commands.addLast("STOP"); }
                    message += "\nGameGuardian 연결 스크립트에 종료 요청을 보냈어.";
                }
                addHistory("user", text + "\n[최근 GG 상태] " + scanContext);
                addHistory("model", plan.toString());
                String finalAction = action;
                String finalMessage = message;
                main.post(() -> {
                    append("Gemini", finalMessage);
                    connectionStatus.setText(finalAction.equals("search") || finalAction.equals("refine")
                            ? "검색 명령 전송됨" : "대기 중");
                    sendButton.setEnabled(true);
                });
            } catch (Exception e) {
                main.post(() -> {
                    append("시스템", e.getMessage() == null ? "Gemini 요청에 실패했어." : e.getMessage());
                    connectionStatus.setText("Gemini 연결 실패");
                    sendButton.setEnabled(true);
                });
            }
        });
    }

    private JSONObject requestPlan(String key, String prompt, String scanContext) throws Exception {
        JSONArray contents;
        synchronized (history) {
            contents = new JSONArray(history.toString());
        }
        String contextPrompt = prompt + "\n\n[GameGuardian 최근 검색 상태]\n" + scanContext;
        contents.put(new JSONObject()
                .put("role", "user")
                .put("parts", new JSONArray().put(new JSONObject().put("text", contextPrompt))));

        JSONObject body = new JSONObject();
        body.put("systemInstruction", new JSONObject().put("parts",
                new JSONArray().put(new JSONObject().put("text", systemPrompt()))));
        body.put("contents", contents);
        body.put("generationConfig", new JSONObject()
                .put("responseMimeType", "application/json")
                .put("temperature", 0.2)
                .put("maxOutputTokens", 700));

        String responseText = null;
        int lastStatus = 0;
        String lastError = "";
        for (int attempt = 0; attempt < 4; attempt++) {
            HttpURLConnection connection = null;
            try {
                URL url = new URL("https://generativelanguage.googleapis.com/v1beta/models/" +
                        MODEL + ":generateContent");
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(20000);
                connection.setReadTimeout(60000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                connection.setRequestProperty("x-goog-api-key", key);
                try (OutputStream output = connection.getOutputStream()) {
                    output.write(body.toString().getBytes(StandardCharsets.UTF_8));
                }
                lastStatus = connection.getResponseCode();
                java.io.InputStream input = lastStatus >= 200 && lastStatus < 300
                        ? connection.getInputStream() : connection.getErrorStream();
                responseText = readAll(input);
                if (lastStatus >= 200 && lastStatus < 300) break;

                try {
                    JSONObject error = new JSONObject(responseText);
                    lastError = error.optJSONObject("error") == null
                            ? responseText
                            : error.getJSONObject("error").optString("message", responseText);
                } catch (Exception ignored) { lastError = responseText; }

                if (lastStatus != 429 && lastStatus != 500 && lastStatus != 502 && lastStatus != 503) {
                    throw new Exception("Gemini HTTP " + lastStatus + ": " + lastError);
                }
                if (attempt == 3) break;
                Thread.sleep(1000L << attempt);
            } finally {
                if (connection != null) connection.disconnect();
            }
        }

        if (lastStatus < 200 || lastStatus >= 300 || responseText == null) {
            if (lastStatus == 503) throw new Exception("Gemini 서버가 바빠서 4회 재시도했지만 응답하지 않았어 (503). 잠시 후 다시 시도해 줘.");
            if (lastStatus == 429) throw new Exception("Gemini 요청 한도에 걸렸어 (429). 사용량이나 API 키 설정을 확인해 줘.");
            throw new Exception("Gemini 요청 실패 (HTTP " + lastStatus + "): " + lastError);
        }

        JSONObject envelope = new JSONObject(responseText);
        JSONArray candidates = envelope.optJSONArray("candidates");
        if (candidates == null || candidates.length() == 0) throw new Exception("Gemini 응답이 비어 있어.");
        JSONArray parts = candidates.getJSONObject(0).getJSONObject("content").optJSONArray("parts");
        if (parts == null || parts.length() == 0) throw new Exception("Gemini 응답 내용이 비어 있어.");
        String text = parts.getJSONObject(0).optString("text", "").trim();
        int first = text.indexOf('{');
        int last = text.lastIndexOf('}');
        if (first < 0 || last <= first) throw new Exception("Gemini가 명령 형식의 응답을 주지 않았어.");
        return new JSONObject(text.substring(first, last + 1));
    }

    private String systemPrompt() {
        return "너는 GameGuardian과 연결된 오프라인 싱글플레이 게임용 숫자 검색 도우미다. " +
                "실제 메모리를 직접 읽었다고 말하지 마라. 메모리 검색은 GameGuardian 스크립트가 실행한다. " +
                "사용자가 숫자 검색을 요청했을 때 현재 게임 화면에 실제로 표시된 숫자가 대화에 명확히 포함되어 있으면 searchValue에 그 값을 넣어라. " +
                "목표값만 알려주고 현재값이 없으면 절대 추측하지 말고 현재 화면에 표시된 값을 물어라. " +
                "검색을 처음 시작할 때는 action=search, mode=NEW. 이미 검색 결과가 있고 사용자가 바뀐 현재 값을 알려주며 범위를 좁히려 하면 action=refine. " +
                "사용자가 GameGuardian 연결 종료를 요청하면 action=stop. 다른 경우에는 action=ask. " +
                "자료형을 알 수 없으면 AUTO를 사용하고, 사용자가 분명히 말한 경우만 DWORD, QWORD, FLOAT, DOUBLE, WORD, BYTE를 사용하라. " +
                "온라인 게임, 서버 값, 다른 사람에게 영향을 주는 작업은 거절하라. " +
                "값을 수정하라는 요청이어도 절대로 수정 명령을 반환하지 말고 검색만 요청하라. 사용자가 GameGuardian에서 직접 수정한다. " +
                "반드시 다음 JSON 키를 가진 객체 하나만 반환: " +
                "{\"action\":\"search|refine|ask|stop\",\"message\":\"한국어 안내\",\"searchValue\":\"숫자 또는 빈 문자열\",\"dataType\":\"AUTO|DWORD|QWORD|FLOAT|DOUBLE|WORD|BYTE\",\"mode\":\"NEW|REFINE\"}.";
    }

    private void addHistory(String role, String text) {
        synchronized (history) {
            try {
                if (history.length() > 10) history = new JSONArray();
                history.put(new JSONObject().put("role", role)
                        .put("parts", new JSONArray().put(new JSONObject().put("text", text))));
            } catch (JSONException ignored) { }
        }
    }

    private boolean isSafeNumber(String value) {
        return value != null && Pattern.matches("[-+]?(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)", value);
    }

    private boolean isType(String type) {
        return "AUTO".equals(type) || "DWORD".equals(type) || "QWORD".equals(type) ||
                "FLOAT".equals(type) || "DOUBLE".equals(type) ||
                "WORD".equals(type) || "BYTE".equals(type);
    }

    private void append(String who, String text) {
        if (conversation == null) return;
        String old = conversation.getText().toString();
        conversation.setText(old + "\n\n[" + who + "] " + text);
    }

    private void setStatus(String text) {
        main.post(() -> {
            if (connectionStatus != null) connectionStatus.setText(text);
        });
    }

    private void updateConnectionStatus() {
        if (connectionStatus == null) return;
        boolean connected = System.currentTimeMillis() - lastPollAt < 7000;
        connectionStatus.setText(connected ? "GameGuardian 연결됨" : "GG 스크립트 실행 대기 중");
    }

    private void startBridge() {
        bridgeRunning = true;
        bridgeThread = new Thread(() -> {
            try {
                bridgeSocket = new ServerSocket();
                bridgeSocket.setReuseAddress(true);
                bridgeSocket.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), PORT), 16);
                while (bridgeRunning) {
                    Socket client = bridgeSocket.accept();
                    workers.execute(() -> handleClient(client));
                }
            } catch (Exception e) {
                if (bridgeRunning) setStatus("로컬 GG 연결 서버 오류: " + e.getMessage());
            }
        }, "GG-Local-Bridge");
        bridgeThread.start();
    }

    private void handleClient(Socket socket) {
        try (Socket client = socket;
             BufferedReader reader = new BufferedReader(new InputStreamReader(
                     client.getInputStream(), StandardCharsets.UTF_8))) {
            String request = reader.readLine();
            if (request == null) return;
            String[] requestParts = request.split(" ");
            if (requestParts.length < 2) return;
            String method = requestParts[0];
            String path = requestParts[1];
            Map<String, String> headers = new HashMap<>();
            String line;
            while ((line = reader.readLine()) != null && !line.isEmpty()) {
                int colon = line.indexOf(':');
                if (colon > 0) headers.put(line.substring(0, colon).trim().toLowerCase(Locale.ROOT),
                        line.substring(colon + 1).trim());
            }
            String expected = getSharedPreferences(PREFS, MODE_PRIVATE).getString("bridge_token", "");
            String supplied = headers.get("x-gg-bridge-key");
            if (expected.isEmpty() || !expected.equals(supplied)) {
                writeResponse(client.getOutputStream(), 403, "DENIED");
                return;
            }

            if ("GET".equals(method) && "/next".equals(path)) {
                lastPollAt = System.currentTimeMillis();
                String command = "NONE";
                synchronized (queueLock) {
                    if (!commands.isEmpty()) command = commands.removeFirst();
                }
                writeResponse(client.getOutputStream(), 200, command);
                setStatus("GameGuardian 연결됨");
                return;
            }

            if ("POST".equals(method) && "/result".equals(path)) {
                int length = 0;
                try { length = Integer.parseInt(headers.getOrDefault("content-length", "0")); }
                catch (Exception ignored) { }
                char[] body = new char[Math.min(Math.max(length, 0), 4096)];
                int read = 0;
                while (read < body.length) {
                    int n = reader.read(body, read, body.length - read);
                    if (n < 0) break;
                    read += n;
                }
                String payload = new String(body, 0, read);
                parseResult(payload);
                writeResponse(client.getOutputStream(), 200, "OK");
                return;
            }

            writeResponse(client.getOutputStream(), 404, "NOT_FOUND");
        } catch (Exception ignored) { }
    }

    private void parseResult(String payload) {
        String[] parts = payload.split("\\t", 3);
        if (parts.length >= 2 && "RESULT".equals(parts[0])) {
            String count = parts[1];
            String samples = parts.length >= 3 ? parts[2] : "";
            latestScan = "GameGuardian 검색 결과: " + count + "개. 샘플 값: " +
                    (samples.isEmpty() ? "(없음)" : samples);
            main.post(() -> {
                append("GameGuardian", latestScan);
                if (connectionStatus != null) connectionStatus.setText("검색 결과 수신됨");
            });
        } else if (payload.startsWith("STOPPED")) {
            setStatus("GameGuardian 연결 스크립트가 종료됐어.");
        }
    }

    private void writeResponse(OutputStream output, int status, String body) throws Exception {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        String label = status == 200 ? "OK" : status == 403 ? "Forbidden" : "Not Found";
        String headers = "HTTP/1.1 " + status + " " + label + "\r\n" +
                "Content-Type: text/plain; charset=utf-8\r\n" +
                "Content-Length: " + bytes.length + "\r\n" +
                "Connection: close\r\n\r\n";
        output.write(headers.getBytes(StandardCharsets.US_ASCII));
        output.write(bytes);
        output.flush();
    }

    private String readAll(java.io.InputStream input) throws Exception {
        if (input == null) return "";
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int n;
        while ((n = input.read(buffer)) != -1) out.write(buffer, 0, n);
        return out.toString("UTF-8");
    }

    private Button makeButton(String label, int color) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setTextSize(13);
        b.setBackground(rounded(color, 10));
        return b;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(-1, -2);
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private GradientDrawable circle(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setShape(GradientDrawable.OVAL);
        d.setStroke(dp(2), 0xFFB5D9FF);
        return d;
    }

    private int dp(float value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    public void onDestroy() {
        bridgeRunning = false;
        try { if (bridgeSocket != null) bridgeSocket.close(); } catch (Exception ignored) { }
        workers.shutdownNow();
        if (overlayAdded && root != null) {
            try { windowManager.removeView(root); } catch (Exception ignored) { }
        }
        stopForeground(true);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
