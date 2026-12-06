package com.khob4lt.claudeusage;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.OffsetDateTime;

/**
 * Lit les limites d'utilisation de claude.ai.
 * Attention : ces adresses ne sont pas une API publique documentée, elles peuvent changer.
 */
public class UsageApi {
    static final String UA = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 "
            + "(KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36";

    /** Récupère et enregistre l'utilisation. Lève une exception avec un message lisible en cas d'échec. */
    public static Usage refresh(Context c) throws Exception {
        String key = Store.sessionKey(c);
        if (key.isEmpty()) throw new Exception("Pas connecté : ouvre l'appli et connecte-toi.");
        String org = Store.orgId(c);
        if (org.isEmpty()) {
            org = findOrg(key);
            Store.saveOrg(c, org);
        }
        JSONObject j = new JSONObject(get("https://claude.ai/api/organizations/" + org + "/usage", key));
        Usage u = new Usage();
        JSONObject f = j.optJSONObject("five_hour");
        if (f != null) { u.fiveHour = f.optDouble("utilization", 0); u.fiveReset = time(f.optString("resets_at", "")); }
        JSONObject w = j.optJSONObject("seven_day");
        if (w != null) { u.week = w.optDouble("utilization", 0); u.weekReset = time(w.optString("resets_at", "")); }
        // Aucune session en cours = 0 % utilisé
        if (u.fiveHour < 0) u.fiveHour = 0;
        if (u.week < 0) u.week = 0;
        u.fetchedAt = System.currentTimeMillis();
        Store.saveUsage(c, u);
        return u;
    }

    private static String findOrg(String key) throws Exception {
        JSONArray orgs = new JSONArray(get("https://claude.ai/api/organizations", key));
        if (orgs.length() == 0) throw new Exception("Aucune organisation trouvée.");
        for (int i = 0; i < orgs.length(); i++) {
            JSONObject o = orgs.getJSONObject(i);
            JSONArray caps = o.optJSONArray("capabilities");
            if (caps != null && caps.toString().contains("\"chat\"")) return o.getString("uuid");
        }
        return orgs.getJSONObject(0).getString("uuid");
    }

    private static long time(String iso) {
        if (iso == null || iso.isEmpty() || iso.equals("null")) return 0;
        try { return OffsetDateTime.parse(iso).toInstant().toEpochMilli(); } catch (Exception e) { return 0; }
    }

    private static String get(String url, String key) throws Exception {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(15000);
        h.setReadTimeout(15000);
        h.setRequestProperty("Cookie", "sessionKey=" + key);
        h.setRequestProperty("User-Agent", UA);
        h.setRequestProperty("Accept", "application/json");
        h.setRequestProperty("Referer", "https://claude.ai/");
        int code = h.getResponseCode();
        InputStream in = code < 400 ? h.getInputStream() : h.getErrorStream();
        String body = read(in);
        h.disconnect();
        if (code == 401 || code == 403) {
            if (body.contains("cloudflare") || body.contains("Just a moment"))
                throw new Exception("Bloqué par Cloudflare (" + code + ").");
            throw new Exception("Session expirée (" + code + ") : reconnecte-toi.");
        }
        if (code >= 400) throw new Exception("Erreur serveur " + code);
        return body;
    }

    private static String read(InputStream in) throws Exception {
        if (in == null) return "";
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] b = new byte[8192];
        int n;
        while ((n = in.read(b)) > 0) out.write(b, 0, n);
        in.close();
        return out.toString("UTF-8");
    }
}
