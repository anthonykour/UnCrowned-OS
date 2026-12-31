// SPDX-License-Identifier: Apache-2.0
package com.android.settings.deviceinfo.firmwareversion;

import android.content.Context;
import android.os.Build;

import com.android.settings.core.BasePreferenceController;

public final class UnCrownedIdentityPreferenceController extends BasePreferenceController {
    public UnCrownedIdentityPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        return "crown".equals(Build.DEVICE) ? AVAILABLE_UNSEARCHABLE : UNSUPPORTED_ON_DEVICE;
    }
}
