package com.npctranslator.translate;

import com.npctranslator.config.ModConfig.TranslationProvider;

/** A failed translation, with the reason the player needs to hear. Never carries a URL or key. */
public class TranslateException extends Exception {

    public enum Reason {
        NO_KEY("npctranslator.error.no_key"),
        BAD_KEY("npctranslator.error.api_key_invalid"),
        LIMIT("npctranslator.error.api_limit_exceeded"),
        NO_CREDIT("npctranslator.error.no_credit"),
        OFFLINE("npctranslator.error.offline"),
        FAILED("npctranslator.error.api_general");

        public final String key;

        Reason(String key) {
            this.key = key;
        }
    }

    public final Reason reason;
    public final TranslationProvider provider;

    public TranslateException(Reason reason, TranslationProvider provider, String detail) {
        super(provider + ": " + reason + (detail.isEmpty() ? "" : " (" + detail + ")"));
        this.reason = reason;
        this.provider = provider;
    }
}
