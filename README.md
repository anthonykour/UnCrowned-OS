# UnCrowned OS 15 • crown device sources

Amazon Echo Show 8 (2019), Android 15 / LineageOS 22.2. See [issue #1](https://github.com/anthonykour/UnCrowned-OS/issues/1) and [releases](https://github.com/anthonykour/UnCrowned-OS/releases).

This branch contains the device configuration and shared MT8163 sources from the development workspace. The [SELinux policy](device/amazon/crown/sepolicy) matches the Beta 2 checkpoint. The custom boot animation override was removed. The policy's keys.conf references a build-time certificate. Supply your own signing configuration.

## Using the trees

In a fresh LineageOS 22.2 checkout, place both directories under device/amazon as laid out here. Start with an empty vendor/amazon workspace because extraction can replace existing files. With tools/extract-utils installed, run from the Android source root using a compatible, unpacked system and vendor dump you are authorized to use.

```sh
device/amazon/crown/extract-files.sh /absolute/path/to/dump
```

The crown wrapper calls the shared extractor. Review the [crown list](device/amazon/crown/proprietary-files.txt) and [common list](device/amazon/mt8163-common/proprietary-files.txt) for missing files. No proprietary binaries or signing keys are included.

## Beta 2 integration notes

The inherited scripts alone do not reproduce all release changes. Check that the audio HAL loads /vendor/etc/audio_device.xml and that the RT5616 configuration is installed there. Both nvram_daemon and libfeatureiodrv.so need to use vendor.nvram_init for the camera. Verify these against your input blobs before testing.

This is a device source snapshot. A full ROM build also requires kernel, hardware, vendor and platform changes outside these directories. Extraction and a clean build from this export have not been verified.

Based on amazon-oss/android_device_amazon_crown at f8adc7d28896c73e602e919738af768f022c7b6e and amazon-oss/android_device_amazon_mt8163-common at e3f6a10329048ce89e007c072a01dee566961163. Original file notices are retained.
