# UnCrowned OS 15 community build • Echo Show 8 (2019)

This branch targets Android 15 / LineageOS 22.2 on `crown`. The build uses development keys. Keep the output separate from production builds. Do not install test images over a release-signed system.

## Validation status

**Both `boot.img` and `system.img` built successfully on December 30, 2026.** The [validation run](https://github.com/anthonykour/UnCrowned-OS/issues/1#issuecomment-8241919093) used the [pinned recipe](https://github.com/anthonykour/UnCrowned-OS/tree/c538cbd197b724e307187d0d8cb19bbf0e2a6dc9), an empty output directory and source files exported from cached Git objects. All 11 patches applied. Preparation verified eight Beta 2 inputs, including VNDK 28 libui.so.

The build resumed after the local manifest adjustment below. Both saved SHA-256 checksums matched on recheck. The boot header contained a kernel and ramdisk. The system image reported Android 15, `crown`, `userdebug` and `test-keys`, and contained CrownWeather, UnCrownedSmartControls and CrownRoom. A fresh network sync, flashing, boot and hardware behavior remain untested.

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

## Exported checkouts only

Skip this section for a normal Repo checkout. If a source export lacks `.repo/repo/repo`, the build can stop at `system/product/etc/build-manifest.xml`. First confirm the export matches the pinned revisions in this branch's `default.xml`. A static copy cannot detect later revision changes.

From the Android source root, run `mkdir -p .repo` and copy the matching pinned XML to `.repo/clean-test.xml`. Apply this local change to [Lineage's build rule](https://github.com/LineageOS/android_vendor_lineage/blob/lineage-22.2/build/tasks/build-manifest_xml.mk) in `vendor/lineage/build/tasks/build-manifest_xml.mk`. Keep the recipe indentation as tabs.

```diff
-$(INSTALLED_BUILD_MANIFEST_XML_TARGET):
+$(INSTALLED_BUILD_MANIFEST_XML_TARGET): .repo/clean-test.xml
 	mkdir -p $(dir $@)
-	python3 .repo/repo/repo manifest -o - -r | grep -Ev "proprietary_$(MANIFEST_EXCLUDES)" > $@
+	cat .repo/clean-test.xml | grep -Ev "proprietary_$(MANIFEST_EXCLUDES)" > $@
```

Resume with `m -j8 systemimage bootimage` in the same lunch environment. Keep the existing output directory.

## Do I need separate APKs?

No separate app downloads are needed beyond the Beta 2 ZIP. The ROM build compiles [CrownWeather](overlay/packages/apps/CrownWeather) and [Smart Controls](overlay/packages/apps/UnCrownedSmartControls) from source. Preparation extracts the presigned CrownRoom APK from Beta 2.

To build just the app modules after preparation and lunch, run `m CrownWeather UnCrownedSmartControls`. Look under `out/target/product/crown/system/product/app/` for the individual packages.

Neither app declares a launcher entry. CrownWeather supplies weather data to the customized always-on display. Its cache requires the caller to hold `android.permission.DEVICE_POWER`. The display and brightness changes live in Settings and SystemUI. Smart Controls exposes an Android controls provider and its build rule requires CrownRoom. Sideloading the two APKs alone does not install those integrations. Community builds use development signatures, so do not use these APKs as updates for release-signed packages.

## Contents and differences from the release

- [Device trees](device/amazon) include the [Beta 2 SELinux policy](device/amazon/crown/sepolicy) and legacy extraction scripts. The recipe above uses pinned amazon-oss vendor trees plus [verified replacements](inputs.sha256) from Beta 2 instead of the legacy scripts.
- [App sources](overlay/packages/apps) include CrownWeather and Smart Controls. CrownRoom is a presigned dependency extracted from Beta 2. Its source is unavailable here. Weather can use location and Wi-Fi information for location lookup.
- [Settings](overlay/packages/apps/Settings) and [SystemUI](overlay/frameworks/base) contain AOD code. [Hardware](overlay/hardware/amazon) includes the Crown thermal service. [Patches](patches) integrate the additions with the pinned platform.
- The three modified kernel projects use the published UnCrowned forks. The remaining upstream pins are in [default.xml](default.xml). The device trees derive from amazon-oss/android_device_amazon_crown at f8adc7d28896c73e602e919738af768f022c7b6e and amazon-oss/android_device_amazon_mt8163-common at e3f6a10329048ce89e007c072a01dee566961163.
- The community build retains upstream Trust warnings and the platform boot animation. No production signing keys are required. This recipe depends on existing binaries and does not aim for byte-identical release images.

Please report the first failing command, manifest commit and relevant error in a [new issue](https://github.com/anthonykour/UnCrowned-OS/issues/new). Remove private paths and credentials from logs.
