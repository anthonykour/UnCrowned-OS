# UnCrowned OS 15 Beta 1

**Release date:** 2026-12-23 (10:30 PM EST / 2026-12-24 03:30 UTC)  
**Target device:** Amazon Echo Show 8 (1st Gen, `crown`)  
**Base:** LineageOS 22.2 / Android 15 (`BP1A.250505.005`)  
**Build ID:** `22.2-20261224-UNOFFICIAL-Beta1-crown`  
**Fingerprint:** `google/lineage_crown/crown:15/BP1A.250505.005/eng.nismo:userdebug/release-keys`

## Recommended Download — TWRP Flashable Zip
Download **`UnCrowned-OS-15-Beta1-crown.zip`** (`879 MB`) and install it right in TWRP:
```bash
adb sideload UnCrowned-OS-15-Beta1-crown.zip
```
- Verified for `crown` only, checks partition sizes before writing, streams `boot` + `system` with zero `/data` temp files, verifies read-back SHA-256 right inside TWRP, and **never** overwrites TWRP recovery or `/data`.
- Standalone `boot.img` and sparse `system.img` are also attached for advanced/manual users.

## Highlights
- First **Beta** milestone for UnCrowned OS 15 on the Amazon Echo Show 8 (`crown`).
- **Permanent SELinux `Enforcing`** on cold boot with working kernel audit (`audit=1` + `NETLINK_AUDIT`).
- **Signed with private `release-keys`** — eliminates the Lineage Trust public-key warning (`0` Trust boot alerts).
- **Camera fixed under `AT_SECURE=1` enforcing boot** using `patchelf --add-needed libcrown_camera11_paths.so` on `camerahalserver` (replaces `LD_PRELOAD`).
- **Branding updated** to `UnCrowned OS 15 Beta 1` (`ro.build.display.id`) and `15 · Beta 1` in About Tablet.
- **Merged Smart Controls (`CrownRoom 0.28.0`)** baked directly into `/system/product/app/CrownRoom/CrownRoom.apk`, now including the Quick Settings **Lights** tile (`org.uncrowned.room/.LightsTile`) and launcher entry (`.Open`), replacing the standalone `org.uncrowned.controlshortcut` app.

## Checksums
| File | Size | SHA-256 |
|---|---:|---|
| **`UnCrowned-OS-15-Beta1-crown.zip`** | 921,471,526 bytes (`879 MB`) | `a6da680a6ed2de7fe7b3ca118fdd382bf10f8f0f256ece059de757c36a099300` |
| `boot.img` | 8,914,944 bytes | `4df8c23633b2bcf236c7d7b58c247cdbf85f9679a88d13c3a06cc45ab06a402a` |
| `system.img` (sparse) | 1,778,881,080 bytes | `30b795b6ae7b0b7830bb3993d5684fb681e5ff3aafefe6ffa5e9f4ea64072f2c` |
| `system.raw.img` (expanded via `simg2img`) | 3,253,731,328 bytes | `324bea93154ae08430d758dd7d4cc37b650b317db6d117fc873340ca56d94330` |

## Upgrade Notes
- Coming from **FireOS** or **`test-keys` Alpha builds**: wipe `/data` and `/cache` after flashing (signing keys differ).
- Coming from **`UnCrowned OS 15 Beta 1` (`release-keys`)**: wipe `/cache` only (no data wipe needed).

## Known Notes
- Storage encryption is marked `unsupported` (`ro.crypto.state=unsupported`), which is recommended for a stationary Echo Show 8.
- Users coming from stock FireOS need an unlocked bootloader and TWRP recovery installed first — see [Rortiz2's guide on XDA Forums](https://xdaforums.com/t/unlock-root-twrp-unbrick-amazon-echo-show-8-1st-gen-2019-crown.4766687/).
