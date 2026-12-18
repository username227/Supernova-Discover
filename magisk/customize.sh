# SPDX-License-Identifier: AGPL-3.0-only
# Magisk sources this after extraction. Do not modify other modules.
ui_print "- Checking for an existing systemized companion"
for base in /data/adb/modules /data/adb/modules_update; do
  for mod in "$base"/*; do
    [ -d "$mod" ] || continue
    [ "${mod##*/}" = "supernova_discover_companion" ] && continue
    [ -f "$mod/remove" ] && continue
    [ -f "$mod/disable" ] && continue
    [ -d "$mod/system" ] || continue
    if find "$mod/system" -iname '*com.supernova.discover.companion*' -print | grep -q .; then
      abort "! Existing companion in $mod. Remove only that companion and its whitelist, then retry."
    fi
  done
done
apk="$MODPATH/system/app/SupernovaDiscoverCompanion/SupernovaDiscoverCompanion.apk"
[ -f "$apk" ] || abort "! Companion APK is missing."
set_perm_recursive "$MODPATH/system" 0 0 0755 0644
ui_print "- Reboot to activate the system app."
