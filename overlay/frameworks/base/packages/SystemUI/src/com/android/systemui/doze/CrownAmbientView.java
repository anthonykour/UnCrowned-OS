// SPDX-License-Identifier: Apache-2.0
package com.android.systemui.doze;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.os.IThermalService;
import android.os.ServiceManager;
import android.os.Temperature;
import android.provider.Settings;
import android.util.Log;
import android.util.PathParser;
import android.view.View;
import android.view.ViewGroup;

import com.android.systemui.doze.util.BurnInHelperKt;
import java.lang.ref.WeakReference;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/** Noninteractive clock for the Crown shade. The doze machine owns its lifecycle. */
public final class CrownAmbientView extends View {
    private static final String TAG = "CrownAmbient21";
    private static final String MODE = "uncrowned_aod_mode";
    private static WeakReference<CrownAmbientView> current = new WeakReference<>(null);
    private static boolean ambient;
    private static final Executor WORK = Executors.newSingleThreadExecutor(
            r -> new Thread(r, "CrownAmbientStats"));
    private static final String[] SHAPES = {
        "M0 38L44 0H99L139 35V182L95 218H40L0 183ZM36 40V174L62 198H79L103 178V44L77 20H60Z",
        "M4 46L63 0H81V205L92 218H32L45 205V43L10 62Z",
        "M0 38L44 0H102L139 34V94L37 187H139V218H0V186L103 89V43L77 20H60L36 40V64H0Z",
        "M0 34L40 0H103L139 33V88L115 108L139 129V184L100 218H39L0 184V157H36V175L61 198H78L103 175V137L83 121H46V96H84L103 80V43L77 20H60L36 42V59H0Z",
        "M85 0H115L32 139H91V81L126 55V139H148V162H126V206L138 218H79L91 206V162H0V141Z",
        "M0 0H139L124 30H32V87L48 76H101L139 109V183L99 218H39L0 184V157H36V175L61 198H78L103 175V120L80 100H57L32 117H0Z",
        "M0 56L66 0H107L36 65V99L57 85H103L138 117V182L96 218H40L0 184ZM36 123V175L62 198H83L102 182V129L78 107H58Z",
        "M0 0H139V28L55 218H16L105 31H29L0 53Z",
        "M0 34L39 0H100L139 34V87L116 108L139 128V184L100 218H39L0 184V128L23 108L0 87ZM36 42V81L55 96H84L103 81V42L79 21H60ZM36 138V176L60 197H79L103 176V138L84 121H55Z",
        "M0 36L42 0H98L138 34V162L72 218H31L102 153V119L81 133H35L0 101ZM36 36V89L60 111H80L102 95V43L76 20H55Z",
        "M17 49L34 66L17 83L0 66ZM17 135L34 152L17 169L0 152Z"
    };
    private static final int[] WIDTH = {139,92,139,139,148,139,138,139,139,138,34};
    private final Path[] paths = new Path[11];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Typeface medium = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private String time = "", date = "", period = "", footer = "";
    private int mode;

    private android.os.Bundle weather;
    private static android.os.Bundle forecast(Context context) {
        try {
            if (android.app.ActivityManager.getCurrentUser() != 0) return null;
            return context.getContentResolver().call(
                    android.net.Uri.parse("content://org.uncrowned.weather.cache"), "read", null, null);
        } catch (RuntimeException e) {
            Log.w(TAG,"Weather provider unavailable: "+e.getClass().getSimpleName());
            return null;
        }
    }

