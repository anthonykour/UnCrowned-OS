# UnCrowned OS 15 Beta 1

**Release date:** 2026-12-23  
**Target device:** Amazon Echo Show 8 (1st Gen, `crown`)  
**Base:** LineageOS 22.2 / Android 15 (`BP1A.250505.005`)  
**Build ID:** `22.2-20261224-UNOFFICIAL-Beta1-crown`  
**Fingerprint:** `google/lineage_crown/crown:15/BP1A.250505.005/eng.nismo:userdebug/release-keys`

## Highlights
- First **Beta** milestone for UnCrowned OS 15 on the Amazon Echo Show 8 (`crown`).
- **Permanent SELinux `Enforcing`** on cold boot with working kernel audit (`audit=1` + `NETLINK_AUDIT`).
- **Signed with private `release-keys`** — eliminates the Lineage Trust public-key warning (`0` Trust boot alerts).
- **Camera fixed under `AT_SECURE=1` enforcing boot** using `patchelf --add-needed libcrown_camera11_paths.so` on `camerahalserver` (replaces `LD_PRELOAD`).
- **Branding updated** to `UnCrowned OS 15 Beta 1` (`ro.build.display.id`) and `15 · Beta 1` in About Tablet.
- **Merged Smart Controls (`CrownRoom 0.28.0`)** baked directly into `/system/product/app/CrownRoom/CrownRoom.apk`, now including the Quick Settings **Lights** tile (`org.uncrowned.room/.LightsTile`) and launcher entry (`.Open`), replacing the standalone `org.uncrowned.controlshortcut` app.

## Key Checksums
| File | Size | SHA-256 |
|---|---:|---|
| `boot.img` | 8,914,944 bytes | `4df8c23633b2bcf236c7d7b58c247cdbf85f9679a88d13c3a06cc45ab06a402a` |
| `system.img` (sparse) | 1,778,881,080 bytes | `30b795b6ae7b0b7830bb3993d5684fb681e5ff3aafefe6ffa5e9f4ea64072f2c` |
| `system.raw.img` (expanded via `simg2img`) | 3,253,731,328 bytes | `324bea93154ae08430d758dd7d4cc37b650b317db6d117fc873340ca56d94330` |

## Upgrade Notes
- Coming from **FireOS** or **`test-keys` Alpha builds**: perform a clean wipe of `/data` and `/cache` after flashing (keys differ).
- Coming from **`UnCrowned OS 15 Beta 1` (`release-keys`)**: dirty-flash `system.raw.img` + `twrp wipe cache` (no data wipe needed).

## Known Notes
- Storage encryption is marked `unsupported` (`ro.crypto.state=unsupported`), which is recommended for a stationary Echo Show 8.
- Download `boot.img` and `system.img`, verify with `sha256sum -c SHA256SUMS`, convert `system.img` using `simg2img system.img system.raw.img`, and follow the TWRP stream-flash steps in `README.md`.
