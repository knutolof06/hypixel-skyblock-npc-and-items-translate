package com.npctranslator.item;

import com.npctranslator.NPCTranslatorClient;
import com.npctranslator.config.ModConfig.TranslationProvider;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.KeyMapping;

import java.util.Map;
import java.util.function.Predicate;

/** Key mappings do not fire while a screen is open, which is the only time items have tooltips. */
public final class ItemKeys {

    /** A held key repeats. Windows lets the first repeat wait up to a second. */
    private static final long REPEAT_MS = 1100;

    private static KeyMapping held;
    private static long heldAt;
    private static KeyMapping waiting;

    private ItemKeys() {
    }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, opened, width, height) -> {
            ScreenKeyboardEvents.afterKeyPress(opened).register((screen, event) -> press(find(key -> key.matches(event))));
            ScreenKeyboardEvents.afterKeyRelease(opened).register((screen, event) -> {
                if (held != null && held.matches(event)) held = null;
            });
            ScreenMouseEvents.afterMouseClick(opened).register((screen, event, consumed) -> {
                KeyMapping key = find(mapping -> mapping.matchesMouse(event));
                if (key != null) waiting = key;
                return consumed;
            });
        });
    }

    private static KeyMapping find(Predicate<KeyMapping> match) {
        if (match.test(NPCTranslatorClient.revertKey)) return NPCTranslatorClient.revertKey;
        return NPCTranslatorClient.itemKeys.values().stream().filter(match).findFirst().orElse(null);
    }

    private static void press(KeyMapping key) {
        if (key == null) return;
        long now = System.currentTimeMillis();
        boolean repeat = key == held && now - heldAt < REPEAT_MS;
        held = key;
        heldAt = now;
        if (!repeat) waiting = key;
    }

    /** The key press was a letter for a search box. Its character arrives right after the key itself. */
    public static void onTextTyped() {
        waiting = null;
    }

    public static void tick() {
        TranslationProvider provider = null;
        for (Map.Entry<TranslationProvider, KeyMapping> entry : NPCTranslatorClient.itemKeys.entrySet()) {
            if (entry.getValue() == waiting) provider = entry.getKey();
        }
        ItemTranslator.tick(provider, waiting != null && waiting == NPCTranslatorClient.revertKey);
        waiting = null;
    }
}
