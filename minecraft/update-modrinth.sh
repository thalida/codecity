#!/usr/bin/env bash
# Puts the mod from the last `just mc-pack` into a profile of the Modrinth app on this Mac.
# Leaves it alone while a game from the app is running, which keeps the file open.
set -euo pipefail
cd "$(dirname "$0")"
profile="${1:?which profile?}"
mods="$HOME/Library/Application Support/ModrinthApp/profiles/$profile/mods"
packs=(mod/build/modpack/codecity-*.mrpack)
[[ ${#packs[@]} == 1 ]] || { echo "Expected one pack, found: ${packs[*]}"; exit 1; }
name="$(basename "${packs[0]}" .mrpack).jar"
[[ -d "$mods" ]] || { echo "No profile called $profile"; exit 1; }
# Not grep -q: it stops reading early, and pipefail then takes a running game for none.
if ps ax -o command | grep "[M]odrinthApp/meta/java_versions" > /dev/null; then
  echo "GAME RUNNING, not swapped"
  exit 2
fi
new="$mods/$name.new"
unzip -p "${packs[0]}" "overrides/mods/$name" > "$new"
unzip -tq "$new"
chmod 600 "$new"
for old in "$mods"/codecity-*.jar; do [[ "$old" == "$mods/$name" || ! -e "$old" ]] || rm "$old"; done
mv "$new" "$mods/$name"
echo "$profile now has $(shasum "$mods/$name" | cut -c1-12)"
