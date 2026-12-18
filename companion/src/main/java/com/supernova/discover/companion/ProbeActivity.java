// SPDX-License-Identifier: AGPL-3.0-only
package com.supernova.discover.companion;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.util.Log;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public final class ProbeActivity extends Activity {
    private NativeOverlayProbe probe;
    private TextView state;
    private TextView device;
    private NativeOverlaySession session;
    private TextView overlayState;
    private TextView scrollState;
    private Button open;
    private Button close;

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
        start.setOnClickListener(v -> {
            if (probe.isBound() && session.retryAttachment()) {
                return;
            }
            session.disconnect(false);
            probe.start(new NativeOverlayProbe.Listener() {
                @Override public void onStatus(int status, String message) {
                    state.setText("Status " + status + ": " + message);
                    if (status != ProbeStatus.ACCEPTED) {
                        session.connectionLost();
                    }
                }

                @Override public void onConnected(IBinder binder, int apiVersion, int serviceUid) {
                    session.connect(binder, apiVersion, serviceUid);
                }
            }, true);
        });
        content.addView(start, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Button stop = new Button(this);
        stop.setText(R.string.probe_cancel);
        stop.setOnClickListener(v -> {
            session.disconnect(false);
            probe.stop();
            state.setText("Disconnected.");
        });
        content.addView(stop);

        overlayState = new TextView(this);
        overlayState.setText("No attached overlay.");
        overlayState.setTextIsSelectable(true);
        content.addView(overlayState);

        scrollState = new TextView(this);
        scrollState.setText("Overlay scroll: 0.0");
        content.addView(scrollState);

        open = new Button(this);
        open.setText(R.string.open_discover);
        open.setEnabled(false);
        open.setOnClickListener(v -> session.open());
        content.addView(open);

        close = new Button(this);
        close.setText(R.string.close_discover);
        close.setEnabled(false);
        close.setOnClickListener(v -> session.close());
        content.addView(close);

        session = new NativeOverlaySession(this, new NativeOverlaySession.Listener() {
            @Override public void onOverlayState(String message, boolean canOpen, boolean canClose) {
                overlayState.setText(message);
                open.setEnabled(canOpen);
                close.setEnabled(canClose);
            }

            @Override public void onScroll(float progress) {
                scrollState.setText("Overlay scroll: " + progress);
            }
        });
    }

    @Override public void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (session != null) session.onWindowAttached();
    }

    @Override public void onDetachedFromWindow() {
        if (session != null) session.onWindowDetached(isChangingConfigurations());
        super.onDetachedFromWindow();
    }

    @Override protected void onStart() {
        super.onStart();
        session.onStart();
    }

    @Override protected void onResume() {
        super.onResume();
        session.onResume();
        device.setText("Android API: " + Build.VERSION.SDK_INT
                + "\nBuild type: " + Build.TYPE
                + "\nSystem app: " + ProbeStatus.isSystemApplication(getApplicationInfo().flags));
    }

    @Override protected void onPause() {
        session.onPause();
        super.onPause();
    }

    @Override protected void onStop() {
        session.onStop();
        super.onStop();
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        Log.d("DiscoverProbe", "windowFocus=" + hasFocus);
    }

    @Override protected void onDestroy() {
        session.disconnect(isChangingConfigurations());
        probe.stop();
        super.onDestroy();
    }
}
