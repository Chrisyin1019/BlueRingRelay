// SPDX-License-Identifier: GPL-3.0-only
package local.bluering.relay;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.nfc.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public final class Home extends Activity {
    static Home visible;
    LinearLayout body;
    TextView status;
    CrossProfileApps cp;
    NfcAdapter nfc;
    boolean listening;
    int dp(int n) {
        return Math.round(getResources().getDisplayMetrics().density * n);
    }
    TextView line(String s, int sz, int color, int top) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sz);
        t.setTextColor(color);
        t.setLineSpacing(dp(3), 1);
        t.setPadding(0, dp(top), 0, 0);
        body.addView(t);
        return t;
    }
    void button(String label, View.OnClickListener cb) {
        TextView v = line(label, 16, Color.WHITE, 0);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(10), dp(16), dp(10), dp(16));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xff095bb5);
        bg.setCornerRadius(dp(18));
        v.setBackground(bg);
        ((LinearLayout.LayoutParams)v.getLayoutParams()).topMargin = dp(20);
        v.setOnClickListener(cb);
    }
    final Runnable tick = new Runnable() {
        public void run() {
            status.setText(Route.result);
            status.postDelayed(this, 500);
        }
    };
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setDecorFitsSystemWindows(false);
        cp = getSystemService(CrossProfileApps.class);
        nfc = NfcAdapter.getDefaultAdapter(this);
    }
    @Override protected void onResume() {
        super.onResume();
        visible = this;
        ScrollView page = new ScrollView(this);
        page.setBackgroundColor(0xfff0f6fc);
        // Keep the scroll viewport clear of system icons, even while scrolling.
        page.setClipToPadding(true);
        page.setOnApplyWindowInsetsListener((view, insets) -> {
            Insets safe = insets.getInsets(WindowInsets.Type.systemBars()
                                          | WindowInsets.Type.displayCutout());
            view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            return insets;
        });
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(26), dp(22), dp(26), dp(24));
        page.addView(body);
        setContentView(page);
        page.requestApplyInsets();
        boolean work = Route.work(this), here = Route.installed(this), cross = cp.canInteractAcrossProfiles();
        boolean grant = getSystemService(NotificationManager.class).isNotificationListenerAccessGranted(
                            new ComponentName(this, Listen.class));
        ImageView icon = new ImageView(this);
        icon.setImageDrawable(getApplicationInfo().loadIcon(getPackageManager()));
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        body.addView(icon, dp(62), dp(62));
        line((work ? "工作設定檔" : "個人設定檔") + "    /    0.3.1", 15, 0xff0067a6, 18);
        line("藍環轉發", 32, 0xff102d4b, 8).setTypeface(Typeface.DEFAULT_BOLD);
        status = line("", 19, 0xff0656a0, 24);

        Route.result = Listen.connected ? "通知已連線，等待藍環" : "等待連線";
        if (here) {
            line("在此畫面碰藍環，可直接把連結交給本設定檔的支付寶。離開畫面即停止前景讀卡。",
                 16, 0xff334e68, 18);

            if (nfc != null && nfc.isEnabled()) {
                try {
                    nfc.enableReaderMode(this, tag -> {
                        android.nfc.tech.Ndef reader = android.nfc.tech.Ndef.get(tag);
                        NdefMessage m = reader == null ? null : reader.getCachedNdefMessage();

                        if (m == null || m.getRecords().length == 0 || m.getRecords()[0].toUri() == null) return;
                        String url = m.getRecords()[0].toUri().toString();
                        runOnUiThread(() -> {
                            if (!listening) return;
                            if (Link.valid(url)) {
                                try {
                                    nfc.ignore(tag, 1200, null, null);
                                } catch (RuntimeException ignored) {}
                            }
                            Route.forward(this, url, false);
                        });
                    }, NfcAdapter.FLAG_READER_NFC_A | NfcAdapter.FLAG_READER_NFC_B, null);
                    listening = true;
                    Route.result = "前景讀卡已啟動";
                } catch (RuntimeException e) {
                    Route.note("前景讀卡無法啟動");
                }
            } else {
                Route.result = "請先開啟 NFC";
            }
        } else if (!work) {
            line(cross ? "工作設定檔已連接" :
                 "支付寶在工作設定檔。需要在工作設定檔安裝本工具並允許互通，才能從個人設定檔轉發。",
                 16, 0xff334e68, 18);

            if (!cross) {
                line("在 Shelter 工作分頁點選藍環轉發，勾選 Allow Cross-Profile Interaction，再連接工作設定檔。",
                     15, 0xff334e68, 15);
            }

            if (!cross && cp.canRequestInteractAcrossProfiles()) {
                button("連接工作設定檔", v -> {
                    try {
                        startActivity(cp.createRequestInteractAcrossProfilesIntent());
                    } catch (RuntimeException e) {
                        Route.note("管理政策不允許連接");
                    }
                });
            }
        }

        if (work && !here) {
            line("工作設定檔內未找到支付寶。請先確認安裝狀態。", 16, 0xff334e68, 18);
        }

        if (!work) {
            line(grant ? "通知存取已允許" : "通知存取未開啟", 16, 0xff334e68, 23);
            button("管理通知存取權", v -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        }

        line("支援一般藍環與商家碰一下連結。商家入口為實驗功能，請在支付寶核對商家、金額及優惠。",
             14, 0xff54697b, 22);
        line(work ? "此畫面不需要通知存取權。" :
             "通知存取權涵蓋其他通知，本工具只處理系統 NFC 的指定連結，不連網或保存連結。",
             14, 0xff54697b, 12);
        tick.run();
    }
    @Override protected void onPause() {
        visible = null;
        status.removeCallbacks(tick);

        if (listening) {
            listening = false;
            nfc.disableReaderMode(this);
        }

        super.onPause();
    }
}
