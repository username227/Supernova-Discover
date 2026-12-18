package com.supernova.discover.companion;
oneway interface IDiscoverOverlayCallback {
    void onState(boolean ready, String message);
    void onScroll(float progress);
}
