package com.example.ggcompanion;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Localhost-only bridge for explicit debug values published by the developer's own game. */
public final class DebugBridgeServer {
    public static final int PORT = 18790;

    private final Context context;
    private volatile boolean running;
    private ServerSocket serverSocket;
    private Thread thread;

    public DebugBridgeServer(Context context) {
        this.context = context.getApplicationContext();
    }

    public synchronized void start() {
        if (running) return;
        running = true;
        thread = new Thread(this::serve, "OwnGameDebugBridge");
        thread.start();
    }

    public synchronized void stop() {
        running = false;
        try {
            if (serverSocket != null) serverSocket.close();
        } catch (Exception ignored) { }
        serverSocket = null;
    }

    private void serve() {
        try (ServerSocket server = new ServerSocket()) {
            serverSocket = server;
            server.setReuseAddress(true);
            server.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), PORT));
            while (running) {
                try {
                    Socket client = server.accept();
                    client.setSoTimeout(5000);
                    handle(client);
                } catch (Exception ignored) { }
            }
        } catch (Exception ignored) {
            // The overlay remains usable with manually registered variables if the port is busy.
        } finally {
            running = false;
            serverSocket = null;
        }
    }

    private void handle(Socket client) {
        try (Socket socket = client;
             InputStream in = socket.getInputStream();
             OutputStream out = socket.getOutputStream()) {
            String requestLine = readLine(in);
            if (requestLine == null) return;
            String[] request = requestLine.split(" ");
            if (request.length < 2) {
                respond(out, 400, "{\"error\":\"bad request\"}");
                return;
            }

            Map<String, String> headers = new HashMap<>();
            String line;
            while ((line = readLine(in)) != null && !line.isEmpty()) {
                int colon = line.indexOf(':');
                if (colon > 0) {
                    headers.put(line.substring(0, colon).trim().toLowerCase(Locale.ROOT),
                            line.substring(colon + 1).trim());
                }
            }

            if ("GET".equalsIgnoreCase(request[0]) && "/health".equals(request[1])) {
                respond(out, 200, new JSONObject()
                        .put("ok", true)
                        .put("variableCount", DebugVariableStore.getAll(context).length())
                        .toString());
                return;
            }

            if (!"POST".equalsIgnoreCase(request[0]) || !"/variables".equals(request[1])) {
                respond(out, 404, "{\"error\":\"not found\"}");
                return;
            }

            String expected = context.getSharedPreferences("gemini_gg_preferences", Context.MODE_PRIVATE)
                    .getString("debug_bridge_token", "");
            String supplied = headers.get("x-debug-key");
            if (expected.isEmpty() || !expected.equals(supplied)) {
                respond(out, 403, "{\"error\":\"invalid debug key\"}");
                return;
            }

            int length;
            try {
                length = Integer.parseInt(headers.getOrDefault("content-length", "0"));
            } catch (Exception e) {
                length = 0;
            }
            if (length <= 0 || length > 262144) {
                respond(out, 413, "{\"error\":\"body must be 1..262144 bytes\"}");
                return;
            }

            byte[] body = readBytes(in, length);
            JSONObject payload = new JSONObject(new String(body, StandardCharsets.UTF_8));
            JSONArray variables = payload.optJSONArray("variables");
            if (variables == null) {
                respond(out, 400, "{\"error\":\"missing variables array\"}");
                return;
            }
            DebugVariableStore.replaceAll(context, variables);
            respond(out, 200, new JSONObject()
                    .put("ok", true)
                    .put("accepted", DebugVariableStore.getAll(context).length())
                    .toString());
        } catch (Exception ignored) {
            // Ignore malformed clients; do not terminate the server loop.
        }
    }

    private static String readLine(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int previous = -1;
        while (true) {
            int value = in.read();
            if (value < 0) return out.size() == 0 ? null
                    : new String(out.toByteArray(), StandardCharsets.US_ASCII);
            if (previous == '\r' && value == '\n') {
                byte[] bytes = out.toByteArray();
                int length = Math.max(0, bytes.length - 1);
                return new String(bytes, 0, length, StandardCharsets.US_ASCII);
            }
            out.write(value);
            previous = value;
            if (out.size() > 8192) throw new Exception("header too large");
        }
    }

    private static byte[] readBytes(InputStream in, int expected) throws Exception {
        byte[] body = new byte[expected];
        int offset = 0;
        while (offset < expected) {
            int count = in.read(body, offset, expected - offset);
            if (count < 0) throw new Exception("incomplete body");
            offset += count;
        }
        return body;
    }

    private static void respond(OutputStream out, int code, String body) throws Exception {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        String phrase = code == 200 ? "OK" : code == 403 ? "Forbidden"
                : code == 404 ? "Not Found" : code == 413 ? "Payload Too Large" : "Bad Request";
        String header = "HTTP/1.1 " + code + " " + phrase + "\r\n"
                + "Content-Type: application/json; charset=utf-8\r\n"
                + "Content-Length: " + bytes.length + "\r\n"
                + "Connection: close\r\n\r\n";
        out.write(header.getBytes(StandardCharsets.US_ASCII));
        out.write(bytes);
        out.flush();
    }
}
