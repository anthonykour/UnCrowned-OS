#
# SPDX-FileCopyrightText: 2025 The LineageOS Project
# SPDX-License-Identifier: Apache-2.0
#

$(call inherit-product, frameworks/native/build/tablet-7in-xhdpi-2048-dalvik-heap.mk)

# AAPT
PRODUCT_AAPT_CONFIG := normal
PRODUCT_AAPT_PREF_CONFIG := hdpi

# Audio
PRODUCT_PACKAGES += \
    android.hardware.audio@6.0-impl \
    android.hardware.audio.effect@6.0-impl \
    audio.primary.amazon_wrapper

PRODUCT_PACKAGES += \
    libaudio-resampler \
    libaudioutils \
    libaudioroute \
    libtinyalsa \
    libamazonlog

PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/configs/audio_policy_configuration.xml:$(TARGET_COPY_OUT_VENDOR)/etc/audio_policy_configuration.xml

# Bluetooth
PRODUCT_PACKAGES += \
    android.hardware.bluetooth@1.0-service \
    android.hardware.bluetooth@1.0-impl \
    libbt-vendor

PRODUCT_PACKAGES += \
    mt76x8_bt

# Dexpreopt
PRODUCT_DEX_PREOPT_DEFAULT_COMPILER_FILTER := speed

PRODUCT_PRODUCT_PROPERTIES += \
    pm.dexopt.bg-dexopt=speed \
    pm.dexopt.install=speed

# Init
PRODUCT_PACKAGES += \
    init.target.crown.rc

# Input
PRODUCT_COPY_FILES += \
    $(call find-copy-subdir-files,*,$(LOCAL_PATH)/configs/idc/,$(TARGET_COPY_OUT_VENDOR)/usr/idc/)

# Memory
PRODUCT_PRODUCT_PROPERTIES += \
    ro.config.low_ram=false

# Modules
PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/configs/init.insmod.cfg:$(TARGET_COPY_OUT_VENDOR)/etc/init.insmod.cfg

# Overlays
DEVICE_PACKAGE_OVERLAYS += \
    $(LOCAL_PATH)/overlay

PRODUCT_ENFORCE_RRO_EXCLUDED_OVERLAYS += \
    $(LOCAL_PATH)/overlay/packages/apps/Bluetooth

PRODUCT_PACKAGES += \
    FrameworksResOverlayCrown \
    SystemUIOverlayCrown

# Parts
PRODUCT_PACKAGES += \
    EchoParts

# Screen
TARGET_SCREEN_DENSITY := 213
TARGET_SCREEN_HEIGHT := 800
TARGET_SCREEN_WIDTH := 1280

# Sensors
PRODUCT_PACKAGES += \
    sensors.amazon

PRODUCT_COPY_FILES += \
    frameworks/native/data/etc/android.hardware.sensor.light.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.sensor.light.xml

# Shipping API Level
PRODUCT_SHIPPING_API_LEVEL := 25

# Soong namespaces
PRODUCT_SOONG_NAMESPACES += \
    $(LOCAL_PATH)

# Suspend blocker
PRODUCT_PACKAGES += \
    suspend_blocker_mt8163

# Vendor partition
TARGET_HAS_VENDOR_PARTITION := false

# Wi-Fi
PRODUCT_PACKAGES += \
    android.hardware.wifi-service-lazy

PRODUCT_PACKAGES += \
    mt76x8_wlan

PRODUCT_PACKAGES += \
    WifiResOverlayCrown

PRODUCT_COPY_FILES += \
    $(call find-copy-subdir-files,*,$(LOCAL_PATH)/configs/wifi/,$(TARGET_COPY_OUT_VENDOR)/etc/wifi)

# CrownOS Alpha 11 camera compatibility for Crown only
PRODUCT_PACKAGES += libcrown_camera11_paths
PRODUCT_COPY_FILES += device/amazon/crown/init/camerahalserver.crown.rc:$(TARGET_COPY_OUT_VENDOR)/etc/init/camerahalserver.rc

# Inherit from mt8163-common
$(call inherit-product, device/amazon/mt8163-common/mt8163.mk)

# Inherit the proprietary files
$(call inherit-product, vendor/amazon/crown/crown-vendor.mk)

# CrownOS Alpha 03 - Select Mali GLES implementation
PRODUCT_VENDOR_PROPERTIES += \
    ro.hardware.egl=mali

# CrownOS Alpha 07 - Native Android thermal HAL
PRODUCT_PACKAGES += \
    android.hardware.thermal-service.crown

# Keep the physical lens cover active independently of camera launch.
$(call soong_config_set,crownos,echoparts_shutter,crown)
