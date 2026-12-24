package com.stradaos.mini;

import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Handler;
import android.os.Looper;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Clima ligero (Open-Meteo) + nombre de ciudad (reverse geocoding), con caché de 30 min. */
final class Weather {
    static final class Now {
        int temp;
        int code = -1;
        String desc;
        String city;
    }

    interface Listener { void on(Now n); }

    private static final long CACHE_MS = 30 * 60 * 1000L;
    private static long lastTry;
    private static Now memory;

    private Weather() { }

    static void load(final Context c, final Listener l) {
        android.content.SharedPreferences p = Prefs.get(c);
        long at = p.getLong(Prefs.KEY_WX_AT, 0);
        Now cached = null;
        if (p.contains(Prefs.KEY_WX_TEMP)) {
            cached = new Now();
            cached.temp = p.getInt(Prefs.KEY_WX_TEMP, 0);
            cached.code = p.getInt(Prefs.KEY_WX_CODE, -1);
            cached.desc = cached.code >= 0
                    ? I18n.describeWeather(c, cached.code)
                    : p.getString(Prefs.KEY_WX_DESC, "");
            cached.city = p.getString(Prefs.KEY_WX_CITY, "");
        }
        l.on(cached);
        if (System.currentTimeMillis() - at < CACHE_MS) return;
        if (System.currentTimeMillis() - lastTry < 5 * 60 * 1000L) return;
        lastTry = System.currentTimeMillis();

        final Context app = c.getApplicationContext();
        final Handler h = new Handler(Looper.getMainLooper());
        new Thread(new Runnable() {
            public void run() {
                Now n = fetch(app);
                if (n != null) {
                    memory = n;
                    Prefs.get(app).edit()
                            .putInt(Prefs.KEY_WX_TEMP, n.temp)
                            .putInt(Prefs.KEY_WX_CODE, n.code)
                            .putString(Prefs.KEY_WX_DESC, n.desc)
                            .putString(Prefs.KEY_WX_CITY, n.city)
                            .putLong(Prefs.KEY_WX_AT, System.currentTimeMillis())
                            .apply();
                } else {
                    n = memory;
                }
                final Now res = n;
                h.post(new Runnable() { public void run() { if (res != null) l.on(res); } });
            }
        }).start();
    }

    /** Fuerza una consulta inmediata ignorando la caché (botón de refresco / permiso recién dado). */
    static void refresh(final Context c, final Listener l) {
        lastTry = 0;
        memory = null;
        Prefs.get(c).edit().remove(Prefs.KEY_WX_AT).apply();
        load(c, l);
    }

    private static Now fetch(Context c) {
        double lat = 39.9042, lon = 116.4074;   // respaldo: 北京 / Beijing
        boolean hasLoc = false;
        Location loc = obtainLocation(c);
        if (loc != null) { lat = loc.getLatitude(); lon = loc.getLongitude(); hasLoc = true; }
        try {
            String u = String.format(Locale.US,
                    "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,weather_code&timezone=auto",
                    lat, lon);
            JSONObject cur = new JSONObject(get(u)).getJSONObject("current");
            Now n = new Now();
            n.temp = (int) Math.round(cur.getDouble("temperature_2m"));
            n.code = cur.optInt("weather_code", 0);
            n.desc = I18n.describeWeather(c, n.code);
            n.city = cityOf(lat, lon, hasLoc, c);
            return n;
        } catch (Throwable e) {
            return null;
        }
    }

    /** Última posición conocida o, si aún no hay, espera hasta 6 s a una nueva con el permiso ya concedido. */
    private static Location obtainLocation(Context c) {
        LocationManager lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) return null;
        Location loc = null;
        try { loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER); } catch (Throwable ignored) { }
        if (loc == null) try { loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER); } catch (Throwable ignored) { }
        if (loc != null) return loc;
        try {
            int granted = c.checkPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION,
                    android.os.Process.myPid(), android.os.Process.myUid());
            if (granted != PackageManager.PERMISSION_GRANTED) return null;
            String prov = lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
                    ? LocationManager.NETWORK_PROVIDER : LocationManager.GPS_PROVIDER;
            final CountDownLatch latch = new CountDownLatch(1);
            final Location[] got = new Location[1];
            android.location.LocationListener lis = new android.location.LocationListener() {
                public void onLocationChanged(Location l) { got[0] = l; latch.countDown(); }
                public void onStatusChanged(String p, int s, android.os.Bundle e) { }
                public void onProviderEnabled(String p) { }
                public void onProviderDisabled(String p) { latch.countDown(); }
            };
            lm.requestLocationUpdates(prov, 0, 0, lis, Looper.getMainLooper());
            latch.await(6, TimeUnit.SECONDS);
            lm.removeUpdates(lis);
            return got[0];
        } catch (Throwable e) {
            return null;
        }
    }

    /** Ciudad por coordenadas GPS (sin clave), en el idioma actual; si no hay GPS se usa el respaldo. */
    private static String cityOf(double lat, double lon, boolean hasLoc, Context c) {
        if (!hasLoc) return I18n.t(c, "city_beijing");
        String lg = I18n.lang(c) == I18n.EN ? "en" : "zh";
        String lgFull = I18n.lang(c) == I18n.EN ? "en-US" : "zh-CN";
        try {
            String u = String.format(Locale.US,
                    "https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=%.4f&longitude=%.4f&localityLanguage=%s",
                    lat, lon, lg);
            String city = firstNonEmpty(new JSONObject(get(u)), "city", "locality", "principalSubdivision");
            if (city.length() > 0) return city;
        } catch (Throwable ignored) { }
        try {
            String u = String.format(Locale.US,
                    "https://nominatim.openstreetmap.org/reverse?format=json&lat=%.4f&lon=%.4f&accept-language=%s",
                    lat, lon, lgFull);
            JSONObject addr = new JSONObject(get(u)).optJSONObject("address");
            if (addr != null) {
                String city = firstNonEmpty(addr, "city", "town", "county", "state");
                if (city.length() > 0) return city;
            }
        } catch (Throwable ignored) { }
        return I18n.t(c, "city_current");
    }

    private static String firstNonEmpty(JSONObject j, String... keys) {
        for (String k : keys) {
            String s = j.optString(k, "");
            if (s != null && s.trim().length() > 0) return s.trim();
        }
        return "";
    }

    private static String get(String u) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(u).openConnection();
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
            r.close();
            return sb.toString();
        } finally {
            conn.disconnect();
        }
    }
}
