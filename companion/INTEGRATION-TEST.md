# Alpha4 launcher integration test

This integration branch builds two APKs signed with the same persistent key.
The companion retains the alpha3 diagnostic screen and original probe API.
Its new LauncherOverlayService accepts a narrowly scoped launcher window
and callback, checks the caller's signature and single launcher package on
each transaction, and cleans up the callback on death or window detachment.
It never exports the Google service Binder. The launcher checks the
companion signature and callback UID. No root commands or network permissions
are added to this implementation.

Install the matching companion as an update to the verified systemized alpha3.
Install the launcher APK (com.supernova.launcher.debug) alongside upstream
Supernova (com.supernova.launcher). Do not uninstall upstream Supernova.
Select the debug launcher as Home for testing. Restore a copy of your native
Supernova backup if desired; the two launchers have separate data and
widget hosts. Widget rebinding may be needed.

In Feed settings, enable the feed and Use Google Discover. Turn the switch off
to switch back to Supernova cards. The first-page pull and left-edge gesture
use the existing gesture classification; alpha4 opens Google's native
overlay at the end of a committed swipe, rather than following the finger.
The OPEN_FEED action also works. Test open/close, background, Home and Back,
and switching back to native cards. An unready companion reports a message
when opening is attempted. Capture logs with:
    
    adb logcat -v threadtime -s DiscoverProbe:D SupernovaDiscover:D

The window token now belongs to the authenticated launcher, not the companion
Activity. Whether Google accepts that cross-process token is an on-device
test, not established by the alpha3 diagnostic. No change to Google or Nova
is needed. The companion diagnostic icon remains in this alpha; remove it
only after testing. Do not use this build as a stable release.
