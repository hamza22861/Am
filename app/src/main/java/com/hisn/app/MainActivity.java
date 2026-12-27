package com.hisn.app;
import android.app.*;
import android.app.admin.DevicePolicyManager;
import android.content.Intent;
import android.media.*;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.*;
import android.widget.Toast;

public class MainActivity extends Activity {
    MediaPlayer player;
    final String[] surahs = {"067", "036", "018", "055"};
    int index = 0;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        WebView w = new WebView(this);
        w.getSettings().setJavaScriptEnabled(true);
        w.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                stopAudio();
                try { startActivity(new Intent(Intent.ACTION_VIEW, r.getUrl())); } catch (Exception e) {}
                return true;
            }
        });
        w.addJavascriptInterface(new Bridge(), "Am");
        w.loadUrl("file:///android_asset/index.html");
        setContentView(w);
    }

    class Bridge {
        @JavascriptInterface public void admin() {
            startActivity(new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, Lock.admin(MainActivity.this)));
        }
        @JavascriptInterface public void access() {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        }
        @JavascriptInterface public double until() { return Lock.until(MainActivity.this); }
        @JavascriptInterface public double since() { return Lock.prefs(MainActivity.this).getLong("since", 0); }
        @JavascriptInterface public void test() { runOnUiThread(() -> lock(120000L)); }
        @JavascriptInterface public void start(int days) {
            runOnUiThread(() -> { play(); lock(Math.max(1, Math.min(30, days)) * 86400000L); });
        }
        @JavascriptInterface public void stop() { runOnUiThread(MainActivity.this::stopAudio); }
    }

    boolean ready() {
        String on = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return Lock.dpm(this).isAdminActive(Lock.admin(this)) && on != null && on.contains(getPackageName() + "/");
    }

    void lock(long ms) {
        if (!ready()) { Toast.makeText(this, "فعل الإذنين أولا", Toast.LENGTH_LONG).show(); return; }
        if (!Lock.active(this)) Lock.prefs(this).edit().putLong("since", System.currentTimeMillis()).commit();
        new Thread(() -> Lock.start(this, ms, false)).start();
    }

    void play() {
        stopAudio();
        player = new MediaPlayer();
        try {
            player.setDataSource("https://server8.mp3quran.net/afs/" + surahs[index] + ".mp3");
            player.setOnPreparedListener(MediaPlayer::start);
            player.setOnCompletionListener(m -> { index = (index + 1) % surahs.length; play(); });
            player.setOnErrorListener((m, w, e) -> {
                Toast.makeText(this, "تعذر تشغيل القرآن، تأكد من الإنترنت", Toast.LENGTH_LONG).show();
                return true;
            });
            player.prepareAsync();
        } catch (Exception e) {
            Toast.makeText(this, "تعذر تشغيل القرآن", Toast.LENGTH_LONG).show();
        }
    }

    void stopAudio() { if (player != null) { player.release(); player = null; } }

    @Override protected void onDestroy() { stopAudio(); super.onDestroy(); }
}
