package com.hisn.app;
import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.*;
import android.content.Intent;
import android.net.Uri;

public class Guard extends AccessibilityService {
    private long last;
    private static final String[] BLOCKED = {"porn", "xnxx", "xvideos", "xhamster", "redtube",
        "youporn", "onlyfans", "chaturbate", "hentai", "brazzers", "xxx", "سكس", "اباحي", "إباحي"};

    // كل تطبيق يقدر يفتح رابط ويب يعتبر متصفح
    private boolean isBrowser(String p) {
        Intent web = new Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com"))
            .addCategory(Intent.CATEGORY_BROWSABLE);
        for (android.content.pm.ResolveInfo r : getPackageManager().queryIntentActivities(web, 0x20000))
            if (r.activityInfo.packageName.equals(p)) return true;
        return false;
    }

    // يفحص شريط العنوان فقط
    private boolean badAddress(AccessibilityNodeInfo n, int depth) {
        if (n == null || depth > 25) return false;
        String id = n.getViewIdResourceName();
        if (id != null && n.getText() != null
                && (id.contains("url") || id.contains("location_bar") || id.contains("address"))) {
            String text = n.getText().toString().toLowerCase(java.util.Locale.ROOT);
            for (String word : BLOCKED) if (text.contains(word)) return true;
        }
        for (int i = 0; i < n.getChildCount(); i++)
            if (badAddress(n.getChild(i), depth + 1)) return true;
        return false;
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e.getPackageName() == null) return;
        String p = e.getPackageName().toString();
        if (isBrowser(p) && badAddress(getRootInActiveWindow(), 0)) {
            if (System.currentTimeMillis() - last < 1500) return;
            last = System.currentTimeMillis();
            performGlobalAction(GLOBAL_ACTION_BACK);
            android.widget.Toast.makeText(this, "الموقع محظور", android.widget.Toast.LENGTH_LONG).show();
            if (Lock.active(this) && Lock.dpm(this).isAdminActive(Lock.admin(this))) Lock.dpm(this).lockNow();
            return;
        }
        if (!Lock.active(this)) return;
        boolean danger = p.equals("com.android.vpndialogs");
        if (p.equals("com.android.settings") || p.contains("packageinstaller") || p.equals("com.android.vending")) {
            AccessibilityNodeInfo root = getRootInActiveWindow();
            if (root == null) return;
            danger = has(root, "عمك");
            if (p.equals("com.android.settings"))
                danger = danger || has(root, "VPN") || has(root, "DNS");
        }
        if (!danger || System.currentTimeMillis() - last < 1500) return;
        last = System.currentTimeMillis();
        performGlobalAction(GLOBAL_ACTION_HOME);
        if (Lock.dpm(this).isAdminActive(Lock.admin(this))) Lock.dpm(this).lockNow();
    }

    private boolean has(AccessibilityNodeInfo n, String text) {
        return !n.findAccessibilityNodeInfosByText(text).isEmpty();
    }

    @Override public void onInterrupt() {}
}
