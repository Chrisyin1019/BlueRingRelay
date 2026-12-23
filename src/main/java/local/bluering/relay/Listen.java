// SPDX-License-Identifier: GPL-3.0-only
package local.bluering.relay;

import android.app.Notification;
import android.os.Process;
import android.service.notification.*;

public final class Listen extends NotificationListenerService {
    static volatile boolean connected;
    @Override public void onListenerConnected() {
        connected = true;
        Route.note("通知已連線，等待藍環");
    }
    @Override public void onListenerDisconnected() {
        connected = false;
    }
    @Override public void onNotificationPosted(StatusBarNotification s) {
        if (s == null || !"com.android.nfc".equals(s.getPackageName()) || !Process.myUserHandle().equals(s.getUser())) {
            return;
        }

        Notification n = s.getNotification();

        if (!"nfc_weblink_channel".equals(n.getChannelId())
                || Math.abs(System.currentTimeMillis() - s.getPostTime()) > 5000) {
            return;
        }

        CharSequence text = n.extras.getCharSequence(Notification.EXTRA_TEXT);

        if (text == null) {
            Route.note("系統未提供 NFC 網址");
            return;
        }

        if (text.length() <= 1400) {
            Route.forward(this, text.toString(), false);
        }
    }
}
