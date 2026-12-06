package com.npctranslator.translate;

import com.npctranslator.config.ModConfig;

import java.util.Locale;

/** Turns a Minecraft locale such as "nds_de" into a code the translation engines know. */
public final class Languages {

    private Languages() {
    }

    public static Translator.Target target(ModConfig config, String gameLocale) {
        if (!config.useGameLanguage) {
            return new Translator.Target(config.targetLanguage.code, config.targetLanguage.englishName);
        }
        String code = codeFor(gameLocale);
        String english = Locale.forLanguageTag(code).getDisplayName(Locale.ENGLISH);
        return new Translator.Target(code, english + " (locale " + gameLocale + ")");
    }

    public static String codeFor(String gameLocale) {
        if (gameLocale == null || gameLocale.isBlank()) return "en";
        String locale = gameLocale.toLowerCase(Locale.ROOT).trim();
        return switch (locale) {
            case "zh_cn", "zh_hans" -> "zh-CN";
            case "zh_tw", "zh_hk", "zh_hant", "lzh" -> "zh-TW";
            case "pt_br" -> "pt-BR";
            case "fil_ph", "tl_ph" -> "tl";
            case "brb", "vls_be", "zea_nl", "li_li" -> "nl";
            case "bar_at", "gsw_ch", "nds_de", "ksh_de", "pfl_de", "bar", "fra_de", "ksh", "nds", "sxu" -> "de";
            case "szl_pl", "csb_pl", "szl" -> "pl";
            case "vec_it", "lmo_it", "scn_it", "nap_it", "fur_it", "pms_it" -> "it";
            case "ast_es", "an_es", "ext_es", "esan" -> "es";
            case "val_es" -> "ca";
            case "nb_no", "nn_no", "no_no" -> "no";
            default -> {
                int underscore = locale.indexOf('_');
                yield underscore > 0 ? locale.substring(0, underscore) : locale;
            }
        };
    }
}