    private void drawForecast(Canvas c) {
        if (android.app.ActivityManager.getCurrentUser()!=0 ||
                (weather!=null && weather.getBoolean("disabled",false))) return;
        String top=weather==null?"":weather.getString("top","");
        String line=weather==null?"":weather.getString("line","");
        String icon=weather==null?"":weather.getString("icon","");
        boolean empty=top.isEmpty() ||
                (weather!=null && weather.getBoolean("placeholder",false));
        if(top.isEmpty())top="--°F   Weather unavailable";
        if(weather==null || !weather.containsKey("line"))line="Humidity --%    Wind -- mph    Precip --%";
        if(icon.length()<2)icon="DUnknown";
        paint.setTextAlign(Paint.Align.RIGHT);
        paint.setTypeface(medium);
        paint.setTextSize(34);
        paint.setColor(tint(0xffc4d7ee, 212));
        c.drawText(top, 1228, 80, paint);
        float x = 1228 - paint.measureText(top) - 50;
        if (!empty && !icon.endsWith("Unknown") && weather.getBoolean("showIcon",true)) {
        boolean gray=weather.getBoolean("grayIcon",false);
        boolean day = icon.charAt(0) == 'D';
        String kind = icon.substring(1);
        paint.setColor(gray?Color.rgb(205,205,205):tint(0xffa6cafa, 205));
        c.drawCircle(x, 59, 13, paint);
        if (day) {
            paint.setStrokeWidth(3);
            for (int i = 0; i < 8; i++) {
                float dx = (float)Math.cos(i*Math.PI/4), dy = (float)Math.sin(i*Math.PI/4);
                c.drawLine(x+17*dx,59+17*dy,x+22*dx,59+22*dy,paint);
            }
        } else {
            paint.setColor(Color.BLACK);
            c.drawCircle(x+6, 54, 12, paint);
        }
        if (!"Clear".equals(kind)) {
            paint.setColor(gray?Color.rgb(225,225,225):tint(0xffd7e4f5, 225));
            c.drawCircle(x+4, 72, 8, paint);
            c.drawCircle(x+15, 67, 12, paint);
            c.drawCircle(x+26, 72, 8, paint);
            c.drawRect(x+4,72,x+26,80,paint);
            paint.setStrokeWidth(3);
            if ("Rain".equals(kind)) {
                for (int i=6; i<=26; i+=10) c.drawLine(x+i,84,x+i-4,91,paint);
            } else if ("Snow".equals(kind) || "Ice".equals(kind)) {
                for (int i=6; i<=26; i+=10) c.drawCircle(x+i,87,2.5f,paint);
            } else if ("Storm".equals(kind)) {
                c.drawLine(x+17,80,x+11,86,paint);
                c.drawLine(x+11,86,x+20,86,paint);
                c.drawLine(x+20,86,x+14,93,paint);
            } else if ("Fog".equals(kind)) c.drawLine(x,86,x+31,86,paint);
        }
        }
        paint.setTextSize(25);
        paint.setTypeface(Typeface.DEFAULT);
        paint.setColor(tint(0xff9db5d2, 171));
        if(paint.measureText(line)>765f)paint.setTextSize(25f*765f/paint.measureText(line));
        if(!line.isEmpty())c.drawText(line, 1228, 121, paint);
    }
    private boolean busy;
    private int generation;

    private CrownAmbientView(Context context) {
        super(context);
        setVisibility(GONE);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        for (int i = 0; i < paths.length; i++) {
            paths[i] = PathParser.createPathFromPathData(SHAPES[i]);
            paths[i].setFillType(Path.FillType.EVEN_ODD);
        }
    }

    public static void install(ViewGroup root, View front) {
        if (!"crown".equals(Build.DEVICE) || front == null) return;
        int index = root.indexOfChild(front);
        if (index < 0) return;
        CrownAmbientView old = current.get();
        if (old != null && old.getParent() == root) return;
        try {
            CrownAmbientView view = new CrownAmbientView(root.getContext());
            root.addView(view, index);
            current = new WeakReference<>(view);
            tick();
        } catch (RuntimeException e) {
            Log.w(TAG, "Keeping stock clock", e);
        }
    }

    static void transition(boolean active) {
        ambient = active;
        tick();
    }

    static void tick() {
        CrownAmbientView v = current.get();
        if (v == null) return;
        try {
            v.refresh();
        } catch (RuntimeException e) {
            v.setVisibility(GONE);
            Log.w(TAG, "Stock clock fallback", e);
        }
    }

    static String ordinal(int n) {
        if (n >= 11 && n <= 13) return "th";
        switch (n % 10) {
            case 1: return "st";
            case 2: return "nd";
            case 3: return "rd";
            default: return "th";
        }
    }

