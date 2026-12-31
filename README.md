# UnCrowned OS 15 community build • Echo Show 8 (2019)

This branch targets Android 15 / LineageOS 22.2 on `crown`. The build uses development keys. Keep the output separate from production builds. Do not install test images over a release-signed system.

## Validation status

The pinned projects were materialized from local Git objects in an empty directory. All 11 project patches applied. The Beta 2 release ZIP, raw image and eight extracted inputs passed SHA-256 checks. The first Ninja run identified a missing VNDK 28 libui.so. Preparation now extracts it from system/vendor/lib/libui-v28.so in Beta 2. A Ninja dry run passed after that correction. Android selected `lineage_crown-bp1a-userdebug`. CrownWeather and UnCrownedSmartControls compiled and were packaged separately against API 35.

**A clean ROM build remains unverified.** Network sync, system and boot images, flashing and device functionality still need validation.

## Build in an empty Linux workspace

Use a LineageOS 22.2 build host with repo, Git, Python 3, Bash, unzip, gzip, coreutils and e2fsprogs. Download [UnCrowned-OS-15-Beta2-crown.zip](https://github.com/anthonykour/UnCrowned-OS/releases/tag/v15-beta2) separately. Use only inputs you are authorized to use. Allow several hundred GB for checkout and outputs.

```bash
mkdir crown-test && cd crown-test
repo init -u https://github.com/anthonykour/UnCrowned-OS.git -b crown-15-device-sources -m default.xml --no-clone-bundle
repo sync -j4
bash .repo/manifests/prepare.sh /absolute/path/to/UnCrowned-OS-15-Beta2-crown.zip
source build/envsetup.sh
lunch lineage_crown-bp1a-userdebug
m -j8 systemimage bootimage
sha256sum out/target/product/crown/{system,boot}.img
```

Run preparation once on a fresh checkout. It changes tracked files in several projects. Keep the manifest checkout outside any other Android tree. Record the manifest commit with `git -C .repo/manifests rev-parse HEAD`. A successful image build does not produce a recovery installer.

## Contents and differences from the release

- [Device trees](device/amazon) include the [Beta 2 SELinux policy](device/amazon/crown/sepolicy) and legacy extraction scripts. The recipe above uses pinned amazon-oss vendor trees plus [verified replacements](inputs.sha256) from Beta 2 instead of the legacy scripts.
- [App sources](overlay/packages/apps) include CrownWeather and Smart Controls. CrownRoom is a presigned dependency extracted from Beta 2. Its source is unavailable here. Weather can use location and Wi-Fi information for location lookup.
- [Settings](overlay/packages/apps/Settings) and [SystemUI](overlay/frameworks/base) contain AOD code. [Hardware](overlay/hardware/amazon) includes the Crown thermal service. [Patches](patches) integrate the additions with the pinned platform.
- The three modified kernel projects use the published UnCrowned forks. The remaining upstream pins are in [default.xml](default.xml). The device trees derive from amazon-oss/android_device_amazon_crown at f8adc7d28896c73e602e919738af768f022c7b6e and amazon-oss/android_device_amazon_mt8163-common at e3f6a10329048ce89e007c072a01dee566961163.
- The community build retains upstream Trust warnings and the platform boot animation. No production signing keys are required. This recipe depends on existing binaries and does not aim for byte-identical release images.

Please report the first failing command, manifest commit and relevant error in [issue #1](https://github.com/anthonykour/UnCrowned-OS/issues/1). Remove private paths and credentials from logs.
