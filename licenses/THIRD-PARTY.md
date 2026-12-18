# Discover companion source attribution

The project is a fork of Supernova under the repository's AGPL-3.0 license.
New companion and integration implementation code is marked AGPL-3.0-only.

## Lawnchair

Source reference: [Lawnchair at e470c4159eaf9ed5aadaee74ae2356e8ef4aef83](https://github.com/LawnchairLauncher/lawnchair/tree/e470c4159eaf9ed5aadaee74ae2356e8ef4aef83).

Copyright (c) 2005-2008, The Android Open Source Project
Copyright (c) 2024, Lawnchair

Apache License 2.0; see [Lawnchair-Apache-2.0.txt](Lawnchair-Apache-2.0.txt).
The two Google launcherclient AIDL interfaces in the companion are a reduced
interoperability subset of the referenced declarations, with explicit
transaction IDs and an explicit Bundle import. Alpha6 also adds the three existing Google scroll transaction declarations (IDs 0–2). Names, types and wire ordering
are preserved where required for compatibility. The session implementation
uses the protocol and lifecycle behavior as reference, rather than importing
Lawnchair's Java implementation. See companion/README.md for file-level links.

Lawnchair V1, standalone Lawnfeed and AIDL Bridge were reviewed as references;
their implementation code, APKs and other assets are not distributed here.
No Google or Nova binary is redistributed.

## Magisk

Module layout follows [Magisk's developer guide](https://github.com/topjohnwu/Magisk/blob/master/docs/guides.md).
No Magisk installer source or binary is bundled; installation is through the
user's own Magisk app.