    private void refresh() {
        if (!ambient) {
            generation++;
            weather = null;
            setVisibility(GONE);
            return;
        }
        mode = Settings.Global.getInt(getContext().getContentResolver(), MODE, 1);
        if (mode != 1 && mode != 2) {
            setVisibility(GONE);
            return;
        }
        ZonedDateTime now = ZonedDateTime.now();
        time = now.format(DateTimeFormatter.ofPattern("h:mm", Locale.US));
        period = now.getHour() < 12 ? "AM" : "PM";
        date = now.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US))
                + ordinal(now.getDayOfMonth()) + ", " + now.getYear();
        setVisibility(VISIBLE);
        invalidate();
        if (busy) return;
        busy = true;
        int session = generation;
        WORK.execute(() -> {
            String result = stats(getContext());
            android.os.Bundle next = forecast(getContext());
            post(() -> {
                busy = false;
                if (ambient && session == generation && current.get() == this) {
                    footer = result;
                    weather = next;
                    invalidate();
                }
            });
        });
    }

    private static String stats(Context ctx) {
        String wifi = "";
        try {
            ConnectivityManager cm = ctx.getSystemService(ConnectivityManager.class);
            NetworkCapabilities caps = cm.getNetworkCapabilities(cm.getActiveNetwork());
            wifi = caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                    ? "Wi-Fi connected" : "No active Wi-Fi route";
        } catch (RuntimeException ignored) { }
        try {
            IThermalService hal = IThermalService.Stub.asInterface(
                    ServiceManager.getService("thermalservice"));
            if (hal != null) {
                for (Temperature t : hal.getCurrentTemperaturesWithType(Temperature.TYPE_CPU)) {
                    if ("mtktscpu".equals(t.getName()) && Float.isFinite(t.getValue())) {
                        return wifi + (wifi.isEmpty() ? "" : "    ·    ")
                                + "CPU " + Math.round(t.getValue()) + "°C";
                    }
                }
            }
        } catch (android.os.RemoteException | RuntimeException ignored) { }
        return wifi;
    }

    private int tint(int blue, int gray) {
        return mode == 2 ? Color.rgb(gray, gray, gray) : blue;
    }

    private static int glyph(char ch) { return ch == ':' ? 10 : ch - '0'; }

    @Override protected void onDraw(Canvas canvas) {
        if (!ambient || time.isEmpty() || getWidth() <= getHeight()) return;
        int save = canvas.save();
        try {
            float scale = Math.min(getWidth() / 1280f, getHeight() / 800f);
            canvas.drawColor(Color.BLACK);
            canvas.translate((getWidth() - 1280 * scale) / 2f,
                    (getHeight() - 800 * scale) / 2f);
            canvas.scale(scale, scale);
            canvas.translate(BurnInHelperKt.getBurnInOffset(20, true) - 10,
                    BurnInHelperKt.getBurnInOffset(16, false) - 8);
            paint.setTypeface(Typeface.DEFAULT);
            paint.setTextAlign(Paint.Align.LEFT);
            paint.setTextSize(33);
            paint.setColor(tint(0xffc4d7ee, 212));
            canvas.drawText(date, 52, 82, paint);
            try { drawForecast(canvas); }
            catch (RuntimeException e) { Log.w(TAG,"Forecast drawing failed",e); }
            paint.setTextAlign(Paint.Align.LEFT);
            paint.setTextSize(58);
            paint.setTypeface(medium);
            float width = -28;
            for (int i = 0; i < time.length(); i++) width += WIDTH[glyph(time.charAt(i))] + 28;
            float left = (1280 - width * 1.06f - 32 - paint.measureText(period)) / 2f;
            paint.setColor(tint(0xff8bb9ee, 177));
            canvas.drawText(period, left + width * 1.06f + 32, 515, paint);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTypeface(Typeface.DEFAULT);
            paint.setTextSize(27);
            paint.setColor(tint(0xff9db5d2, 171));
            canvas.drawText(footer, 640, 741, paint);
            paint.setColor(tint(0xffb5d2f8, 224));
            canvas.translate(left, 285);
            canvas.scale(1.06f, 1.06f);
            for (int i = 0; i < time.length(); i++) {
                int id = glyph(time.charAt(i));
                canvas.drawPath(paths[id], paint);
                canvas.translate(WIDTH[id] + 28, 0);
            }
        } catch (RuntimeException e) {
            post(() -> setVisibility(GONE));
            Log.w(TAG, "Clock drawing failed", e);
        } finally {
            canvas.restoreToCount(save);
        }
    }
}
