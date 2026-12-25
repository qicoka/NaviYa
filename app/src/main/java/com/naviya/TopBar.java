package com.naviya;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Barra flotante superior: negro al 20 %, tres pestañas iguales (首页 / 音乐 / 地图),
 * deslizamiento horizontal para recorrer 0 → 1 → 2 → 0. Es la única pieza encima de las apps.
 */
final class TopBar {
    static final int HOME = 0, MUSIC = 1, MAP = 2;
    private static final String[] TAB_KEYS = {"tab_home", "tab_music", "tab_map"};

    interface Listener { void page(int p); }

    private static Listener listener;
    private static WindowManager wm;
    private static View bar;
    private static LinearLayout[] cells;
    private static TextView[] tabs;
    private static View[] lines;
    private static int page = HOME;
    private static Context appCtx;

    private TopBar() { }

    static void init(Context c, Listener l) {
        appCtx = c.getApplicationContext();
        listener = l;
    }

    static int page() { return page; }
    static void reset() { page = HOME; look(); }

    /** Orientación de la ventana flotante: sigue a la pantalla o fuerza horizontal/vertical. */
    static int orientation(Context c) {
        int o = Prefs.orientation(c);
        return o == 1 ? ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                : o == 2 ? ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                : ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED;
    }

    static boolean can(Context c) {
        return Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(c);
    }

    static void ask(Context c) {
        if (Build.VERSION.SDK_INT < 23) return;
        try {
            c.startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + c.getPackageName())).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Throwable ignored) { }
    }

    /** «首页» 页签始终回到本应用首页，与是否设为默认桌面无关。 */
    static void home(Context c) {
        try {
            Context ctx = c != null ? c.getApplicationContext() : appCtx;
            if (ctx == null) return;
            ctx.startActivity(new Intent(ctx, Main.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                            | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
        } catch (Throwable e) {
            android.util.Log.w("NaviYa", "home: " + e);
        }
    }

    /** 0 = inicio, 1 = música, 2 = mapas; cíclico en los dos sentidos. */
    static void go(Context c, int p) {
        p = ((p % 3) + 3) % 3;
        page = p;
        look();
        if (listener != null) listener.page(p);
        else if (p == HOME) home(c);
    }

    static void swipe(Context c, boolean right) { go(c, page + (right ? 1 : -1)); }

    static void show(final Context c) {
        try {
            appCtx = c.getApplicationContext();
            if (!can(c)) return;
            if (bar != null) { look(); return; }
            final Context bc = appCtx;
            final float d = bc.getResources().getDisplayMetrics().density;
            final float th = 60 * d;
            final int height = (int) (48 * d);
            wm = (WindowManager) bc.getSystemService(Context.WINDOW_SERVICE);

            // No se intercepta ACTION_DOWN: el toque corto llega a las pestañas y solo se roba el deslizamiento.
            final LinearLayout row = new LinearLayout(bc) {
                float x0, y0;
                boolean swiped;

                private boolean check(MotionEvent e) {
                    if (swiped) return true;
                    if (!Prefs.get(bc).getBoolean(Prefs.KEY_SWIPE, true)) return false;
                    float dx = e.getRawX() - x0, dy = e.getRawY() - y0;
                    if (Math.abs(dx) <= th || Math.abs(dx) <= Math.abs(dy) * 1.4f) return false;
                    swiped = true;
                    TopBar.swipe(bc, dx > 0);
                    return true;
                }

                @Override public boolean onInterceptTouchEvent(MotionEvent e) {
                    int a = e.getActionMasked();
                    if (a == MotionEvent.ACTION_DOWN) { x0 = e.getRawX(); y0 = e.getRawY(); swiped = false; }
                    else if (a == MotionEvent.ACTION_MOVE && check(e)) return true;
                    return super.onInterceptTouchEvent(e);
                }

                @Override public boolean onTouchEvent(MotionEvent e) {
                    int a = e.getActionMasked();
                    if (a == MotionEvent.ACTION_DOWN) { x0 = e.getRawX(); y0 = e.getRawY(); swiped = false; return true; }
                    if (a == MotionEvent.ACTION_MOVE) check(e);
                    return swiped || super.onTouchEvent(e);
                }
            };
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            android.graphics.drawable.GradientDrawable barBg = new android.graphics.drawable.GradientDrawable();
            barBg.setColor(0x33000000);            // 20 % 黑底，露出底层画面
            barBg.setStroke(1, 0x4422E3FF);        // 科技感青色细边
            row.setBackground(barBg);

            cells = new LinearLayout[3];
            tabs = new TextView[3];
            lines = new View[3];
            for (int i = 0; i < 3; i++) {
                final int pg = i;
                LinearLayout cell = new LinearLayout(bc);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER);
                TextView t = new TextView(bc);
                t.setText(I18n.t(bc, TAB_KEYS[i]));
                t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                t.setGravity(Gravity.CENTER);
                t.setShadowLayer(3, 0, 1, 0xAA000000);
                cell.addView(t, new LinearLayout.LayoutParams(-1, 0, 1f));
                View line = new View(bc);
                line.setBackgroundColor(0xFF22E3FF);
                cell.addView(line, new LinearLayout.LayoutParams(-1, Math.max(2, (int) (3 * d))));
                cell.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { TopBar.go(bc, pg); } });
                row.addView(cell, new LinearLayout.LayoutParams(0, height, 1f));
                cells[i] = cell;
                tabs[i] = t;
                lines[i] = line;
            }

            int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    : WindowManager.LayoutParams.TYPE_PHONE;
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT, height, type,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT);
            int pos = Prefs.barPos(bc);
            lp.gravity = pos == 1 ? Gravity.CENTER
                    : pos == 2 ? Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL
                    : Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            lp.screenOrientation = orientation(bc);
            lp.x = 0;
            lp.y = 0;
            bar = row;
            wm.addView(bar, lp);
            look();
        } catch (Throwable e) {
            bar = null;
            android.util.Log.w("NaviYa", "bar: " + e);
        }
    }

    static void hide() {
        if (bar == null) return;
        try { wm.removeView(bar); } catch (Throwable ignored) { }
        bar = null;
        cells = null;
        tabs = null;
        lines = null;
    }

    private static void look() {
        if (cells == null || appCtx == null) return;
        for (int i = 0; i < 3; i++) {
            if (cells[i] != null) cells[i].setBackgroundColor(i == page ? 0x2622E3FF : 0x00000000);
            if (lines[i] != null) lines[i].setVisibility(i == page ? View.VISIBLE : View.INVISIBLE);
            if (tabs[i] != null) {
                tabs[i].setText(I18n.t(appCtx, TAB_KEYS[i]));
                tabs[i].setTextColor(i == page ? Color.parseColor("#22E3FF") : Color.parseColor("#E8F6FF"));
            }
        }
    }
}
