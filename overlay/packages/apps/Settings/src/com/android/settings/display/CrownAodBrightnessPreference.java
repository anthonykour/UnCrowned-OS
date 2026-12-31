package com.android.settings.display;

import android.app.AlertDialog;
import android.content.Context;
import android.provider.Settings;
import android.util.AttributeSet;
import android.widget.*;
import androidx.annotation.Keep;
import androidx.preference.Preference;

/** Controls only the Crown automatic doze path. Values are applied together. */
@Keep
public final class CrownAodBrightnessPreference extends Preference {
    private static final String KEY = "uncrowned_aod_brightness";
    private static final int DEFAULT = (4 << 16) | 17;
    private static final int FIXED = 1 << 24;

    public CrownAodBrightnessPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        setPersistent(false);
        updateSummary();
    }
    private int read() {
        return Settings.Secure.getInt(getContext().getContentResolver(), KEY, DEFAULT);
    }
    private void updateSummary() {
        int v = read();
        String s = (v & FIXED) == 0 ? "Adaptive · " + (v & 255) + "% scale"
                : "Fixed · " + ((v >>> 16) & 255) + " / 255";
        setSummary(s + "  ·  Always-on display");
    }
    private SeekBar slider(LinearLayout box, String name, int lo, int hi, int value, String suffix) {
        TextView label = new TextView(box.getContext());
        label.setTextSize(16);
        label.setPadding(0, 10, 0, 0);
        box.addView(label);
        SeekBar bar = new SeekBar(box.getContext());
        bar.setContentDescription(name);
        bar.setMax(hi);
        bar.setMin(lo);
        bar.setProgress(value);
        label.setText(name + "   " + bar.getProgress() + suffix);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
            public void onProgressChanged(SeekBar s, int level, boolean user) {
                label.setText(name + "   " + level + suffix);
            }
        });
        box.addView(bar, -1, Math.round(46 * box.getResources().getDisplayMetrics().density));
        return bar;
    }
    @Override protected void onClick() {
        Context ctx = getContext();
        int v = read();
        LinearLayout content = new LinearLayout(ctx);
        content.setOrientation(LinearLayout.VERTICAL);
        int gap = Math.round(22 * ctx.getResources().getDisplayMetrics().density);
        content.setPadding(gap, gap / 2, gap, gap / 2);
        TextView help = new TextView(ctx);
        help.setText("Keep system Adaptive brightness on. Changes apply the next time the always-on display lights up.");
        content.addView(help);
        Switch adaptive = new Switch(ctx);
        adaptive.setText("Adaptive AOD brightness");
        adaptive.setMinHeight(2 * gap);
        adaptive.setChecked((v & FIXED) == 0);
        content.addView(adaptive, -1, -2);
        LinearLayout autoBox = new LinearLayout(ctx);
        autoBox.setOrientation(LinearLayout.VERTICAL);
        content.addView(autoBox, -1, -2);
        SeekBar scale = slider(autoBox, "Ambient brightness scale", 5, 100, v & 255, "%");
        SeekBar floor = slider(autoBox, "Minimum level", 0, 32, (v >>> 8) & 255, " / 255");
        LinearLayout fixedBox = new LinearLayout(ctx);
        fixedBox.setOrientation(LinearLayout.VERTICAL);
        content.addView(fixedBox, -1, -2);
        SeekBar fixed = slider(fixedBox, "Fixed level", 1, 255, (v >>> 16) & 255, " / 255");
        adaptive.setOnCheckedChangeListener((button, checked) -> {
            autoBox.setVisibility(checked ? 0 : 8);
            fixedBox.setVisibility(checked ? 8 : 0);
        });
        autoBox.setVisibility(adaptive.isChecked() ? 0 : 8);
        fixedBox.setVisibility(adaptive.isChecked() ? 8 : 0);
        ScrollView scroll = new ScrollView(ctx);
        scroll.addView(content);
        new AlertDialog.Builder(ctx).setTitle("AOD brightness").setView(scroll)
            .setNeutralButton("Restore defaults", (d, which) -> write(DEFAULT))
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton("Save", (d, which) -> write(scale.getProgress()
                    | (floor.getProgress() << 8) | (fixed.getProgress() << 16)
                    | (adaptive.isChecked() ? 0 : FIXED))).show();
    }
    private void write(int value) {
        boolean ok;
        try { ok = Settings.Secure.putInt(getContext().getContentResolver(), KEY, value); }
        catch (SecurityException denied) { ok = false; }
        if (!ok) Toast.makeText(getContext(), "Unable to save AOD brightness", Toast.LENGTH_LONG).show();
        updateSummary();
    }
}
