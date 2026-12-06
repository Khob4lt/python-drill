package com.khob4lt.claudeusage;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Dessine une case : titre, cercle qui se remplit selon le % utilisé, % restant et heure de reset. */
public class Ring {
    static final int ORANGE = Color.parseColor("#D97757");
    static final int AMBER = Color.parseColor("#E0A23B");
    static final int RED = Color.parseColor("#E5534B");
    static final int TRACK = Color.parseColor("#3A3836");

    public static Bitmap draw(String title, double used, long reset, int size) {
        int w = size, h = (int) (size * 1.25f);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
        t.setTextAlign(Paint.Align.CENTER);

        // Titre
        t.setColor(Color.parseColor("#C9C5BE"));
        t.setTextSize(size * 0.10f);
        t.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        c.drawText(title, w / 2f, size * 0.11f, t);

        // Cercle
        float stroke = size * 0.085f;
        float top = size * 0.18f, d = size * 0.78f;
        RectF r = new RectF((w - d) / 2f, top, (w + d) / 2f, top + d);
        Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(stroke);
        ring.setStrokeCap(Paint.Cap.ROUND);
        ring.setColor(TRACK);
        c.drawArc(r, 0, 360, false, ring);
        boolean known = used >= 0;
        double u = Math.max(0, Math.min(100, used));
        if (known && u > 0) {
            ring.setColor(u >= 90 ? RED : u >= 70 ? AMBER : ORANGE);
            c.drawArc(r, -90, (float) (u * 3.6), false, ring);
        }

        // Texte au centre : % restant
        float cx = w / 2f, cy = top + d / 2f;
        t.setColor(Color.WHITE);
        t.setTextSize(size * 0.20f);
        c.drawText(known ? Math.round(100 - u) + "%" : "–", cx, cy + size * 0.03f, t);
        t.setTypeface(Typeface.DEFAULT);
        t.setTextSize(size * 0.075f);
        t.setColor(Color.parseColor("#A8A39B"));
        c.drawText("restant", cx, cy + size * 0.13f, t);

        // Reset
        t.setTextSize(size * 0.085f);
        t.setColor(Color.parseColor("#C9C5BE"));
        c.drawText(resetText(reset), w / 2f, h - size * 0.04f, t);
        return bmp;
    }

    static String resetText(long reset) {
        if (reset <= 0) return " ";
        long ms = reset - System.currentTimeMillis();
        if (ms <= 0) return "Réinitialisé";
        long min = ms / 60000;
        if (min < 60) return "Reset dans " + min + " min";
        if (min < 24 * 60) return "Reset dans " + (min / 60) + " h " + String.format(Locale.FRANCE, "%02d", min % 60);
        return "Reset " + new SimpleDateFormat("EEE HH:mm", Locale.FRANCE).format(new Date(reset));
    }
}
