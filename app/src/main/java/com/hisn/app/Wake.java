package com.hisn.app;
import android.content.*;
public class Wake extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        final PendingResult r = goAsync();
        new Thread(() -> { try { Lock.refresh(c); } finally { r.finish(); } }).start();
    }
}
