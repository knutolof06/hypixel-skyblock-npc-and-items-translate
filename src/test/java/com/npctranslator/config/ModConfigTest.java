package com.npctranslator.config;

import com.npctranslator.config.ModConfig.TranslationProvider;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModConfigTest {

    @Test
    void keysAndChoicesFromOldVersionsSurvive() {
        ModConfig config = ModConfig.fromJson("""
                {"hasSeenWelcomeScreen": true, "groqApiKey": "abc", "geminiApiKey": null, "chatTranslationProvider": "GROQ",
                 "groqModel": "A_MODEL_THAT_NO_LONGER_EXISTS", "ttsMode": "ALL_CHAT", "buttonPosition": "END",
                 "targetLanguage": "GERMAN", "ttsSpeed": 0.0, "chatBubbleDuration": 8, "chatBubbleMaxDistance": 500}""");
        assertTrue(config.hasSeenWelcomeScreen);
        assertEquals("abc", config.apiKey(TranslationProvider.GROQ));
        assertEquals("", config.apiKey(TranslationProvider.GEMINI));
        assertEquals(TranslationProvider.GROQ, config.chatTranslationProvider);
        assertEquals(ModConfig.TtsMode.ALL_CHAT, config.ttsMode);
        assertEquals(ModConfig.ButtonPosition.END, config.buttonPosition);
        assertEquals(ModConfig.TranslationLanguage.GERMAN, config.targetLanguage);
        assertEquals(8, config.chatBubbleDuration);
        assertEquals(32, config.chatBubbleMaxDistance);
        assertEquals(1.0f, config.ttsSpeed);
        assertNotNull(config.groqModel);
    }

    @Test
    void theLookIsOnlyAskedForOnce() {
        assertNull(ModConfig.fromJson("{\"hasSeenWelcomeScreen\": true}").design);
        assertNull(ModConfig.fromJson("{\"design\": \"A_LOOK_THAT_WAS_DROPPED\"}").design);
        assertEquals(ModConfig.Design.CHART, ModConfig.fromJson("{\"design\": \"CHART\"}").design);
    }

    @Test
    void everyEngineFitsOnItsCard() {
        for (TranslationProvider provider : TranslationProvider.values()) {
            assertTrue(ModConfig.models(provider).length <= 10, provider.name());
        }
    }
}
