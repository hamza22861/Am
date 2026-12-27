package com.hisn.web;
import android.app.Activity;
import android.content.Intent;
import android.app.AppOpsManager;
import android.net.Uri;
import android.provider.Settings;
import android.widget.Toast;
import android.os.Bundle;
import android.webkit.*;

public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        WebView w = new WebView(this);
        w.getSettings().setJavaScriptEnabled(true);
        w.getSettings().setDomStorageEnabled(true);
        // روابط القرآن تفتح خارج التطبيق
        w.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                try { startActivity(new Intent(Intent.ACTION_VIEW, r.getUrl())); } catch (Exception e) {}
                return true;
            }
        });
        w.addJavascriptInterface(new Bridge(), "Am");
        w.loadUrl("file:///android_asset/index.html");
        setContentView(w);
    }

    class Bridge {
        @JavascriptInterface public void overlay() {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName())));
        }
        @JavascriptInterface public void usage() {
            startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
        }
        @JavascriptInterface public void test() { runOnUiThread(() -> lock(120000L)); }
        @JavascriptInterface public void start(int days) {
            runOnUiThread(() -> lock(Math.max(1, Math.min(30, days)) * 86400000L));
        }
    }

    void lock(long ms) {
        boolean usage = getSystemService(AppOpsManager.class).checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), getPackageName())
            == AppOpsManager.MODE_ALLOWED;
        if (!Settings.canDrawOverlays(this) || !usage) {
            Toast.makeText(this, "فعل الإذنين أولا", Toast.LENGTH_LONG).show();
            return;
        }
        long end = Math.max(Watch.until(this), System.currentTimeMillis() + ms);
        getSharedPreferences("lock", 0).edit().putLong("until", end).commit();
        startForegroundService(new Intent(this, Watch.class));
        Toast.makeText(this, "الحارس شغال. اثبت", Toast.LENGTH_LONG).show();
    }
}
