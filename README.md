# UnCrowned OS

**UnCrowned OS 15 Beta 1** is an unofficial **LineageOS 22.2 (Android 15)** build for the **Amazon Echo Show 8 (1st Gen, `crown`)**, built with permanent **SELinux Enforcing**, active kernel audit logging, private **release-keys** signing, and custom Echo Show 8 integrations.

> [!WARNING]
> **Flashing custom firmware carries a risk of bricking your device.** Only install this on an unlocked Amazon Echo Show 8 (1st Gen, `crown`) with TWRP recovery installed, and always back up your existing `boot`, `system`, and `data` partitions before flashing.

---

## Current Release — UnCrowned OS 15 Beta 1

Download the release assets from the **[Releases](https://github.com/anthonykour/UnCrowned-OS/releases)** page.

| Field | Value |
|---|---|
| **Display ID** | `UnCrowned OS 15 Beta 1` |
| **LineageOS Version** | `22.2-20261224-UNOFFICIAL-Beta1-crown` |
| **Android Version** | Android 15 (`BP1A.250505.005`) |
| **Build Tags / Signing** | `release-keys` (private 9-key RSA set) |
| **SELinux** | `Enforcing` (cold boot, `audit=1` + `NETLINK_AUDIT` active) |
| **Lineage Trust Alerts** | `0` (SELinux and public-key checks both pass) |
| **Storage Encryption** | `unsupported` (unencrypted, suited for stationary Echo Show 8) |

---

## What's Included in Beta 1

- **Android 15 / LineageOS 22.2** tailored for `crown` (MT8163)
- **Permanent SELinux Enforcing** with working kernel audit (`kernel/audit.c` initialized, `audit=1` on cmdline) and custom policies for Bluetooth, Camera, Audio, Graphics/GED, DRM, Thermal, Health, Power, Sensors, TrustZone/RPMB, and vendor init services
- **Working Hardware:** Wi-Fi, Bluetooth, Camera (via `patchelf` shim — no `LD_PRELOAD` stripped under enforcing), Audio, Display/Mali GED, Thermal HAL, Touch
- **Custom UnCrowned Branding:** Updated `UnCrowned OS 15 Beta 1` display ID and `15 · Beta 1` About Tablet header
- **Built-in Extras:**
  - **CrownWeather** & Always-On Display (AOD) customizations with brightness slider and weather integration
  - **UnCrowned Smart Controls (`CrownRoom 0.28.0`)** — merged with the Quick Settings **Lights** tile (`org.uncrowned.room/.LightsTile`), no separate shortcut APK needed
- **Private `release-keys` Signing:** Eliminates the Lineage Trust public-key boot warning

---

## Release Assets & SHA-256 Checksums

- `boot.img` — `8,914,944` bytes  
  `4df8c23633b2bcf236c7d7b58c247cdbf85f9679a88d13c3a06cc45ab06a402a`
- `system.img` (Android sparse image) — `1,778,881,080` bytes  
  `30b795b6ae7b0b7830bb3993d5684fb681e5ff3aafefe6ffa5e9f4ea64072f2c`
- Expanded `system.raw.img` (after `simg2img`) — `3,253,731,328` bytes  
  `324bea93154ae08430d758dd7d4cc37b650b317db6d117fc873340ca56d94330`
- `SHA256SUMS` — checksum manifest for `sha256sum -c SHA256SUMS`

---

## Installation Instructions (TWRP Stream-Flash)

Because the Echo Show 8 has limited internal storage, streaming the images directly from your PC to the block devices in TWRP avoids writing large temporary copies to `/data`.

### 1. Verify downloads
```bash
sha256sum -c SHA256SUMS
```

### 2. Convert sparse `system.img` to raw ext4
Requires `simg2img` (part of `android-tools` / `android-sdk-libsparse-utils`):
```bash
simg2img system.img system.raw.img
sha256sum system.raw.img
# Expect: 324bea93154ae08430d758dd7d4cc37b650b317db6d117fc873340ca56d94330
```

### 3. Boot into TWRP recovery
```bash
adb reboot recovery
adb wait-for-recovery
```

### 4. Back up (recommended) and unmount `/system`
```bash
adb shell 'umount /system /system_root 2>/dev/null || true'
```

### 5. Stream-flash `boot.img` and `system.raw.img`
```bash
# Flash boot image
cat boot.img | adb shell -T 'cat > /dev/block/platform/soc/11230000.mmc/by-name/boot && sync'

# Flash system image directly to system partition
cat system.raw.img | adb shell -T 'cat > /dev/block/platform/soc/11230000.mmc/by-name/system && sync && blockdev --flushbufs /dev/block/platform/soc/11230000.mmc/by-name/system'
```

### 6. Verify read-back SHA-256
```bash
adb shell 'head -c 8914944 /dev/block/platform/soc/11230000.mmc/by-name/boot | sha256sum'
# Expect: 4df8c23633b2bcf236c7d7b58c247cdbf85f9679a88d13c3a06cc45ab06a402a

adb shell 'sha256sum /dev/block/platform/soc/11230000.mmc/by-name/system'
# Expect: 324bea93154ae08430d758dd7d4cc37b650b317db6d117fc873340ca56d94330
```

### 7. Wipe data (first install / switching signing keys)
> [!IMPORTANT]
> If you are coming from FireOS, a `test-keys` Alpha build, or any other ROM signed with different keys, you **must** wipe `/data` and `/cache` (preserving `/data/media` if desired).
```bash
adb shell 'twrp wipe data'
adb shell 'twrp wipe cache'
```
If updating from an earlier `UnCrowned OS 15 Beta 1` release signed with the same keys, only wipe `/cache` (`twrp wipe cache`).

### 8. Reboot
```bash
adb reboot
```

---

## Credits & Disclaimer

- Built on **LineageOS 22.2** and the **`amazon-oss`** MT8163 / `crown` base trees.
- UnCrowned OS is an independent hobby/community project and is not affiliated with Amazon, Google, or the LineageOS Project.
- Private ROM signing keys are intentionally **not** published in this repository.
