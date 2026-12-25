package com.naviya;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.text.format.DateFormat;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * NaviYa — 轻量车机桌面 / 导航启动器。
 * 首页只显示时间、日期、城市与天气；悬浮滑动条在 首页 → 音乐 → 地图 之间循环切换，
 * 音乐与地图页面直接全屏启动用户选定的第三方 App。
 */
public class Main extends Activity {
    private static final int BG = 0xFF070C14;
    private static final int CARD = 0xFF101D30;
    private static final int TEXT = 0xFFE8F6FF;
    private static final int MUTED = 0xFF8FA6C2;
    private static final int CYAN = 0xFF22E3FF;
    private static final int CYAN_DIM = 0x4422E3FF;

    private static final int REQ_BG = 77;

    private static final class Row {
        final View view;
        final TextView value;
        Row(View v, TextView t) { view = v; value = t; }
        void set(String s) { value.setText(s); }
    }

    /** 科技感网格与四角 HUD 标线，叠在背景图片之上。 */
    private static final class HudView extends View {
        HudView(Context c) {
            super(c);
            setWillNotDraw(false);
        }

        @Override
        protected void onDraw(Canvas cv) {
            int w = getWidth(), h = getHeight();
            float d = getResources().getDisplayMetrics().density;
            Paint grid = new Paint(Paint.ANTI_ALIAS_FLAG);
            grid.setColor(0x1422E3FF);
            grid.setStrokeWidth(Math.max(1f, 0.6f * d));
            float step = 48 * d;
            for (float x = step; x < w; x += step) cv.drawLine(x, 0, x, h, grid);
            for (float y = step; y < h; y += step) cv.drawLine(0, y, w, y, grid);

            Paint corner = new Paint(Paint.ANTI_ALIAS_FLAG);
            corner.setColor(0x8822E3FF);
            corner.setStrokeWidth(2 * d);
            float m = 16 * d, len = 30 * d;
            cv.drawLine(m, m, m + len, m, corner);
            cv.drawLine(m, m, m, m + len, corner);
            cv.drawLine(w - m, m, w - m - len, m, corner);
            cv.drawLine(w - m, m, w - m, m + len, corner);
            cv.drawLine(m, h - m, m + len, h - m, corner);
            cv.drawLine(m, h - m, m, h - m - len, corner);
            cv.drawLine(w - m, h - m, w - m - len, h - m, corner);
            cv.drawLine(w - m, h - m, w - m, h - m - len, corner);
        }
    }

