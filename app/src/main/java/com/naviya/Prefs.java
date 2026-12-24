package com.naviya;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import java.util.ArrayList;
import java.util.List;

/** Preferencias de las dos páginas de apps y listado de aplicaciones instaladas. */
final class Prefs {
    private Prefs() { }

    static final String NAME = "naviya";
    static final String KEY_LANG = "lang";       // 0 = 中文, 1 = English
    static final String KEY_SETUP = "setup_done";
    static final String KEY_MUSIC = "music_pkg";
    static final String KEY_MAP = "map_pkg";
    static final String KEY_SWIPE = "swipe";
    static final String KEY_ORIENT = "orient";   // 0 = 自动, 1 = 横屏, 2 = 竖屏
    static final String KEY_BAR_POS = "bar_pos"; // 0 = 顶部, 1 = 中间, 2 = 底部
    static final String KEY_WX_AT = "wx_at";
    static final String KEY_WX_TEMP = "wx_temp";
    static final String KEY_WX_CODE = "wx_code";
    static final String KEY_WX_DESC = "wx_desc"; // 旧版缓存兼容
    static final String KEY_WX_CITY = "wx_city";

    static final int MUSIC = 1, MAP = 2;

    // 国内常用音乐 App 置顶，其余本地播放器与海外 App 排在后面
    static final String[] MUSIC_LIST = {
        "com.luna.music", "com.tencent.qqmusic", "com.tencent.qqmusiccar",
        "com.netease.cloudmusic", "com.kugou.android", "com.kugou.android.auto",
        "cn.kuwo.player", "cmccwm.mobilemusic", "com.xs.fm.lite",
        "com.ximalaya.ting.android", "com.tencent.karaoke",
        "com.maxmpz.audioplayer", "com.spotify.music", "com.google.android.apps.youtube.music",
        "org.videolan.vlc", "in.krosbits.musicolet", "deezer.android.app", "com.amazon.mp3",
        "com.apple.android.music", "com.soundcloud.android", "com.google.android.youtube",
        "it.vfsfitvnm.vimusic", "com.zionhuang.music", "com.maxrave.simpmusic", "app.vitune.android"
    };

    // 国内常用地图/导航 App 置顶，其余海外 App 排在后面
    static final String[] MAP_LIST = {
        "com.autonavi.minimap", "com.autonavi.amapauto", "com.baidu.BaiduMap",
        "com.baidu.naviauto", "com.tencent.map", "com.autonavi.amapautoClone",
        "com.sogou.map.android.maps", "com.huawei.maps.app",
        "com.waze", "com.google.android.apps.maps", "com.google.android.apps.mapslite",
        "net.osmand", "net.osmand.plus", "app.organicmaps", "com.sygic.aura",
        "com.here.app.maps", "ru.yandex.yandexnavi", "com.tomtom.gplay.navapp"
    };

    static final class Item {
        final String pkg;
        final String label;
        final int pin;
        Item(String pkg, String label, int pin) { this.pkg = pkg; this.label = label; this.pin = pin; }
    }

    static SharedPreferences get(Context c) {
        return c.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    static String key(int which) { return which == MUSIC ? KEY_MUSIC : KEY_MAP; }

    static int orientation(Context c) { return get(c).getInt(KEY_ORIENT, 0); }

    static String orientationLabel(Context c) {
        int o = orientation(c);
        return I18n.t(c, o == 1 ? "val_landscape" : o == 2 ? "val_portrait" : "val_auto");
    }

    static int barPos(Context c) { return get(c).getInt(KEY_BAR_POS, 0); }

    static String barPosLabel(Context c) {
        int p = barPos(c);
        return I18n.t(c, p == 1 ? "val_middle" : p == 2 ? "val_bottom" : "val_top");
    }

    private static String[] candidates(int which) { return which == MUSIC ? MUSIC_LIST : MAP_LIST; }

    private static boolean installed(Context c, String pkg) {
        try { return c.getPackageManager().getLaunchIntentForPackage(pkg) != null; }
        catch (Throwable e) { return false; }
    }

    /** App elegida en Ajustes, solo si sigue instalada. */
    static String chosen(Context c, int which) {
        String s = get(c).getString(key(which), "");
        return s.length() > 0 && installed(c, s) ? s : null;
    }

    /** Primera app instalada de la lista de candidatos. */
    static String auto(Context c, int which) {
        for (String p : candidates(which)) if (installed(c, p)) return p;
        return null;
    }

    static String resolve(Context c, int which) {
        String s = chosen(c, which);
        return s != null ? s : auto(c, which);
    }

    static String label(Context c, String pkg) {
        try {
            PackageManager pm = c.getPackageManager();
            return String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)));
        } catch (Throwable e) { return pkg; }
    }

    /** Todas las apps lanzables, con los candidatos de la página primero. */
    static List<Item> apps(Context c, int which) {
        String[] cand = candidates(which);
        List<Item> pinned = new ArrayList<Item>();
        List<Item> rest = new ArrayList<Item>();
        List<String> seen = new ArrayList<String>();
        try {
            Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> list = c.getPackageManager().queryIntentActivities(q, 0);
            for (ResolveInfo r : list) {
                String pkg = r.activityInfo.packageName;
                if (seen.contains(pkg) || pkg.equals(c.getPackageName())) continue;
                seen.add(pkg);
                String lb = String.valueOf(r.loadLabel(c.getPackageManager()));
                int pin = -1;
                for (int i = 0; i < cand.length; i++) if (cand[i].equals(pkg)) { pin = i; break; }
                Item it = new Item(pkg, lb, pin);
                if (pin >= 0) pinned.add(it); else rest.add(it);
            }
        } catch (Throwable ignored) { }
        java.util.Collections.sort(pinned, new java.util.Comparator<Item>() {
            public int compare(Item a, Item b) { return a.pin - b.pin; }
        });
        java.util.Collections.sort(rest, new java.util.Comparator<Item>() {
            public int compare(Item a, Item b) { return a.label.compareToIgnoreCase(b.label); }
        });
        // 某些旧手机/精简系统查询不到 LAUNCHER，退回到候选包名表，保证一定有可选项
        if (pinned.isEmpty() && rest.isEmpty()) {
            for (int i = 0; i < cand.length; i++) {
                String pkg = cand[i];
                if (installed(c, pkg)) pinned.add(new Item(pkg, label(c, pkg), i));
            }
        }
        List<Item> out = new ArrayList<Item>();
        out.addAll(pinned);
        out.addAll(rest);
        return out;
    }
}
