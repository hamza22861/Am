package com.hisn.app;
import android.app.*;
import android.media.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.text.DateFormat;
import java.util.Date;

public class MainActivity extends Activity {
    TextView status;
    final android.os.Handler clock = new android.os.Handler();
    final Runnable tick = new Runnable() {
        @Override public void run() { show(); clock.postDelayed(this, 1000); }
    };
    MediaPlayer player;
    final String[] surahs = {"067", "036", "018", "055"};
    int index = 0;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        l.setPadding(48, 96, 48, 48);
        l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        status = new TextView(this);
        status.setTextSize(18);
        status.setGravity(Gravity.CENTER);

        TextView label = new TextView(this);
        label.setText("مدة القفل بالأيام");
        NumberPicker days = new NumberPicker(this);
        days.setMinValue(1); days.setMaxValue(30);
        CheckBox noInstall = new CheckBox(this);
        noInstall.setText("امنع تثبيت تطبيقات جديدة");

        Button weak = new Button(this);
        weak.setText("لحظة ضعف");
        weak.setTextSize(28);
        weak.setOnClickListener(v -> {
            play();
            lock(days.getValue() * 86400000L, noInstall.isChecked());
        });
        Button test = new Button(this);
        test.setText("تجربة لمدة دقيقتين");
        test.setOnClickListener(v -> lock(120000L, noInstall.isChecked()));
        Button stop = new Button(this);
        stop.setText("إيقاف الصوت");
        stop.setOnClickListener(v -> stopAudio());

        Button admin = new Button(this);
        admin.setText("1) إذن قفل الشاشة");
        admin.setOnClickListener(v -> startActivity(
            new android.content.Intent(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                .putExtra(android.app.admin.DevicePolicyManager.EXTRA_DEVICE_ADMIN, Lock.admin(this))));
        Button access = new Button(this);
        access.setText("2) إذن الحارس (إمكانية الوصول)");
        access.setOnClickListener(v -> startActivity(
            new android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        for (View v : new View[]{status, admin, access, label, days, noInstall, weak, test, stop}) l.addView(v);
        ScrollView s = new ScrollView(this);
        s.addView(l);
        setContentView(s);
    }

    @Override protected void onResume() { super.onResume(); run(() -> Lock.refresh(this)); clock.post(tick); }
    @Override protected void onPause() { clock.removeCallbacks(tick); super.onPause(); }

    void lock(long ms, boolean noInstall) {
        if (!ready()) {
            status.setText("فعل الإذنين أولا");
            return;
        }
        run(() -> Lock.start(this, ms, noInstall));
    }

    boolean ready() {
        String on = android.provider.Settings.Secure.getString(getContentResolver(),
            android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return Lock.dpm(this).isAdminActive(Lock.admin(this))
            && on != null && on.contains(getPackageName() + "/");
    }

    void run(Runnable r) {
        new Thread(() -> { r.run(); runOnUiThread(this::show); }).start();
    }

    void show() {
        long left = (Lock.until(this) - System.currentTimeMillis()) / 1000;
        if (!ready()) status.setText("فعل الإذنين أولا");
        else if (left <= 0) status.setText("جاهز");
        else status.setText("باقي: " + left / 86400 + " يوم\n" + String.format(java.util.Locale.US,
            "%02d:%02d:%02d", left % 86400 / 3600, left % 3600 / 60, left % 60));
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