    private FrameLayout root;
    private TextView timeTv, dateTv, cityTv, weatherTv;
    private ImageView bgIv;
    private ScrollView settingsScroll;
    private Row langRow, musicRow, mapRow, bgRow, restoreRow, swipeRow,
            orientRow, barPosRow, overlayRow, homeRow;
    private boolean settingsOpen;
    private boolean hadLoc;
    private final Handler h = new Handler();
    private final Runnable ticker = new Runnable() {
        public void run() { clock(); h.postDelayed(this, 30000); }
    };
    private final BroadcastReceiver timeReceiver = new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) { clock(); }
    };
    private final Weather.Listener weatherListener = new Weather.Listener() {
        public void on(Weather.Now n) { showWeather(n); }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        setContentView(root);
        IntentFilter f = new IntentFilter(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        registerReceiver(timeReceiver, f);
        TopBar.init(this, new TopBar.Listener() {
            public void page(int p) { onPage(p); }
        });
        setRequestedOrientation(TopBar.orientation(this));
        hadLoc = hasLoc();
        build();
        if (!Prefs.get(this).getBoolean(Prefs.KEY_SETUP, false)) {
            buildFirstRunLanguage();
        } else if (!Prefs.get(this).getBoolean("asked_home", false) && !isDefaultHome()) {
            Prefs.get(this).edit().putBoolean("asked_home", true).apply();
            askDefaultHome();
        }
    }

    /** 首次启动第一步：整页语言选择，两个大按钮直接可选，避免列表弹窗在旧手机/横屏上看不到。 */
    private void buildFirstRunLanguage() {
        TopBar.hide();
        float d = dp();
        root.removeAllViews();
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding((int) (32 * d), (int) (32 * d), (int) (32 * d), (int) (32 * d));

        TextView title = label(I18n.t(this, "wizard_title"), 26, CYAN, true);
        title.setGravity(Gravity.CENTER);
        col.addView(title);
        TextView hint = label(I18n.t(this, "wizard_lang_hint"), 15, MUTED, false);
        hint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, -2);
        hlp.topMargin = (int) (16 * d);
        col.addView(hint, hlp);

        final int[] langChoice = {I18n.lang(this)};
        String[] names = {"中文", "English"};
        for (int i = 0; i < 2; i++) {
            final int w = i;
            TextView btn = label(names[i], 24, TEXT, true);
            btn.setGravity(Gravity.CENTER);
            btn.setBackground(rounded(langChoice[0] == w ? 0xFF123A56 : CARD, 12, true));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, (int) (96 * d));
            lp.topMargin = (int) (24 * d);
            btn.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    Prefs.get(Main.this).edit().putInt(Prefs.KEY_LANG, w == 0 ? I18n.ZH : I18n.EN).apply();
                    build();
                    Weather.refresh(Main.this, weatherListener);
                    firstRunApps();
                }
            });
            col.addView(btn, lp);
        }
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));
    }

    /** 首次启动第 2、3 步：选择音乐 App 与地图 App，结果同时可在设置中修改。 */
    private void firstRunApps() {
        pick(Prefs.MUSIC, true, new Runnable() {
            public void run() {
                pick(Prefs.MAP, true, new Runnable() {
                    public void run() {
                        Prefs.get(Main.this).edit().putBoolean(Prefs.KEY_SETUP, true).apply();
                        if (!isDefaultHome()) askDefaultHome();
                    }
                });
            }
        });
    }

    private boolean hasLoc() {
        int pid = android.os.Process.myPid(), uid = android.os.Process.myUid();
        return checkPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION, pid, uid)
                == PackageManager.PERMISSION_GRANTED
                || checkPermission(android.Manifest.permission.ACCESS_FINE_LOCATION, pid, uid)
                == PackageManager.PERMISSION_GRANTED;
    }

    private boolean isDefaultHome() {
        try {
            Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
            ResolveInfo r = getPackageManager().resolveActivity(q, 0);
            return r != null && getPackageName().equals(r.activityInfo.packageName);
        } catch (Throwable e) { return false; }
    }

    private void askDefaultHome() {
        new AlertDialog.Builder(this)
                .setTitle(I18n.t(this, "title_home_mode"))
                .setMessage(I18n.t(this, "home_mode_msg"))
                .setPositiveButton(I18n.t(this, "row_home"), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        try { startActivity(new Intent(Settings.ACTION_HOME_SETTINGS)); }
                        catch (Throwable e) { TopBar.home(Main.this); }
                    }
                })
                .setNegativeButton(I18n.t(this, "btn_skip"), null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        TopBar.init(this, new TopBar.Listener() {
            public void page(int p) { onPage(p); }
        });
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);   // 打开后默认不锁屏
        clock();
        h.removeCallbacks(ticker);
        h.postDelayed(ticker, 30000);
        boolean nowLoc = hasLoc();
        if (nowLoc && !hadLoc) {
            hadLoc = true;
            Weather.refresh(this, weatherListener);
        } else {
            hadLoc = nowLoc;
            Weather.load(this, weatherListener);
        }
        if (settingsOpen) {
            TopBar.hide();
            if (overlayRow != null) overlayRow.view.setVisibility(TopBar.can(this) ? View.GONE : View.VISIBLE);
            if (homeRow != null) homeRow.set(homeSummary());
        } else TopBar.show(this);
    }

    @Override
    public void onConfigurationChanged(android.content.res.Configuration c) {
        super.onConfigurationChanged(c);
        TopBar.hide();       // 旋转后按新尺寸与方向重建悬浮条
        build();
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        if (i != null && Intent.ACTION_MAIN.equals(i.getAction()) && i.hasCategory(Intent.CATEGORY_HOME)) {
            settingsOpen = false;
            TopBar.reset();
            build();
        }
    }

    @Override
    public void onBackPressed() {
        if (settingsOpen) {          // 设置页按返回键回到应用首页，而不是退出应用
            settingsOpen = false;
            build();
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onPause() {
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        h.removeCallbacks(ticker);
        try { unregisterReceiver(timeReceiver); } catch (Throwable ignored) { }
        TopBar.init(getApplicationContext(), null);
        super.onDestroy();
    }

    /** 悬浮条点击/滑动回调：0 回本应用首页，1 启动音乐 App，2 启动地图 App。 */
    private void onPage(int p) {
        if (p == TopBar.HOME) {
            settingsOpen = false;
            build();
            TopBar.home(this);
            return;
        }
        if (settingsOpen) { settingsOpen = false; build(); }
        String pkg = Prefs.resolve(this, p);
        if (pkg == null) {
            toast(I18n.t(this, p == TopBar.MUSIC ? "toast_no_music" : "toast_no_map"));
            return;
        }
        try {
            Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
            if (i == null) { toast(I18n.t(this, "toast_no_app") + pkg); return; }
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            startActivity(i);
        } catch (Throwable e) {
            toast(I18n.t(this, "toast_no_app") + pkg);
        }
    }

    private void build() {
        final int keepScroll = settingsOpen && root.getChildAt(0) instanceof ScrollView
                ? ((ScrollView) root.getChildAt(0)).getScrollY() : 0;
        root.removeAllViews();
        timeTv = dateTv = cityTv = weatherTv = null;
        bgIv = null;
        settingsScroll = null;
        langRow = musicRow = mapRow = bgRow = restoreRow = swipeRow =
                orientRow = barPosRow = overlayRow = homeRow = null;
        if (settingsOpen) {
            TopBar.hide();
            buildSettings();
            final ScrollView sc = settingsScroll;
            if (keepScroll > 0 && sc != null) {
                sc.post(new Runnable() {
                    public void run() { sc.scrollTo(0, keepScroll); }
                });
            }
        } else {
            buildHome();
            TopBar.show(this);
        }
        clock();
        Weather.load(this, weatherListener);
    }

    private void showWeather(Weather.Now n) {
        if (cityTv != null) cityTv.setText(n == null || n.city == null ? "" : n.city);
        if (weatherTv != null) weatherTv.setText(n == null ? "" : n.temp + "°C  " + n.desc);
    }

    private float dp() { return getResources().getDisplayMetrics().density; }

    private TextView label(String s, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        return t;
    }

    private GradientDrawable rounded(int color, float dpRadius, boolean stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dpRadius * dp());
        if (stroke) g.setStroke(1, CYAN_DIM);
        return g;
    }

    /** 首页：背景图铺满 + 科技 HUD 网格，内容垂直居中，横屏也完整显示时间、日期、城市与温度。 */
    private void buildHome() {
        float d = dp();
        boolean land = getResources().getConfiguration().orientation
                == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        bgIv = new ImageView(this);
        bgIv.setScaleType(ImageView.ScaleType.CENTER_CROP);   // 居中保持比例，裁剪铺满整个屏幕
        root.addView(bgIv, new FrameLayout.LayoutParams(-1, -1));
        applyBackground(bgIv);
        root.addView(new HudView(this), new FrameLayout.LayoutParams(-1, -1));

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        int barGap = (int) ((Prefs.barPos(this) == 1 ? 56 : 48) * d);
        box.setPadding(0, barGap, 0, barGap);

        TextView brand = label(I18n.t(this, "brand"), land ? 11 : 12, CYAN, true);
        brand.setLetterSpacing(0.35f);
        brand.setGravity(Gravity.CENTER);
        brand.setShadowLayer(6, 0, 0, 0x8822E3FF);
        box.addView(brand);

        timeTv = label("", land ? 56 : 72, TEXT, true);
        timeTv.setTypeface(Typeface.MONOSPACE);
        timeTv.setGravity(Gravity.CENTER);
        timeTv.setSingleLine(true);   // 永不折行或截断「10:59」
        timeTv.setShadowLayer(12, 0, 0, 0x6622E3FF);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.topMargin = (int) ((land ? 4 : 8) * d);
        box.addView(timeTv, tlp);

        View divider = new View(this);
        divider.setBackgroundColor(CYAN_DIM);
        box.addView(divider, new LinearLayout.LayoutParams((int) (160 * d), Math.max(1, (int) d)));

        dateTv = label("", land ? 16 : 18, MUTED, false);
        dateTv.setGravity(Gravity.CENTER);
        dateTv.setShadowLayer(4, 0, 1, 0x88000000);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-2, -2);
        dlp.topMargin = (int) ((land ? 8 : 14) * d);
        box.addView(dateTv, dlp);

        cityTv = label("", land ? 16 : 18, CYAN, true);
        cityTv.setGravity(Gravity.CENTER);
        cityTv.setShadowLayer(6, 0, 0, 0x6622E3FF);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-2, -2);
        clp.topMargin = (int) ((land ? 10 : 20) * d);
        box.addView(cityTv, clp);

        weatherTv = label("", land ? 20 : 24, TEXT, false);
        weatherTv.setGravity(Gravity.CENTER);
        weatherTv.setShadowLayer(4, 0, 1, 0x88000000);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(-2, -2);
        wlp.topMargin = (int) ((land ? 4 : 6) * d);
        box.addView(weatherTv, wlp);

        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(-1, -2);
        blp.gravity = Gravity.CENTER;
        root.addView(box, blp);
        box.post(new Runnable() { public void run() { fitTime(); } });

        root.addView(hudButton(I18n.t(this, "btn_settings"), Gravity.TOP | Gravity.RIGHT,
                (int) (16 * d), (int) (60 * d), new View.OnClickListener() {
                    public void onClick(View v) { settingsOpen = true; build(); }
                }));

        root.addView(hudButton(I18n.t(this, "btn_refresh"), Gravity.TOP | Gravity.RIGHT,
                (int) (116 * d), (int) (60 * d), new View.OnClickListener() {
                    public void onClick(View v) {
                        toast(I18n.t(Main.this, "toast_refresh"));
                        Weather.refresh(Main.this, weatherListener);
                    }
                }));

        root.addView(hudButton(I18n.t(this, "btn_quit"), Gravity.TOP | Gravity.LEFT,
                (int) (16 * d), (int) (60 * d), new View.OnClickListener() {
                    public void onClick(View v) { quit(); }
                }));
    }

    private TextView hudButton(String text, int gravity, int margin, int topMargin, View.OnClickListener click) {
        float d = dp();
        TextView t = label(text, 15, TEXT, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(rounded(0x33000000, 8, true));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams((int) (92 * d), (int) (42 * d), gravity);
        if ((gravity & Gravity.RIGHT) == Gravity.RIGHT) lp.rightMargin = margin;
        else lp.leftMargin = margin;
        lp.topMargin = topMargin;
        t.setLayoutParams(lp);
        t.setOnClickListener(click);
        return t;
    }

    /** 关闭应用；作为普通应用使用时回到系统桌面。 */
    private void quit() {
        TopBar.hide();
        if (!isDefaultHome()) {
            try {
                startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (Throwable ignored) { }
        }
        finish();
    }

    private java.io.File bgFile() { return new java.io.File(getFilesDir(), "background.jpg"); }

    /** 从相册读取图片并降采样，配合 CENTER_CROP 保持比例铺满屏幕。 */
    private void applyBackground(ImageView iv) {
        if (iv == null) return;
        java.io.File f = bgFile();
        if (!f.exists()) { iv.setVisibility(View.GONE); return; }
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getAbsolutePath(), o);
            int max = Math.max(getResources().getDisplayMetrics().widthPixels,
                    getResources().getDisplayMetrics().heightPixels);
            int scale = 1;
            while (Math.max(o.outWidth, o.outHeight) / scale > max * 2) scale *= 2;
            o.inJustDecodeBounds = false;
            o.inSampleSize = scale;
            iv.setImageBitmap(BitmapFactory.decodeFile(f.getAbsolutePath(), o));
            iv.setVisibility(View.VISIBLE);
        } catch (Throwable e) { iv.setVisibility(View.GONE); }
    }

    private void pickBackground() {
        try {
            Intent i = new Intent(Intent.ACTION_PICK, android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            i.setType("image/*");
            startActivityForResult(i, REQ_BG);
        } catch (Throwable e) {
            try {
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.setType("image/*");
                startActivityForResult(i, REQ_BG);
            } catch (Throwable ignored) { toast(I18n.t(this, "toast_no_gallery")); }
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_BG && res == RESULT_OK && data != null && data.getData() != null) {
            try {
                java.io.InputStream in = getContentResolver().openInputStream(data.getData());
                java.io.FileOutputStream out = new java.io.FileOutputStream(bgFile());
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                out.close();
                in.close();
                toast(I18n.t(this, "toast_bg_ok"));
            } catch (Throwable e) { toast(I18n.t(this, "toast_bg_fail")); }
        }
        if (settingsOpen) refreshBgRows();
    }

    private String bgSummary() {
        return I18n.t(this, bgFile().exists() ? "val_bg_set" : "val_bg_pick");
    }

    private void refreshBgRows() {
        if (bgRow != null) bgRow.set(bgSummary());
        if (restoreRow != null) restoreRow.view.setVisibility(bgFile().exists() ? View.VISIBLE : View.GONE);
        applyBackground(bgIv);
    }

    private String versionName() {
        try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; }
        catch (Throwable e) { return "?"; }
    }

    /** 时钟按宽度与可用高度共同收缩，既不截断时间也不把温度挤出横屏。 */
    private void fitTime() {
        if (timeTv == null) return;
        float d = dp();
        boolean land = getResources().getConfiguration().orientation
                == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        float base = land ? 56f : 72f;
        int availW = getResources().getDisplayMetrics().widthPixels - (int) (32 * d);
        int barGap = (int) ((Prefs.barPos(this) == 1 ? 56 : 48) * d);
        int otherH = 0;
        if (timeTv.getParent() instanceof LinearLayout) {
            LinearLayout box = (LinearLayout) timeTv.getParent();
            for (int i = 0; i < box.getChildCount(); i++) {
                View v = box.getChildAt(i);
                if (v == timeTv) continue;
                LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) v.getLayoutParams();
                otherH += v.getMeasuredHeight() + lp.topMargin + lp.bottomMargin;
            }
        }
        int availH = getResources().getDisplayMetrics().heightPixels - 2 * barGap - otherH;
        if (availW <= 0 || availH <= 0) return;
        timeTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, base);
        float w = Math.max(timeTv.getPaint().measureText("88:88"),
                timeTv.getPaint().measureText(timeTv.getText().toString()));
        float sp = base;
        if (w > availW) sp *= availW / w;
        timeTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        android.graphics.Paint.FontMetrics fm = timeTv.getPaint().getFontMetrics();
        float lineH = fm.descent - fm.ascent;
        if (lineH > availH) sp *= availH / lineH;
        if (sp < 24f) sp = 24f;
        timeTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
    }

    private void clock() {
        if (timeTv == null) return;
        Date now = new Date();
        boolean h24 = DateFormat.is24HourFormat(this);
        timeTv.setText(new SimpleDateFormat(h24 ? "HH:mm" : "h:mm a", Locale.getDefault()).format(now));
        dateTv.setText(new SimpleDateFormat(I18n.t(this, "date_pattern"),
                I18n.lang(this) == I18n.EN ? Locale.US : Locale.CHINA).format(now));
        fitTime();
    }

    /** 设置页：带常显滚动条，每项点击只更新该行，不重建整页、不跳回顶部。 */
    private void buildSettings() {
        float d = dp();
        ScrollView sc = new ScrollView(this);
        sc.setVerticalScrollBarEnabled(true);
        sc.setScrollbarFadingEnabled(false);
        settingsScroll = sc;
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding((int) (24 * d), (int) (32 * d), (int) (24 * d), (int) (24 * d));

        TextView title = label(I18n.t(this, "title_settings"), 26, TEXT, true);
        col.addView(title);
        View accent = new View(this);
        accent.setBackgroundColor(CYAN);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams((int) (64 * d), Math.max(2, (int) (2 * d)));
        alp.topMargin = (int) (6 * d);
        col.addView(accent, alp);

        langRow = addRow(col, I18n.t(this, "row_lang"), langSummary(), new View.OnClickListener() {
            public void onClick(View v) { pickLanguage(); }
        });
        musicRow = addRow(col, I18n.t(this, "row_music"), appSummary(Prefs.MUSIC), new View.OnClickListener() {
            public void onClick(View v) { pick(Prefs.MUSIC, false, null); }
        });
        mapRow = addRow(col, I18n.t(this, "row_map"), appSummary(Prefs.MAP), new View.OnClickListener() {
            public void onClick(View v) { pick(Prefs.MAP, false, null); }
        });
        bgRow = addRow(col, I18n.t(this, "row_bg"), bgSummary(), new View.OnClickListener() {
            public void onClick(View v) { pickBackground(); }
        });
        restoreRow = addRow(col, I18n.t(this, "row_restore"), I18n.t(this, "val_restore"),
                new View.OnClickListener() {
                    public void onClick(View v) { bgFile().delete(); refreshBgRows(); }
                });
        restoreRow.view.setVisibility(bgFile().exists() ? View.VISIBLE : View.GONE);

        boolean swipe = Prefs.get(this).getBoolean(Prefs.KEY_SWIPE, true);
        swipeRow = addRow(col, I18n.t(this, "row_swipe"), onOff(swipe), new View.OnClickListener() {
            public void onClick(View v) {
                android.content.SharedPreferences p = Prefs.get(Main.this);
                boolean next = !p.getBoolean(Prefs.KEY_SWIPE, true);
                p.edit().putBoolean(Prefs.KEY_SWIPE, next).apply();
                swipeRow.set(onOff(next));
            }
        });
        orientRow = addRow(col, I18n.t(this, "row_orient"), Prefs.orientationLabel(this), new View.OnClickListener() {
            public void onClick(View v) {
                Prefs.get(Main.this).edit().putInt(Prefs.KEY_ORIENT, (Prefs.orientation(Main.this) + 1) % 3).apply();
                orientRow.set(Prefs.orientationLabel(Main.this));
                setRequestedOrientation(TopBar.orientation(Main.this));
                TopBar.hide();
            }
        });
        barPosRow = addRow(col, I18n.t(this, "row_bar_pos"), Prefs.barPosLabel(this), new View.OnClickListener() {
            public void onClick(View v) {
                Prefs.get(Main.this).edit().putInt(Prefs.KEY_BAR_POS, (Prefs.barPos(Main.this) + 1) % 3).apply();
                barPosRow.set(Prefs.barPosLabel(Main.this));
                TopBar.hide();
            }
        });
        overlayRow = addRow(col, I18n.t(this, "row_overlay"), I18n.t(this, "val_tap_open"),
                new View.OnClickListener() {
                    public void onClick(View v) { TopBar.ask(Main.this); }
                });
        overlayRow.view.setVisibility(TopBar.can(this) ? View.GONE : View.VISIBLE);

        homeRow = addRow(col, I18n.t(this, "row_home"), homeSummary(), new View.OnClickListener() {
            public void onClick(View v) { askDefaultHome(); }
        });
        addRow(col, I18n.t(this, "row_version"), versionName(), null);
        addRow(col, I18n.t(this, "row_source"), I18n.t(this, "val_sources"), null);

        TextView back = label(I18n.t(this, "btn_back"), 16, TEXT, true);
        back.setGravity(Gravity.CENTER);
        back.setBackground(rounded(0xFF123A56, 8, true));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, (int) (48 * d));
        blp.topMargin = (int) (20 * d);
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { settingsOpen = false; build(); }
        });
        col.addView(back, blp);
        sc.addView(col, new ScrollView.LayoutParams(-1, -2));
        root.addView(sc, new FrameLayout.LayoutParams(-1, -1));
    }

    private String langName() {
        return I18n.lang(this) == I18n.EN ? "English" : "中文";
    }

    private String langSummary() {
        return langName() + " · " + I18n.t(this, "val_tap_switch");
    }

    private String onOff(boolean v) { return I18n.t(this, v ? "val_on" : "val_off"); }

    private String homeSummary() {
        return I18n.t(this, isDefaultHome() ? "val_home_yes" : "val_tap_set");
    }

    private String appSummary(int which) {
        String s = Prefs.chosen(this, which);
        if (s != null) return Prefs.label(this, s);
        String auto = Prefs.auto(this, which);
        return auto != null ? I18n.t(this, "val_auto_app") + Prefs.label(this, auto)
                : I18n.t(this, "val_none");
    }

    private Row addRow(LinearLayout parent, String title, String value, View.OnClickListener click) {
        float d = dp();
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding((int) (18 * d), (int) (14 * d), (int) (18 * d), (int) (14 * d));
        row.setBackground(rounded(CARD, 10, true));
        row.addView(label(title, 17, TEXT, true));
        TextView val = label(value, 13, MUTED, false);
        row.addView(val);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = (int) (14 * d);
        row.setOnClickListener(click);
        parent.addView(row, lp);
        return new Row(row, val);
    }

    /** 设置中的语言选择：两个大按钮，避免系统列表弹窗在部分设备上不显示选项。 */
    private void pickLanguage() {
        float d = dp();
        final LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding((int) (16 * d), (int) (8 * d), (int) (16 * d), (int) (8 * d));
        String[] names = {"中文", "English"};
        for (int i = 0; i < 2; i++) {
            final int w = i;
            TextView btn = label(names[i], 20, TEXT, true);
            btn.setGravity(Gravity.CENTER);
            btn.setPadding((int) (12 * d), (int) (18 * d), (int) (12 * d), (int) (18 * d));
            btn.setBackground(rounded(w == 0 ? 0xFF123A56 : CARD, 10, true));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = (int) (10 * d);
            btn.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    Prefs.get(Main.this).edit().putInt(Prefs.KEY_LANG, w == 0 ? I18n.ZH : I18n.EN).apply();
                    if (langRow != null) langRow.set(langSummary());
                    build();
                    Weather.refresh(Main.this, weatherListener);
                }
            });
            box.addView(btn, lp);
        }
        new AlertDialog.Builder(this)
                .setTitle(I18n.t(this, "row_lang"))
                .setView(box)
                .setNegativeButton(I18n.t(this, "btn_cancel"), null)
                .show();
    }

    /** 选择音乐或地图 App；wizard 为 true 时跳过按钮也进入下一步。 */
    private void pick(final int which, boolean wizard, final Runnable after) {
        final List<Prefs.Item> items = Prefs.apps(this, which);
        String[] names = new String[items.size() + 1];
        names[0] = I18n.t(this, "pick_auto");
        for (int i = 0; i < items.size(); i++) names[i + 1] = items.get(i).label;
        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(I18n.t(this, which == Prefs.MUSIC ? "pick_music" : "pick_map"))
                .setItems(names, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        if (w == 0) Prefs.get(Main.this).edit().remove(Prefs.key(which)).apply();
                        else Prefs.get(Main.this).edit().putString(Prefs.key(which), items.get(w - 1).pkg).apply();
                        if (which == Prefs.MUSIC) {
                            if (musicRow != null) musicRow.set(appSummary(Prefs.MUSIC));
                        } else {
                            if (mapRow != null) mapRow.set(appSummary(Prefs.MAP));
                        }
                        if (after != null) after.run();
                    }
                })
                .setNegativeButton(I18n.t(this, wizard ? "btn_skip" : "btn_cancel"),
                        wizard ? new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w) { if (after != null) after.run(); }
                        } : null);
        if (wizard) b.setOnCancelListener(new DialogInterface.OnCancelListener() {
            public void onCancel(DialogInterface d) { if (after != null) after.run(); }
        });
        b.show();
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
}
