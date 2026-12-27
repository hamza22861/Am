package com.hisn.app;
import android.app.*;
import android.app.admin.DevicePolicyManager;
import android.content.*;
import android.os.*;

class Lock {
    static final String DNS = "family.cloudflare-dns.com";
    static final String[] RULES = {
        UserManager.DISALLOW_CONFIG_VPN, UserManager.DISALLOW_CONFIG_PRIVATE_DNS,
        UserManager.DISALLOW_CONFIG_DATE_TIME, UserManager.DISALLOW_SAFE_BOOT,
        UserManager.DISALLOW_ADD_USER };

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("lock", 0); }
    static long until(Context c) { return prefs(c).getLong("until", 0); }
    static boolean active(Context c) { return until(c) > System.currentTimeMillis(); }
    static DevicePolicyManager dpm(Context c) { return c.getSystemService(DevicePolicyManager.class); }
    static ComponentName admin(Context c) { return new ComponentName(c, Admin.class); }
    static boolean owner(Context c) { return dpm(c).isDeviceOwnerApp(c.getPackageName()); }

    // يمدد القفل فقط، ما يقصره
    static void start(Context c, long millis, boolean noInstall) {
        long end = Math.max(until(c), System.currentTimeMillis() + millis);
        prefs(c).edit().putLong("until", end)
            .putBoolean("noInstall", noInstall || (active(c) && prefs(c).getBoolean("noInstall", false)))
            .commit();
        refresh(c);
    }

    // لازم تشتغل خارج الخيط الرئيسي
    static synchronized void refresh(Context c) {
        if (!owner(c)) return;
        DevicePolicyManager d = dpm(c);
        ComponentName a = admin(c);
        boolean on = active(c);
        for (String r : RULES) {
            if (on) d.addUserRestriction(a, r); else d.clearUserRestriction(a, r);
        }
        if (on && prefs(c).getBoolean("noInstall", false))
            d.addUserRestriction(a, UserManager.DISALLOW_INSTALL_APPS);
        else d.clearUserRestriction(a, UserManager.DISALLOW_INSTALL_APPS);
        d.setUninstallBlocked(a, c.getPackageName(), on);

        // يمنع كروم من تجاوز الفلتر بـ DNS خاص فيه
        Bundle chrome = new Bundle();
        if (on) chrome.putString("DnsOverHttpsMode", "off");
        d.setApplicationRestrictions(a, "com.android.chrome", chrome);

        try {
            if (on) {
                int res = d.setGlobalPrivateDnsModeSpecifiedHost(a, DNS);
                prefs(c).edit().putBoolean("dnsOk", res == DevicePolicyManager.PRIVATE_DNS_SET_NO_ERROR).commit();
            } else d.setGlobalPrivateDnsModeOpportunistic(a);
        } catch (Exception e) {
            prefs(c).edit().putBoolean("dnsOk", false).commit();
        }

        if (on) {
            PendingIntent p = PendingIntent.getBroadcast(c, 0, new Intent(c, Wake.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            c.getSystemService(AlarmManager.class)
                .setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, until(c) + 1000, p);
        }
    }
}
