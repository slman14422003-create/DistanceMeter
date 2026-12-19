package com.salman.distancemeter.util;

import android.content.Context;
import android.content.res.Configuration;

import java.util.Locale;

public final class LocaleHelper {

    private static final Locale SYSTEM_LOCALE = Locale.getDefault();

    private LocaleHelper() {
    }

    public static Context wrap(Context base) {
        String lang = new Prefs(base).getLanguage();
        if (Prefs.LANG_SYSTEM.equals(lang)) {
            Locale.setDefault(SYSTEM_LOCALE);
            return base;
        }
        Locale locale = Locale.forLanguageTag(lang);
        Locale.setDefault(locale);
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.setLocale(locale);
        config.setLayoutDirection(locale);
        return base.createConfigurationContext(config);
    }
}
