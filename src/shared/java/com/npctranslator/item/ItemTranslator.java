package com.npctranslator.item;

import com.npctranslator.NPCTranslatorClient;
import com.npctranslator.chatbubble.ChatBubbleManager;
import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.TranslationProvider;
import com.npctranslator.text.ColorCodes;
import com.npctranslator.text.NumberTemplate;
import com.npctranslator.text.Sentences;
import com.npctranslator.translate.TranslateException;
import com.npctranslator.translate.TranslationDictionary;
import com.npctranslator.translate.Translator;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Translates the tooltip under the cursor. Everything here except the request runs on the render thread. */
public final class ItemTranslator {

    private static final int REMEMBERED = 300;
    /** How long the cursor must rest on an item before automatic translation spends a request. */
    private static final int HOVER_TICKS = 6;
    /** Lines that keep changing in ways the dictionary cannot reuse are refreshed this often at most. */
    private static final int REQUEST_GAP_TICKS = 40;
    /** Joined sentences are broken again where the tooltip ended before, but not narrower than this. */
    private static final int MIN_WIDTH = 140;
    private static final String FOOTER = "npctranslator.tooltip.";

    private static final class Seen {
        TranslationProvider provider;
        boolean reverted;
        boolean pending;
        TranslateException error;
        final Set<String> asked = new HashSet<>();
        long hoverStart;
        long lastRequest = -REQUEST_GAP_TICKS;
        long lastSeen = -10;
    }

