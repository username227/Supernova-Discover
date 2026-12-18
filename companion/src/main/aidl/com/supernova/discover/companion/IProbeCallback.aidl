// SPDX-License-Identifier: AGPL-3.0-only
package com.supernova.discover.companion;

// Status only: no raw Google Binder is exposed.
oneway interface IProbeCallback {
    void onStatus(int status, String detail);
}
