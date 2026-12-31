package com.android.systemui.controls.management;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

/** Grant the device page only the three native favorites actions, without exporting the editors. */
public final class CrownManageDevicesActivity extends Activity {
    private static final String APP="org.uncrowned.room";
    private PendingIntent action(int id,String target) {
        Intent i = new Intent().setClassName(this,"com.android.systemui.controls."+target)
            .putExtra("extra_animate",true)
            .putExtra(Intent.EXTRA_COMPONENT_NAME,new ComponentName(APP,APP+".Provider"))
            .putExtra("extra_structure","Bedroom")
            .putExtra("extra_app_label","Smart Controls");
        return PendingIntent.getActivity(this,id,i,PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if ("crown".equals(android.os.Build.DEVICE) && state==null) {
            try {
                startActivity(new Intent("org.uncrowned.room.OPEN".equals(getIntent().getAction()) ? Intent.ACTION_MAIN : "org.uncrowned.room.MANAGE_LIGHTS")
                    .setClassName(APP,APP+".Main")
                    .putExtra("choose",action(27201,"management.ControlsFavoritingActivity"))
                    .putExtra("arrange",action(27202,"management.ControlsEditingActivity"))
                    .putExtra("favorites",action(27203,"ui.ControlsActivity"))
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
            } catch (android.content.ActivityNotFoundException | SecurityException error) {
                Toast.makeText(this,"Device Controls unavailable",Toast.LENGTH_LONG).show();
            }
        }
        finish();
    }
}
