#
# SPDX-FileCopyrightText: 2025 The LineageOS Project
# SPDX-License-Identifier: Apache-2.0
#

# Inherit from those products. Most specific first.
$(call inherit-product, $(SRC_TARGET_DIR)/product/full_base.mk)

# Inherit from device makefile.
$(call inherit-product, device/amazon/crown/device.mk)

# Inherit some common LineageOS stuff.
$(call inherit-product, vendor/lineage/config/common_full_tablet_wifionly.mk)

PRODUCT_NAME := lineage_crown
PRODUCT_DEVICE := crown
PRODUCT_MANUFACTURER := Amzn
PRODUCT_BRAND := google
PRODUCT_MODEL := Echo Show 8
PRODUCT_CHARACTERISTICS := tablet,nosdcard

# UnCrowned OS Alpha 20: precompile Settings for Crown.
PRODUCT_DEXPREOPT_SPEED_APPS += Settings

# UnCrowned OS Alpha 21 weather
PRODUCT_PACKAGES += CrownWeather

# UnCrowned Alpha 25 Smart Controls
PRODUCT_PACKAGES += UnCrownedSmartControls

# UnCrowned OS 15 Beta 2 branding
TARGET_UNOFFICIAL_BUILD_ID := Beta2
