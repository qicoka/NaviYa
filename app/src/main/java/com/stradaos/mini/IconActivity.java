package com.stradaos.mini;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/**
 * Entrada visible en el cajón de aplicaciones del carro. Es una Activity normal (sin CATEGORY_HOME),
 * así que los launchers que ocultan las apps de escritorio sí la muestran. Abre Main y se cierra.
 */
public class IconActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        try {
            startActivity(new Intent(this, Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Throwable ignored) { }
        finish();
    }
}
