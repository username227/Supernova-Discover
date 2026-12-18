// SPDX-License-Identifier: AGPL-3.0-only
package com.supernova.discover.companion;

import com.supernova.discover.companion.IProbeCallback;

interface IDiscoverCompanion {
    int getProtocolVersion();
    void probe(IProbeCallback callback);
    void disconnect();
}
