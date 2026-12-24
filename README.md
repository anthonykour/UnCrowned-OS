<div align="center">

<img src="assets/uncrowned-banner.png" alt="UnCrowned OS" width="560" />

### **UnCrowned OS 15 · Beta 2**
**Unofficial LineageOS 22.2 (Android 15) for the Amazon Echo Show 8 (1st Gen, `crown`)**  
*Built by AnthonyKour*

<p>
  <a href="https://github.com/anthonykour/UnCrowned-OS/releases/tag/v15-beta2">
    <img src="https://img.shields.io/badge/Release-15%20Beta%202-d4a017?style=for-the-badge" alt="Release: 15 Beta 2" />
  </a>
  <img src="https://img.shields.io/badge/Android-15-1f4fd8?style=for-the-badge&logo=android&logoColor=white" alt="Android 15" />
  <img src="https://img.shields.io/badge/LineageOS-22.2-167c80?style=for-the-badge" alt="LineageOS 22.2" />
  <img src="https://img.shields.io/badge/Device-crown-2b2d42?style=for-the-badge" alt="Device: crown" />
  <img src="https://img.shields.io/badge/SELinux-Enforcing-1a7f37?style=for-the-badge" alt="SELinux Enforcing" />
  <img src="https://img.shields.io/badge/Signing-release--keys-1f4fd8?style=for-the-badge" alt="release-keys" />
</p>

