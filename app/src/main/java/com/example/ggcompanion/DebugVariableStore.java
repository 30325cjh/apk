package com.example.ggcompanion;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** App-owned registry of variables explicitly published by a developer's own game. */
public final class DebugVariableStore {
    private static final String PREFS = "gemini_gg_preferences";
    private static final String VARIABLES = "owned_game_debug_variables";
    private static final String CANDIDATES = "owned_game_debug_candidates";
    private static final int MAX_VARIABLES = 2000;

    private DebugVariableStore() { }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static synchronized JSONArray getAll(Context context) {
        try {
            return new JSONArray(prefs(context).getString(VARIABLES, "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    public static synchronized void upsert(Context context, String name, String type, String value) throws Exception {
        if (name == null || name.trim().isEmpty()) throw new Exception("변수 이름을 입력해 줘.");
        if (name.length() > 100) throw new Exception("변수 이름은 100자 이내여야 해.");
        String normalizedType = normalizeType(type);
        validateValue(normalizedType, value);

        JSONArray old = getAll(context);
        JSONArray next = new JSONArray();
        boolean updated = false;
        for (int i = 0; i < old.length(); i++) {
            JSONObject row = old.optJSONObject(i);
            if (row == null) continue;
            if (row.optString("name").equals(name.trim())) {
                next.put(makeRow(name.trim(), normalizedType, value));
                updated = true;
            } else {
                next.put(row);
            }
        }
        if (!updated) {
            if (next.length() >= MAX_VARIABLES) throw new Exception("등록할 수 있는 변수는 최대 2,000개야.");
            next.put(makeRow(name.trim(), normalizedType, value));
        }
        prefs(context).edit().putString(VARIABLES, next.toString()).apply();
    }

    public static synchronized void replaceAll(Context context, JSONArray incoming) throws Exception {
        if (incoming == null) throw new Exception("variables 배열이 없어.");
        if (incoming.length() > MAX_VARIABLES) throw new Exception("한 번에 최대 2,000개 변수만 보낼 수 있어.");
        JSONArray clean = new JSONArray();
        Set<String> names = new HashSet<>();
        for (int i = 0; i < incoming.length(); i++) {
            JSONObject row = incoming.optJSONObject(i);
            if (row == null) continue;
            String name = row.optString("name", "").trim();
            String type = normalizeType(row.optString("type", "text"));
            String value = row.optString("value", "");
            if (name.isEmpty() || name.length() > 100) continue;
            validateValue(type, value);
            if (!names.add(name)) continue;
            clean.put(makeRow(name, type, value));
        }
        prefs(context).edit().putString(VARIABLES, clean.toString()).apply();
    }

    public static synchronized void addDemoData(Context context) throws Exception {
        JSONArray demo = new JSONArray()
                .put(makeRow("player.coins", "number", "1250"))
                .put(makeRow("player.level", "number", "12"))
                .put(makeRow("player.health", "number", "100"))
                .put(makeRow("player.experience", "number", "4250"))
                .put(makeRow("settings.music_volume", "number", "0.8"))
                .put(makeRow("player.nickname", "text", "Aris"))
                .put(makeRow("player.is_quest_complete", "boolean", "false"));
        prefs(context).edit().putString(VARIABLES, demo.toString()).apply();
        clearCandidates(context);
    }

    public static synchronized void remove(Context context, String name) {
        JSONArray old = getAll(context);
        JSONArray next = new JSONArray();
        for (int i = 0; i < old.length(); i++) {
            JSONObject row = old.optJSONObject(i);
            if (row != null && !row.optString("name").equals(name)) next.put(row);
        }
        prefs(context).edit().putString(VARIABLES, next.toString()).apply();
        clearCandidates(context);
    }

    public static synchronized void clearCandidates(Context context) {
        prefs(context).edit().remove(CANDIDATES).apply();
    }

    public static synchronized JSONArray query(Context context, JSONObject criteria) throws Exception {
        String action = criteria.optString("action", "SEARCH").toUpperCase(Locale.ROOT);
        String nameContains = criteria.optString("nameContains", "").trim().toLowerCase(Locale.ROOT);
        String operator = criteria.optString("operator", "ANY").toUpperCase(Locale.ROOT);
        String target = criteria.optString("value", "").trim();
        Set<String> allowed = null;

        if ("NARROW".equals(action)) {
            String old = prefs(context).getString(CANDIDATES, "");
            if (!old.isEmpty()) {
                JSONArray previous = new JSONArray(old);
                allowed = new HashSet<>();
                for (int i = 0; i < previous.length(); i++) allowed.add(previous.optString(i));
            }
        }

        JSONArray all = getAll(context);
        JSONArray matches = new JSONArray();
        JSONArray names = new JSONArray();
        for (int i = 0; i < all.length(); i++) {
            JSONObject row = all.optJSONObject(i);
            if (row == null) continue;
            String name = row.optString("name", "");
            if (allowed != null && !allowed.contains(name)) continue;
            if (!nameContains.isEmpty()
                    && !name.toLowerCase(Locale.ROOT).contains(nameContains)) continue;
            String value = row.optString("value", "");
            if (!matchesValue(operator, value, target)) continue;
            matches.put(row);
            names.put(name);
        }
        prefs(context).edit().putString(CANDIDATES, names.toString()).apply();
        return matches;
    }

    private static boolean matchesValue(String operator, String actual, String target) {
        if ("ANY".equals(operator)) return true;
        if ("CONTAINS".equals(operator)) {
            return actual.toLowerCase(Locale.ROOT).contains(target.toLowerCase(Locale.ROOT));
        }
        if ("EQ".equals(operator)) {
            try { return Double.compare(Double.parseDouble(actual), Double.parseDouble(target)) == 0; }
            catch (Exception ignored) { return actual.equalsIgnoreCase(target); }
        }
        try {
            double a = Double.parseDouble(actual);
            double b = Double.parseDouble(target);
            switch (operator) {
                case "GT": return a > b;
                case "GTE": return a >= b;
                case "LT": return a < b;
                case "LTE": return a <= b;
                default: return true;
            }
        } catch (Exception ignored) {
            return false;
        }
    }

    private static JSONObject makeRow(String name, String type, String value) throws Exception {
        return new JSONObject().put("name", name).put("type", type).put("value", value);
    }

    private static String normalizeType(String type) throws Exception {
        String value = type == null ? "text" : type.trim().toLowerCase(Locale.ROOT);
        if (!value.equals("number") && !value.equals("text") && !value.equals("boolean")) {
            throw new Exception("자료형은 number, text, boolean 중 하나여야 해.");
        }
        return value;
    }

    private static void validateValue(String type, String value) throws Exception {
        if (value == null) throw new Exception("변수 값이 비어 있어.");
        if (value.length() > 500) throw new Exception("변수 값은 500자 이내여야 해.");
        if ("number".equals(type)) {
            try { Double.parseDouble(value); }
            catch (Exception e) { throw new Exception("number 값에는 숫자를 입력해 줘."); }
        } else if ("boolean".equals(type)
                && !("true".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value))) {
            throw new Exception("boolean 값은 true 또는 false여야 해.");
        }
    }
}
