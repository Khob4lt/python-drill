package com.khob4lt.claudeusage;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.DateFormat;
import java.util.Date;

/** Écran principal : les 2 cercles, bouton rafraîchir, connexion. */
public class MainActivity extends Activity {
    private ImageView ring5h, ringWeek;
    private TextView status;
    private EditText keyField;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.parseColor("#141413"));
        int pad = dp(20);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(pad, pad * 2, pad, pad);
        col.setBackgroundColor(Color.parseColor("#141413"));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        ring5h = box(); ringWeek = box();
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        lp.setMargins(dp(6), 0, dp(6), 0);
        row.addView(ring5h, lp);
        row.addView(ringWeek, new LinearLayout.LayoutParams(lp));
        col.addView(row);

        status = new TextView(this);
        status.setTextColor(Color.parseColor("#A8A39B"));
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, dp(14), 0, dp(14));
        col.addView(status);

        Button refresh = button("Rafraîchir");
        refresh.setOnClickListener(v -> refresh());
        col.addView(refresh);

        Button login = button("Se connecter à claude.ai");
        login.setOnClickListener(v -> startActivityForResult(new Intent(this, LoginActivity.class), 1));
        col.addView(login);

        TextView hint = new TextView(this);
        hint.setText("\nOu colle ta clé de session (cookie « sessionKey » de claude.ai) :");
        hint.setTextColor(Color.parseColor("#A8A39B"));
        col.addView(hint);
        keyField = new EditText(this);
        keyField.setHint("sk-ant-sid01-…");
        keyField.setTextColor(Color.WHITE);
        keyField.setHintTextColor(Color.parseColor("#6B6760"));
        keyField.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        col.addView(keyField);
        Button save = button("Enregistrer la clé");
        save.setOnClickListener(v -> {
            String k = keyField.getText().toString().trim();
            if (k.startsWith("sessionKey=")) k = k.substring(11);
            Store.saveSession(this, k, "");
            keyField.setText("");
            refresh();
        });
        col.addView(save);

        TextView help = new TextView(this);
        help.setText("\nWidget : appui long sur l'écran d'accueil → Widgets → Claude Usage. "
                + "Toucher le widget le met à jour (sinon toutes les 30 min).");
        help.setTextColor(Color.parseColor("#6B6760"));
        col.addView(help);

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Color.parseColor("#141413"));
        sv.addView(col);
        setContentView(sv);
        show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!Store.sessionKey(this).isEmpty()) refresh();
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res == RESULT_OK) refresh();
    }

    private void refresh() {
        status.setText("Mise à jour…");
        new Thread(() -> {
            String err = null;
            try { UsageApi.refresh(this); } catch (Exception e) { err = e.getMessage(); Store.saveError(this, err); }
            final String fe = err;
            runOnUiThread(() -> { show(); if (fe != null) status.setText(fe); });
            UsageWidget.render(getApplicationContext());
        }).start();
    }

    private void show() {
        Usage u = Store.usage(this);
        ring5h.setImageBitmap(Ring.draw("5 heures", u.fiveHour, u.fiveReset, 500));
        ringWeek.setImageBitmap(Ring.draw("Hebdo", u.week, u.weekReset, 500));
        if (Store.sessionKey(this).isEmpty()) status.setText("Pas encore connecté.");
        else if (!Store.lastError(this).isEmpty()) status.setText(Store.lastError(this));
        else if (u.fetchedAt > 0) status.setText("Mis à jour à "
                + DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date(u.fetchedAt)));
    }

    private ImageView box() {
        ImageView v = new ImageView(this);
        v.setAdjustViewBounds(true);
        v.setBackgroundResource(R.drawable.widget_bg);
        v.setPadding(dp(10), dp(10), dp(10), dp(10));
        return v;
    }

    private Button button(String s) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        return b;
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