**[Download Beta 2 (`v15-beta2`)](https://github.com/anthonykour/UnCrowned-OS/releases/tag/v15-beta2)** · **[Install Guide](#-flash-and-enjoy-twrp-zip)** · **[What's Included](#-whats-included-in-beta-2)** · **[Checksums](#-release-assets--sha-256-checksums)**

</div>

---

> [!WARNING]
> **Flashing custom firmware carries a risk of bricking your device.** Only install this on an unlocked **Amazon Echo Show 8 (1st Gen, `crown`)** with **TWRP recovery** already installed. Always back up your existing `boot`, `system`, and `data` partitions before flashing.
>
> Coming from stock FireOS? Unlock your bootloader and install TWRP first using [Rortiz2's guide on XDA Forums](https://xdaforums.com/t/unlock-root-twrp-unbrick-amazon-echo-show-8-1st-gen-2019-crown.4766687/).

---

## Release Overview

| Field | Value |
|---|---|
| **Display ID** | `UnCrowned OS 15 Beta 2` |
| **Release Date** | `2026-12-24` |
| **LineageOS Version** | `22.2-20261224-UNOFFICIAL-Beta2-crown` |
| **Android Version** | Android 15 (`BP1A.250505.005`) |
| **Build Tags / Signing** | `release-keys` (private 9-key RSA set) |
| **SELinux** | `Enforcing` (cold boot, `audit=1` + `NETLINK_AUDIT` active) |
| **Lineage Trust Alerts** | `0` (SELinux and public-key checks both pass) |
| **Storage Encryption** | `unsupported` (unencrypted, suited for stationary Echo Show 8) |

---

## Flash and Enjoy (TWRP Zip)

The easiest way to install **UnCrowned OS 15 Beta 2** is the single signed flashable zip:  
**`UnCrowned-OS-15-Beta2-crown.zip`** (`879 MB` — never overwrites TWRP recovery or `/data`, streams directly with zero `/data` temp files, and automatically verifies read-back SHA-256 for both `boot` and `system`).

### Option 1: `adb sideload` (Recommended)
1. Download **`UnCrowned-OS-15-Beta2-crown.zip`** (and optionally `SHA256SUMS`) from the **[Releases](https://github.com/anthonykour/UnCrowned-OS/releases/tag/v15-beta2)** page.
2. Boot your Echo Show 8 into **TWRP** and tap **Advanced → ADB Sideload → Swipe to Start Sideload** (or run `adb shell 'twrp sideload'`).
3. Flash it in one command:
   ```bash
   adb sideload UnCrowned-OS-15-Beta2-crown.zip
   ```
4. **Wipe:**
   - **Coming from FireOS or a `test-keys` Alpha build?** Perform **Wipe → Format Data** (or `twrp wipe data`) and **Wipe Cache**.
   - **Updating from UnCrowned OS 15 Beta 1 / Beta 2 (`release-keys`)?** Only **Wipe Cache** (`twrp wipe cache`).
5. Tap **Reboot System** and enjoy!

### Option 2: TWRP Install UI
1. Copy **`UnCrowned-OS-15-Beta2-crown.zip`** to USB OTG or internal storage (if space allows).
2. In TWRP, tap **Install**, select **`UnCrowned-OS-15-Beta2-crown.zip`**, and swipe to confirm.
3. Follow step 4 & 5 above (**Wipe Data + Cache** on first install / key change, **Cache only** on updates), then reboot.

---

## What's Included in Beta 2

- **Fixed in Beta 2:**
  - **Speaker Audio under SELinux `Enforcing`:** Replaced the generic MTK `/vendor/etc/audio_device.xml` with the Echo Show 8 RT5616 XML and patched `audio.primary_amazon.mt8163.so` to load `/vendor/etc/audio_device.xml`
  - **Camera Preview, Photo & Video on Clean `/data`:** Granted `hal_camera_default` read/write/create/setattr on `crown_nvram_data_file` and `crown_nvram_daemon` `setattr` on `crown_nvram_data_file` dirs so `/data/nvram/media/CAMERA_VERSION` initializes cleanly under Enforcing
  - **Eliminated 10 s `NvramDrv` Timeout:** Unified `nvram_daemon` and `libfeatureiodrv.so` on `vendor.nvram_init` (`vendor_crown_nvram_init_prop`)
- **Everything from Beta 1:**
  - **Android 15 / LineageOS 22.2** tuned for Amazon Echo Show 8 (`crown`, MT8163)
  - **Permanent SELinux `Enforcing`** with active kernel audit logging (`kernel/audit.c` initialized, `audit=1` on cmdline) and custom policies for Bluetooth, Camera, Audio, Graphics/GED, DRM, Thermal, Health, Power, Sensors, TrustZone/RPMB, and vendor init services
  - **Working Hardware:** Wi-Fi, Bluetooth, Camera (preview, photo & video), Audio, Display/Mali GED, Thermal HAL, Touch
  - **UnCrowned Identity & Sapphire Boot Animation:** Golden crown banner, `UnCrowned OS 15 Beta 2` display ID, and `15 · Beta 2` About Tablet header
  - **Built-in Extras:** **CrownWeather** & AOD customizations, and **UnCrowned Smart Controls (`CrownRoom 0.28.0`)** with the Quick Settings **Lights** tile
  - **Private `release-keys` Signing:** Eliminates the Lineage Trust public-key boot warning (**0** Trust boot alerts)

---

## Release Assets & SHA-256 Checksums

| File | Size | Purpose | SHA-256 |
|---|---:|---|---|
| **`UnCrowned-OS-15-Beta2-crown.zip`** | `921,471,434` bytes (`879 MB`) | **Recommended TWRP flashable zip** (flashes `boot` + `system`, preserves TWRP) | `02016ebef83c8ef4074ca0008dd4e4774355107e3cb3da7d8dc56072a3a127cd` |
| `boot.img` | `8,914,944` bytes | Standalone boot image (fastboot / manual) | `4df8c23633b2bcf236c7d7b58c247cdbf85f9679a88d13c3a06cc45ab06a402a` |
| `system.img` | `1,778,876,984` bytes | Sparse Android system image (fastboot / manual) | `ce31fb0a3e8a232765383d9f6449c0bad7c49126be7f592444bd5abd61deae47` |
| `SHA256SUMS` | — | Manifest for `sha256sum -c SHA256SUMS` | — |

*(Expanded raw `system.raw.img` after `simg2img`: `3,253,731,328` bytes, SHA-256 `be8ba2f20004c886bb006f3845f0ea9a6c1a0ad8d295591aada8499c25efdb72`.)*

---

<details>
<summary><strong>Advanced: Manual `boot.img` / `system.img` Install (Fastboot or TWRP Stream-Flash)</strong></summary>

### Verify downloads
```bash
sha256sum -c --ignore-missing SHA256SUMS
```

### Convert sparse `system.img` to raw ext4
Requires `simg2img` (from `android-tools` / `android-sdk-libsparse-utils`):
```bash
simg2img system.img system.raw.img
sha256sum system.raw.img
# Expect: be8ba2f20004c886bb006f3845f0ea9a6c1a0ad8d295591aada8499c25efdb72
```

### Stream-flash in TWRP
```bash
adb reboot recovery
adb wait-for-recovery
adb shell 'umount /system /system_root 2>/dev/null || true'

cat boot.img | adb shell -T 'cat > /dev/block/platform/soc/11230000.mmc/by-name/boot && sync'
cat system.raw.img | adb shell -T 'cat > /dev/block/platform/soc/11230000.mmc/by-name/system && sync && blockdev --flushbufs /dev/block/platform/soc/11230000.mmc/by-name/system'

adb shell 'head -c 8914944 /dev/block/platform/soc/11230000.mmc/by-name/boot | sha256sum'
# Expect: 4df8c23633b2bcf236c7d7b58c247cdbf85f9679a88d13c3a06cc45ab06a402a

adb shell 'sha256sum /dev/block/platform/soc/11230000.mmc/by-name/system'
# Expect: be8ba2f20004c886bb006f3845f0ea9a6c1a0ad8d295591aada8499c25efdb72
```

Then wipe data/cache as needed and run `adb reboot`.

</details>

---

## Source Code & GPLv2 Compliance

The kernel sources matching **UnCrowned OS 15 Beta 1 & Beta 2** (`v15-beta1` / `v15-beta2`) are published on the `uncrowned-15-beta1` branch of each fork below:

- **MT8163 4.9 Kernel (`kernel/amazon/mt8163-4.9`):** [`anthonykour/android_kernel_amazon_mt8163`](https://github.com/anthonykour/android_kernel_amazon_mt8163/tree/uncrowned-15-beta1) — commit [`39dd2d30c3`](https://github.com/anthonykour/android_kernel_amazon_mt8163/commit/39dd2d30c3610f31768106bb08baea04449d5cdb) (based on `amazon-oss` [`dc63af17`](https://github.com/amazon-oss/android_kernel_amazon_mt8163/commit/dc63af1741072236efb511499f1f0b9dd281d694))
- **MT76x8 Wi-Fi Module (`kernel/amazon/mt76x8-wifi`):** [`anthonykour/android_kernel_amazon_mt76x8-wifi`](https://github.com/anthonykour/android_kernel_amazon_mt76x8-wifi/tree/uncrowned-15-beta1) — commit [`d770443cfc`](https://github.com/anthonykour/android_kernel_amazon_mt76x8-wifi/commit/d770443cfcade7e66c3b1f08e0cb3e4282d5a222) (based on `amazon-oss` [`de14610b`](https://github.com/amazon-oss/android_kernel_amazon_mt76x8-wifi/commit/de14610bf1d0c31c6e8d8585819b0014e500d0dc))
- **MT76x8 Bluetooth Module (`kernel/amazon/mt76x8-bt`):** [`anthonykour/android_kernel_amazon_mt76x8-bt`](https://github.com/anthonykour/android_kernel_amazon_mt76x8-bt/tree/uncrowned-15-beta1) — commit [`12a3b80ec0`](https://github.com/anthonykour/android_kernel_amazon_mt76x8-bt/commit/12a3b80ec08b3827f979058e953f2e7846de03e3) (based on `amazon-oss` [`bd0ada1c`](https://github.com/amazon-oss/android_kernel_amazon_mt76x8-bt/commit/bd0ada1c07fcd58ee34c6f84b1c45bf3bf4fbe34))

---

## Credits & Disclaimer

- Built on **LineageOS 22.2** and the **`amazon-oss`** MT8163 / `crown` base trees.
- **UnCrowned OS** is an independent hobby/community project and is not affiliated with Amazon, Google, or the LineageOS Project.
- Private ROM signing keys are intentionally **not** published in this repository.
