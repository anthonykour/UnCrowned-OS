#!/bin/bash
set -euo pipefail
base=$(cd "$(dirname "$0")" && pwd)
zip=$(realpath "${1:?Pass the Beta 2 release zip from the root of a fresh synced checkout}")
[[ -f build/envsetup.sh && ! -e out && ! -e device/amazon/crown && -d vendor/amazon/crown ]]
echo "02016ebef83c8ef4074ca0008dd4e4774355107e3cb3da7d8dc56072a3a127cd  $zip" | sha256sum -c -
tmp=$(mktemp -d "$PWD/.crown.XXXXXXXX")
trap 'rm -rf -- "$tmp"' EXIT
unzip -p "$zip" system.raw.img.gz | gzip -dc > "$tmp/image"
echo "be8ba2f20004c886bb006f3845f0ea9a6c1a0ad8d295591aada8499c25efdb72  $tmp/image" | sha256sum -c -
shopt -s globstar
for patch in "$base"/patches/**/*.patch; do
    project=${patch#"$base/patches/"}
    git -C "${project%.patch}" apply --check "$patch"
done
for patch in "$base"/patches/**/*.patch; do
    project=${patch#"$base/patches/"}
    git -C "${project%.patch}" apply "$patch"
done
mkdir -p device/amazon
cp -a "$base/device/amazon/." device/amazon/
cp -a "$base/overlay/." .
png=packages/apps/Settings/res/drawable-nodpi/uncrowned_inscription.png
base64 -d "$png.b64" > "$png"
rm "$png.b64"
extract() {
    debugfs -R "cat /system/$1" "$tmp/image" > "$tmp/blob"
    test -s "$tmp/blob"
    cat "$tmp/blob" > "$2"
}
while read -r tree file; do
    extract "vendor/$file" "vendor/amazon/$tree/proprietary/vendor/$file"
done <<'FILES'
crown bin/nvram_daemon
crown etc/audio_device.xml
crown lib/hw/audio.primary_amazon.mt8163.so
mt8163-common bin/hw/camerahalserver
mt8163-common etc/init/fireos.hardware.amazonthermal@1.0-service.rc
mt8163-common lib/libfeatureiodrv.so
FILES
mkdir -p prebuilts/vndk/v28/arm64/arch-arm-armv8-a/shared/vndk-core
extract vendor/lib/libui-v28.so prebuilts/vndk/v28/arm64/arch-arm-armv8-a/shared/vndk-core/libui.so
extract product/app/CrownRoom/CrownRoom.apk packages/apps/UnCrownedSmartControls/CrownRoom.apk
sha256sum -c "$base/inputs.sha256"
