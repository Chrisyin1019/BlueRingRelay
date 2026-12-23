// SPDX-License-Identifier: GPL-3.0-only
package local.bluering.relay;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.*;

final class Route {
    static final String PKG = "com.eg.android.AlipayGphone";
    static volatile String result = "等待藍環";
    static long last = -10000;
    static void note(String s) {
        result = s;
    }
    static boolean work(Context c) {
        return c.getSystemService(UserManager.class).isManagedProfile();
    }
    static boolean installed(Context c) {
        try {
            return c.getPackageManager().getApplicationInfo(PKG, 0).enabled;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }
    static boolean ready(Context c) {
        return !c.getSystemService(KeyguardManager.class).isDeviceLocked()
               && c.getSystemService(PowerManager.class).isInteractive();
    }
    static synchronized void forward(Context c, String link, boolean received) {
        if (!Link.valid(link)) {
            note("格式不符合藍環規則，未轉發");
            return;
        }

        if (!ready(c)) {
            note("手機已鎖定，未轉發");
            return;
        }

        long time = SystemClock.elapsedRealtime();

        if (time - last < 4000) {
            return;
        }

        last = time;

        try {
            if (installed(c)) {
                Intent i = new Intent(Intent.ACTION_VIEW,
                                      Uri.parse(Link.deep(link))).setPackage(PKG).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

                if (i.resolveActivity(c.getPackageManager()) == null) {
                    note("支付寶未提供對應入口");
                    return;
                }

                c.startActivity(i);
                note(link.startsWith(Link.POS_BASE) ? "已請求開啟商家碰一下" :
                     "已請求開啟支付寶掃碼入口");
                return;
            }

            CrossProfileApps cp = c.getSystemService(CrossProfileApps.class);

            if (!received && !work(c) && cp.canInteractAcrossProfiles()) {
                for (UserHandle u : cp.getTargetUserProfiles()) {
                    if (!cp.isManagedProfile(u)) {
                        continue;
                    }

                    Intent i = new Intent(c, Receive.class).putExtra("link", link).putExtra("at", time);
                    cp.startActivity(i, u, Home.visible);
                    note("已向工作設定檔送出請求");
                    return;
                }
            }

            note("已辨識藍環，無法連接工作設定檔");
        } catch (RuntimeException e) {
            note("系統拒絕轉發 · " + e.getClass().getSimpleName());
        }
    }
}
