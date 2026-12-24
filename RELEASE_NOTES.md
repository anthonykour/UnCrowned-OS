# UnCrowned OS 15 Beta 2

**Release date:** 2026-12-24  
**Target device:** Amazon Echo Show 8 (1st Gen, `crown`)  
**Base:** LineageOS 22.2 / Android 15 (`BP1A.250505.005`)  
**Build ID:** `22.2-20261224-UNOFFICIAL-Beta2-crown`  
**Fingerprint:** `google/lineage_crown/crown:15/BP1A.250505.005/eng.nismo:userdebug/release-keys`

## Recommended Download — TWRP Flashable Zip
Download **`UnCrowned-OS-15-Beta2-crown.zip`** (`879 MB`) and install it right in TWRP:
```bash
adb sideload UnCrowned-OS-15-Beta2-crown.zip
```
- Verified for `crown` only, checks partition sizes before writing, streams `boot` + `system` with zero `/data` temp files, verifies read-back SHA-256 right inside TWRP, and **never** overwrites TWRP recovery or `/data`.
- Standalone `boot.img` and sparse `system.img` are also attached for advanced/manual users.

## What's Fixed in Beta 2
- **Speaker audio playback under SELinux `Enforcing`:** Replaced the generic MTK `/vendor/etc/audio_device.xml` with the Echo Show 8 RT5616 XML and patched `audio.primary_amazon.mt8163.so` to load `/vendor/etc/audio_device.xml` instead of `/system/etc/audio_device.xml` (which SELinux blocked `hal_audio_default` from reading). Restores `LoadAudioConfig` and RT5616 speaker/amp mixer routing.
- **Camera preview, photo capture, and video recording on clean `/data` under `Enforcing`:** Granted `hal_camera_default` read/write/create/setattr access on `crown_nvram_data_file` and `crown_nvram_daemon` `setattr` on `crown_nvram_data_file` directories so fresh `/data` boots initialize `/data/nvram/media/CAMERA_VERSION` properly instead of falling back to zeroed ISP tuning / black frames.
- **Eliminated 10-second `NvramDrv` startup timeout:** Aligned `nvram_daemon` and `libfeatureiodrv.so` on a Treble-compliant `vendor.nvram_init` property (`vendor_crown_nvram_init_prop`) instead of the denied `service.nvram_init` (`system_prop`) / mismatched `vendor.service.nvram_init`.
- **Branding updated** to `UnCrowned OS 15 Beta 2` (`ro.build.display.id`) and `15 · Beta 2` in About Tablet.

## Verified on Device
- Cold boot with SELinux `Enforcing`, `release-keys`, `vendor.nvram_init=Ready`, and `/data/nvram/media/CAMERA_VERSION` created cleanly.
- Zero `audio_device.xml`, `crown_nvram_data_file`, or `service.nvram_init` SELinux denials.
- Audio playback verified in Twelve (`CrownTest.wav`, RT5616 mixer initialized, `amp_gpio` toggles cleanly).
- Camera live preview, `1600×1200` photo capture, and `1280×720` video recording (H.264 + 48 kHz AAC audio) all verified working in Aperture.

## Checksums
| File | Size | SHA-256 |
|---|---:|---|
| **`UnCrowned-OS-15-Beta2-crown.zip`** | 921,471,434 bytes (`879 MB`) | `02016ebef83c8ef4074ca0008dd4e4774355107e3cb3da7d8dc56072a3a127cd` |
| `boot.img` | 8,914,944 bytes | `4df8c23633b2bcf236c7d7b58c247cdbf85f9679a88d13c3a06cc45ab06a402a` |
| `system.img` (sparse) | 1,778,876,984 bytes | `ce31fb0a3e8a232765383d9f6449c0bad7c49126be7f592444bd5abd61deae47` |
| `system.raw.img` (expanded via `simg2img`) | 3,253,731,328 bytes | `be8ba2f20004c886bb006f3845f0ea9a6c1a0ad8d295591aada8499c25efdb72` |

## Upgrade Notes
- Coming from **UnCrowned OS 15 Beta 1 (`release-keys`)**: **dirty-flash safe** — wipe `/cache` only, no data wipe needed.
- Coming from **FireOS** or **`test-keys` Alpha builds**: wipe `/data` and `/cache` after flashing (signing keys differ).

## Known Notes
- Storage encryption is marked `unsupported` (`ro.crypto.state=unsupported`), which is recommended for a stationary Echo Show 8.
- Users coming from stock FireOS need an unlocked bootloader and TWRP recovery installed first — see [Rortiz2's guide on XDA Forums](https://xdaforums.com/t/unlock-root-twrp-unbrick-amazon-echo-show-8-1st-gen-2019-crown.4766687/).
- Uses the same unchanged `boot.img` and GPLv2 kernel sources as `v15-beta1` (`uncrowned-15-beta1` branches).
