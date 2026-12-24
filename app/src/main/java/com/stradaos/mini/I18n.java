package com.stradaos.mini;

import android.content.Context;
import java.util.HashMap;
import java.util.Map;

/**
 * 中英文界面文案表。切换语言只改一个偏好项，再重建当前页即可生效，
 * 不需要重启 Activity 或重新加载系统资源。
 */
final class I18n {
    static final int ZH = 0, EN = 1;

    private static final String[][] PAIRS = {
        {"tab_home",        "首页",                 "Home"},
        {"tab_music",       "音乐",                 "Music"},
        {"tab_map",         "地图",                 "Map"},
        {"brand",           "NAVIYA",               "NAVIYA"},
        {"btn_settings",    "设置",                 "Settings"},
        {"btn_refresh",     "刷新",                 "Refresh"},
        {"btn_quit",        "退出",                 "Exit"},
        {"btn_back",        "返回首页",             "Back to Home"},
        {"btn_cancel",      "取消",                 "Cancel"},
        {"btn_skip",        "稍后设置",             "Set later"},
        {"btn_done",        "完成",                 "Done"},
        {"title_settings",  "设置",                 "Settings"},
        {"title_home_mode", "桌面或应用",           "Launcher or App"},
        {"title_welcome",   "欢迎使用 NaviYa",      "Welcome to NaviYa"},
        {"wizard_title",    "初始化 NaviYa",        "Set up NaviYa"},
        {"wizard_lang",     "选择界面语言（中文 / English）", "Choose interface language (中文 / English)"},
        {"wizard_lang_hint","请选择界面语言，之后可在设置中随时修改", "Select interface language; you can change it later in Settings"},
        {"val_tap_switch",  "点此切换",             "Tap to switch"},
        {"wizard_music",    "选择音乐 App（可在设置中修改）", "Choose your music app (changeable in Settings)"},
        {"wizard_map",      "选择地图 App（可在设置中修改）", "Choose your map app (changeable in Settings)"},
        {"home_mode_msg",   "可以设为默认桌面（按 Home 键进入），也可以只当普通应用从图标打开；首页左上角「退出」可随时关闭。",
                            "Use as your default launcher (Home key) or open it from the app drawer. Tap Exit at the top left to close."},
        {"row_lang",        "界面语言",             "Language"},
        {"row_music",       "音乐 App",             "Music App"},
        {"row_map",         "地图 App",             "Map App"},
        {"row_bg",          "背景图片",             "Background Image"},
        {"row_restore",     "恢复默认背景",         "Reset Background"},
        {"row_swipe",       "顶部左右滑动",         "Swipe Bar Gesture"},
        {"row_orient",      "屏幕方向",             "Screen Orientation"},
        {"row_bar_pos",     "滑动条位置",           "Swipe Bar Position"},
        {"row_overlay",     "显示在其他应用上层",   "Display Over Other Apps"},
        {"row_home",        "设为默认桌面",         "Set as Default Launcher"},
        {"row_version",     "版本",                 "Version"},
        {"row_source",      "数据来源",             "Data Sources"},
        {"val_on",          "开",                   "On"},
        {"val_off",         "关",                   "Off"},
        {"val_auto",        "自动",                 "Auto"},
        {"val_landscape",   "横屏",                 "Landscape"},
        {"val_portrait",    "竖屏",                 "Portrait"},
        {"val_top",         "顶部",                 "Top"},
        {"val_middle",      "中间",                 "Middle"},
        {"val_bottom",      "底部",                 "Bottom"},
        {"val_bg_pick",     "从相册选择（保持比例铺满屏幕）", "Choose from gallery (fill screen, keep ratio)"},
        {"val_bg_set",      "已从相册选择（点此更换）",   "Selected from gallery (tap to replace)"},
        {"val_restore",     "点此删除相册图片",     "Tap to remove gallery image"},
        {"val_tap_open",    "点此开启",             "Tap to enable"},
        {"val_tap_set",     "点此设置",             "Tap to set"},
        {"val_home_yes",    "已是默认桌面",         "Already default launcher"},
        {"val_auto_app",    "自动：",               "Auto: "},
        {"val_none",        "未安装",               "Not installed"},
        {"val_sources",     "天气 Open-Meteo · 城市 BigDataCloud / OpenStreetMap",
                            "Weather by Open-Meteo · City by BigDataCloud / OpenStreetMap"},
        {"pick_music",      "选择音乐 App",         "Choose Music App"},
        {"pick_map",        "选择地图 App",         "Choose Map App"},
        {"pick_auto",       "自动（第一个已安装的应用）", "Auto (first installed app)"},
        {"toast_refresh",   "正在刷新天气和城市",   "Refreshing weather and city"},
        {"toast_bg_ok",     "背景已设置",           "Background updated"},
        {"toast_bg_fail",   "读取图片失败",         "Failed to read image"},
        {"toast_no_gallery","无法打开相册",         "Cannot open gallery"},
        {"toast_no_music",  "没有已安装的音乐应用", "No music app installed"},
        {"toast_no_map",    "没有已安装的地图应用", "No map app installed"},
        {"toast_no_app",    "应用无法打开: ",       "Cannot open app: "},
        {"wx_clear",        "晴",                   "Clear"},
        {"wx_partly",       "晴间多云",             "Partly cloudy"},
        {"wx_cloudy",       "多云",                 "Cloudy"},
        {"wx_overcast",     "阴",                   "Overcast"},
        {"wx_fog",          "雾",                   "Fog"},
        {"wx_drizzle",      "毛毛雨",               "Drizzle"},
        {"wx_rain",         "雨",                   "Rain"},
        {"wx_snow",         "雪",                   "Snow"},
        {"wx_showers",      "阵雨",                 "Showers"},
        {"wx_thunder",      "雷阵雨",               "Thunderstorm"},
        {"city_beijing",    "北京",                 "Beijing"},
        {"city_current",    "当前位置",             "Current location"},
        {"date_pattern",    "yyyy年M月d日 EEEE",    "EEE, MMM d, yyyy"}
    };

    private static final Map<String, String[]> DICT = new HashMap<String, String[]>();
    static {
        for (String[] p : PAIRS) DICT.put(p[0], new String[]{p[1], p[2]});
    }

    private I18n() { }

    static int lang(Context c) { return Prefs.get(c).getInt(Prefs.KEY_LANG, ZH); }

    static String t(Context c, String key) {
        String[] v = DICT.get(key);
        if (v == null) return key;
        return lang(c) == EN ? v[1] : v[0];
    }

    static String describeWeather(Context c, int code) {
        String key;
        if (code == 0) key = "wx_clear";
        else if (code == 1) key = "wx_partly";
        else if (code == 2) key = "wx_cloudy";
        else if (code == 3) key = "wx_overcast";
        else if (code == 45 || code == 48) key = "wx_fog";
        else if (code >= 51 && code <= 57) key = "wx_drizzle";
        else if (code >= 61 && code <= 67) key = "wx_rain";
        else if (code >= 71 && code <= 77) key = "wx_snow";
        else if (code >= 80 && code <= 82) key = "wx_showers";
        else if (code >= 95) key = "wx_thunder";
        else key = "wx_cloudy";
        return t(c, key);
    }
}
