package com.khob4lt.claudeusage;

import android.content.Context;
import android.content.SharedPreferences;

/** Stockage local : clé de session, organisation et dernières valeurs lues. */
public class Store {
    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences("claude_usage", Context.MODE_PRIVATE);
    }
    public static String sessionKey(Context c) { return p(c).getString("sessionKey", ""); }
    public static String orgId(Context c) { return p(c).getString("orgId", ""); }
    public static String lastError(Context c) { return p(c).getString("error", ""); }

    public static void saveSession(Context c, String key, String org) {
        p(c).edit().putString("sessionKey", key == null ? "" : key.trim())
                .putString("orgId", org == null ? "" : org.trim()).apply();
    }
    public static void saveOrg(Context c, String org) { p(c).edit().putString("orgId", org).apply(); }

    public static void saveUsage(Context c, Usage u) {
        p(c).edit().putFloat("f", (float) u.fiveHour).putLong("fr", u.fiveReset)
                .putFloat("w", (float) u.week).putLong("wr", u.weekReset)
                .putLong("at", u.fetchedAt).putString("error", "").apply();
    }
    public static void saveError(Context c, String e) { p(c).edit().putString("error", e).apply(); }

    public static Usage usage(Context c) {
        SharedPreferences s = p(c);
        Usage u = new Usage();
        u.fiveHour = s.getFloat("f", -1); u.fiveReset = s.getLong("fr", 0);
        u.week = s.getFloat("w", -1); u.weekReset = s.getLong("wr", 0);
        u.fetchedAt = s.getLong("at", 0);
        return u;
    }
}
