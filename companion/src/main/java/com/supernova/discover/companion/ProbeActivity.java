// SPDX-License-Identifier: AGPL-3.0-only
package com.supernova.discover.companion;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public final class ProbeActivity extends Activity {
    private NativeOverlayProbe probe;
    private TextView state;
    private TextView device;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        probe = new NativeOverlayProbe(this);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(24 * getResources().getDisplayMetrics().density);
        content.setPadding(pad, pad, pad, pad);
        content.setFitsSystemWindows(true);
        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.addView(content);
        setContentView(scroll);

        TextView title = new TextView(this);
        title.setText(R.string.probe_title);
        title.setTextSize(24);
        content.addView(title);

        TextView description = new TextView(this);
        description.setText(R.string.probe_description);
        content.addView(description);

        device = new TextView(this);
        content.addView(device);
        state = new TextView(this);
        state.setText("Ready to test.");
        state.setTextIsSelectable(true);
        content.addView(state);

        Button start = new Button(this);
        start.setText(R.string.probe_button);
        start.setOnClickListener(v -> probe.start((status, message) ->
                state.setText("Status " + status + ": " + message)));
        content.addView(start, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Button stop = new Button(this);
        stop.setText(R.string.probe_cancel);
        stop.setOnClickListener(v -> {
            probe.stop();
            state.setText("Disconnected.");
        });
        content.addView(stop);
    }

    @Override protected void onResume() {
        super.onResume();
        device.setText("Android API: " + Build.VERSION.SDK_INT
                + "\nBuild type: " + Build.TYPE
                + "\nSystem app: " + ProbeStatus.isSystemApplication(getApplicationInfo().flags));
    }

    @Override protected void onStop() {
        probe.stop();
        state.setText("Disconnected.");
        super.onStop();
    }
}
