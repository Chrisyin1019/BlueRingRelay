// SPDX-License-Identifier: GPL-3.0-only
package local.bluering.relay;

import android.app.Activity;
import android.os.*;

public final class Receive extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        long dt = SystemClock.elapsedRealtime() - getIntent().getLongExtra("at", -10000);

        if (b == null && dt >= 0 && dt < 5000 && Route.work(this)) {
            Route.forward(this, getIntent().getStringExtra("link"), true);
        }

        finish();
    }
}
