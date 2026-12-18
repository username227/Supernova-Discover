package com.supernova.discover.companion;
import android.view.WindowManager.LayoutParams;
import android.content.res.Configuration;
import com.supernova.discover.companion.IDiscoverOverlayCallback;

interface IDiscoverOverlay {
    int getProtocolVersion();
    void attach(in LayoutParams params, in Configuration configuration, in IDiscoverOverlayCallback owner);
    void setActivityState(in IDiscoverOverlayCallback owner, int state);
    void open(in IDiscoverOverlayCallback owner);
    void close(in IDiscoverOverlayCallback owner);
    void detach(in IDiscoverOverlayCallback owner, boolean changingConfigurations);
    // Protocol 2: appended methods preserve protocol-1 transaction IDs.
    void startScroll(in IDiscoverOverlayCallback owner);
    void updateScroll(in IDiscoverOverlayCallback owner, float progress);
    void finishScroll(in IDiscoverOverlayCallback owner, boolean open);
}