    private static final Map<String, Seen> ENTRIES = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Seen> eldest) {
            return size() > REMEMBERED;
        }
    };

    private static long tick;
    private static TranslationProvider pressed;
    private static boolean revertPressed;
    private static long pressedAt;

    private ItemTranslator() {
    }

    /** Called once per tick with the key that went down since the last tick, if any. */
    public static void tick(TranslationProvider nowPressed, boolean nowReverted) {
        tick++;
        if (nowPressed != null || nowReverted) {
            pressed = nowPressed;
            revertPressed = nowReverted;
            pressedAt = tick;
        } else if (tick - pressedAt > 2) {
            // Below 20 FPS a press has to outlive the tick it arrived in to reach a frame.
            pressed = null;
            revertPressed = false;
        }
    }

    public static void forgetAll() {
        ENTRIES.clear();
    }

    public static List<Component> onTooltip(List<Component> tooltip) {
        ModConfig config = ModConfig.INSTANCE;
        if (!config.enabled || tooltip.isEmpty() || !Minecraft.getInstance().isSameThread() || isOurs(tooltip)) return tooltip;

        Translator.Target target = NPCTranslatorClient.target();
        List<String> lines = new ArrayList<>(tooltip.size());
        StringBuilder key = new StringBuilder(target.code());
        for (Component line : tooltip) {
            String coded = ColorCodes.write(line);
            lines.add(coded);
            key.append('\n').append(NumberTemplate.of(coded).text());
        }
        if (key.length() < 12) return tooltip;

        Seen entry = ENTRIES.computeIfAbsent(key.toString(), k -> new Seen());
        if (tick - entry.lastSeen > 2) entry.hoverStart = tick;
        entry.lastSeen = tick;
        handleKeys(entry, config);

        List<Component> shown = entry.provider == null ? new ArrayList<>(tooltip) : translate(tooltip, lines, entry, target);
        addFooter(shown, entry, config);
        return shown;
    }

    /** The tooltip as far as it is translated. Asks for the rest. */
    private static List<Component> translate(List<Component> tooltip, List<String> lines, Seen entry, Translator.Target target) {
        ModConfig config = ModConfig.INSTANCE;
        Font font = Minecraft.getInstance().font;
        int width = Math.max(MIN_WIDTH, tooltip.stream().mapToInt(font::width).max().orElse(0));
        List<List<String>> groups = config.joinSentences ? Sentences.group(lines, Sentences.TOOLTIP) : lines.stream().map(List::of).toList();
        List<Component> shown = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        int at = 0;
        for (List<String> group : groups) {
            List<Component> originals = tooltip.subList(at, at + group.size());
            String text = group.size() == 1 ? group.get(0) : Sentences.join(group);
            String translated = text.isBlank() ? null : TranslationDictionary.get(text, target.code(), entry.provider);
            if (translated == null) {
                shown.addAll(originals);
                if (!text.isBlank() && !entry.asked.contains(text)) missing.add(text);
            } else if (group.size() == 1) {
                shown.add(ColorCodes.read(translated));
            } else {
                shown.addAll(Sentences.wrap(font, ColorCodes.read(translated), width));
            }
            // The name is what a player has to look for. All of the original would not fit on the screen.
            if (at == 0 && config.showOriginal && translated != null) {
                shown.add(Component.literal(ChatBubbleManager.stripColor(text)).withStyle(ChatFormatting.DARK_GRAY));
            }
            at += group.size();
        }
        boolean mayAsk = !entry.pending && entry.error == null && tick - entry.lastRequest >= REQUEST_GAP_TICKS;
        if (!missing.isEmpty() && mayAsk) request(entry, missing, target);
        return shown;
    }

    private static boolean isOurs(List<Component> tooltip) {
        for (int i = tooltip.size() - 1; i >= 0; i--) {
            if (tooltip.get(i).getContents() instanceof TranslatableContents contents && contents.getKey().startsWith(FOOTER)) return true;
        }
        return false;
    }

    private static void handleKeys(Seen entry, ModConfig config) {
        if (pressed != null && config.itemEnabled(pressed)) {
            if (entry.provider == pressed && entry.error == null) {
                revert(entry);
            } else {
                entry.provider = pressed;
                entry.reverted = false;
                entry.error = null;
                entry.asked.clear();
                entry.lastRequest = tick - REQUEST_GAP_TICKS;
            }
            pressed = null;
        }
        if (revertPressed) {
            revert(entry);
            revertPressed = false;
        }
        boolean resting = tick - entry.hoverStart >= HOVER_TICKS;
        if (config.autoTranslateItems && config.enableGoogleItem && resting && entry.provider == null && !entry.reverted) {
            entry.provider = TranslationProvider.GOOGLE;
        }
    }

    private static void revert(Seen entry) {
        entry.provider = null;
        entry.error = null;
        entry.reverted = true;
    }

    private static void request(Seen entry, List<String> lines, Translator.Target target) {
        TranslationProvider provider = entry.provider;
        entry.pending = true;
        entry.lastRequest = tick;
        NPCTranslatorClient.work(provider, () -> {
            TranslateException failure = null;
            try {
                List<String> translated = NPCTranslatorClient.TRANSLATOR.itemLines(lines, target, provider);
                for (int i = 0; i < lines.size(); i++) {
                    TranslationDictionary.put(lines.get(i), translated.get(i), target.code(), provider);
                }
                if (translated.stream().allMatch(Objects::isNull)) {
                    failure = new TranslateException(TranslateException.Reason.FAILED, provider, "no usable lines");
                } else {
                    TranslationDictionary.save();
                }
            } catch (TranslateException e) {
                failure = e;
            }
            TranslateException result = failure;
            if (result != null) NPCTranslatorClient.LOGGER.warn("Item translation failed: {}", result.getMessage());
            Minecraft.getInstance().execute(() -> {
                entry.pending = false;
                if (entry.provider != provider) return;
                entry.asked.addAll(lines); // Lines the engine skipped are not asked for again.
                entry.error = result;
            });
        });
    }

    private static void addFooter(List<Component> tooltip, Seen entry, ModConfig config) {
        MutableComponent footer;
        if (entry.error != null) {
            footer = Component.translatable(FOOTER + "failed", NPCTranslatorClient.explain(entry.error))
                    .withStyle(ChatFormatting.RED);
        } else if (entry.provider != null && entry.pending) {
            footer = Component.translatable(FOOTER + "working", entry.provider.displayName, ".".repeat((int) (tick / 6 % 4)))
                    .withStyle(ChatFormatting.GRAY);
        } else if (entry.provider != null) {
            footer = Component.translatable(FOOTER + "done", entry.provider.displayName, keyName(NPCTranslatorClient.revertKey.getTranslatedKeyMessage()))
                    .withStyle(ChatFormatting.DARK_GRAY);
        } else {
            MutableComponent keys = Component.empty();
            boolean any = false;
            for (TranslationProvider provider : TranslationProvider.values()) {
                var mapping = NPCTranslatorClient.itemKeys.get(provider);
                if (!config.itemEnabled(provider) || !config.isReady(provider) || mapping.isUnbound()) continue;
                if (any) keys.append("  ");
                keys.append(keyName(mapping.getTranslatedKeyMessage()).withStyle(ChatFormatting.GRAY)).append(" " + provider.shortName);
                any = true;
            }
            if (!any) return;
            footer = Component.translatable(FOOTER + "keys", keys).withStyle(ChatFormatting.DARK_GRAY);
        }
        tooltip.add(Component.empty());
        tooltip.add(footer);
    }

    private static MutableComponent keyName(Component name) {
        return Component.literal(name.getString().toUpperCase(Locale.ROOT));
    }
}
