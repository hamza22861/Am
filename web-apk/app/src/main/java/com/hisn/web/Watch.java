package com.hisn.web;
import android.app.*;
import android.app.usage.*;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public class Watch extends Service {
    static long until(Context c) { return c.getSharedPreferences("lock", 0).getLong("until", 0); }
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Set<String> blocked = new HashSet<>();
    private View overlay;
    private String current = "";
    private long since;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            long now = System.currentTimeMillis();
            if (now >= until(Watch.this)) { hide(); stopSelf(); return; }
            UsageEvents events = getSystemService(UsageStatsManager.class).queryEvents(since, now);
            UsageEvents.Event e = new UsageEvents.Event();
            while (events.hasNextEvent()) {
                events.getNextEvent(e);
                if (e.getEventType() == UsageEvents.Event.ACTIVITY_RESUMED) current = e.getPackageName();
            }
            since = now - 2000;
            String p = current.toLowerCase(Locale.ROOT);
            if (blocked.contains(current) || p.contains("snaptube") || p.contains("vidmate")) showBlock();
            else hide();
            handler.postDelayed(this, 700);
        }
    };

    @Override public int onStartCommand(Intent i, int flags, int id) {
        NotificationManager n = getSystemService(NotificationManager.class);
        n.createNotificationChannel(new NotificationChannel("watch", "الحارس", NotificationManager.IMPORTANCE_LOW));
        startForeground(1, new Notification.Builder(this, "watch")
            .setSmallIcon(R.drawable.icon).setContentTitle("عمك: الحارس شغال").build());
        blocked.clear();
        Intent web = new Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com"))
            .addCategory(Intent.CATEGORY_BROWSABLE);
        for (ResolveInfo r : getPackageManager().queryIntentActivities(web, 0x20000))
            blocked.add(r.activityInfo.packageName);
        blocked.remove(getPackageName());
        since = System.currentTimeMillis() - 10000;
        handler.removeCallbacks(tick);
        handler.post(tick);
        return START_STICKY;
    }

    private void showBlock() {
        if (overlay != null) return;
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        l.setBackgroundColor(Color.rgb(7, 17, 14));
        TextView t = new TextView(this);
        t.setText("أنت في لحظة ضعف\\nاثبت");
        t.setTextSize(34);
        t.setTextColor(Color.rgb(230, 196, 118));
        t.setGravity(Gravity.CENTER);
        Button b = new Button(this);
        b.setText("رجوع");
        b.setOnClickListener(v -> {
            current = "";
            hide();
            startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        });
        l.addView(t);
        l.addView(b);
        try {
            getSystemService(WindowManager.class).addView(l, new WindowManager.LayoutParams(-1, -1,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, 0, PixelFormat.OPAQUE));
            overlay = l;
        } catch (Exception ignored) {}
    }

    private void hide() {
        if (overlay != null) getSystemService(WindowManager.class).removeView(overlay);
        overlay = null;
    }

    @Override public void onDestroy() { handler.removeCallbacks(tick); hide(); super.onDestroy(); }
    @Override public IBinder onBind(Intent i) { return null; }
}
