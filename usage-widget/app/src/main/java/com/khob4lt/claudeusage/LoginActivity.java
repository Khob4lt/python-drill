package com.khob4lt.claudeusage;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.CookieManager;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

/** Page de connexion claude.ai dans l'appli ; récupère le cookie sessionKey une fois connecté. */
public class LoginActivity extends Activity {
    private WebView web;
    private boolean done = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        // User-Agent sans « wv » : sinon certaines connexions (Google) refusent les WebView.
        web.getSettings().setUserAgentString(UsageApi.UA);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView v, String url) { check(); }
        });
        setContentView(web);
        web.loadUrl("https://claude.ai/login");
    }

    private void check() {
        if (done) return;
        String cookies = CookieManager.getInstance().getCookie("https://claude.ai");
        if (cookies == null) return;
        String key = null, org = "";
        for (String part : cookies.split(";")) {
            String p = part.trim();
            if (p.startsWith("sessionKey=")) key = p.substring(11);
            else if (p.startsWith("lastActiveOrg=")) org = p.substring(14);
        }
        if (key != null && !key.isEmpty()) {
            done = true;
            Store.saveSession(this, key, org);
            Toast.makeText(this, "Connecté ✓", Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK);
            finish();
        }
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
}
