package com.npctranslator.chat;

import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.OpenRouterModel;
import com.npctranslator.config.ModConfig.TranslationProvider;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AllowanceTest {

    @Test
    void aServerCannotSpendWithoutEnd() {
        Allowance allowance = new Allowance();
        for (int i = 0; i < Allowance.LINES_A_MINUTE; i++) assertTrue(allowance.take(50, i));
        assertFalse(allowance.take(50, 1000));
        assertFalse(allowance.take(50, 59_999));
        assertTrue(allowance.take(50, 60_000));
        assertFalse(allowance.take(50, 60_000));
    }

    @Test
    void aVeryLongLineWaitsForThePlayer() {
        assertFalse(new Allowance().take(Allowance.LONGEST + 1, 0));
    }

    @Test
    void taskNotesNeverPickAPaidModelByThemselves() {
        ModConfig config = new ModConfig();
        config.setApiKey(TranslationProvider.OPENROUTER, "key");
        assertEquals(TranslationProvider.OPENROUTER, Quest.engine(config));
        config.openRouterModel = OpenRouterModel.QWEN4_35B;
        assertEquals(TranslationProvider.GOOGLE, Quest.engine(config));
        // Chosen for chat, so it is the player's own decision.
        config.chatTranslationProvider = TranslationProvider.OPENROUTER;
        assertEquals(TranslationProvider.OPENROUTER, Quest.engine(config));
    }
}
