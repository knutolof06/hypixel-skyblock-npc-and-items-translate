package com.npctranslator.chat;

import com.npctranslator.NPCTranslatorClient;
import com.npctranslator.config.ModConfig;
import com.npctranslator.mixin.ScreenInvoker;
import com.npctranslator.platform.Game;
import com.npctranslator.translate.TranslateException;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns what the player typed into English, in the chat box itself. Nothing is sent: the player
 * reads it and presses Enter, or asks again to get their own words back.
 */
public final class ReplyLine {

    private static final int LONGEST = 256;
    /** Commands that carry a message. The command, and the name after some of them, stay as they are. */
    private static final Pattern MESSAGE = Pattern.compile("(?s)(/(?:pc|gc|ac|oc|cc|r|reply|me|shout)\\s+|/(?:msg|w|tell|whisper|t|message)\\s+\\S+\\s+)?(.*)");

    private static String typed = "";
    private static String english = "";
    private static boolean working;

    private ReplyLine() {
    }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, opened, width, height) -> {
            if (!(opened instanceof ChatScreen)) return;
            ScreenKeyboardEvents.afterKeyPress(opened).register((screen, event) -> {
                if (NPCTranslatorClient.replyKey.matches(event)) press(screen);
            });
            if (!offered()) return;
            Component label = Component.literal(NPCTranslatorClient.target().code().toUpperCase(Locale.ROOT) + " > EN");
            int room = client.font.width(label) + 12;
            Button button = Button.builder(label, pressed -> press(opened)).bounds(width - room - 2, height - 32, room, 16)
                    .tooltip(Tooltip.create(Component.translatable("npctranslator.reply.hover", NPCTranslatorClient.replyKey.getTranslatedKeyMessage()))).build();
            ((ScreenInvoker) opened).npctranslator$add(button);
            // A clicked button keeps the keyboard, but the player wants to go on typing.
            ScreenEvents.afterTick(opened).register(screen -> {
                if (screen.getFocused() == button) screen.setFocused(box(screen));
            });
        });
    }

    private static boolean offered() {
        ModConfig config = ModConfig.INSTANCE;
        return config.enabled && config.replyButton && !NPCTranslatorClient.target().code().equals("en");
    }

    private static void press(Screen screen) {
        turnOver(box(screen));
    }

    private static EditBox box(Screen screen) {
        return (EditBox) screen.children().stream().filter(EditBox.class::isInstance).findFirst().orElseThrow();
    }

    private static void turnOver(EditBox box) {
        String text = box.getValue();
        if (working || !ModConfig.INSTANCE.enabled) return;
        if (!english.isEmpty() && text.equals(english)) {
            box.setValue(typed);
            english = "";
            return;
        }
        String[] parts = split(text);
        if (parts == null) return;
        ModConfig.TranslationProvider provider = ModConfig.INSTANCE.chatTranslationProvider;
        working = true;
        NPCTranslatorClient.work(provider, () -> {
            try {
                String answer = clean(parts[0], NPCTranslatorClient.TRANSLATOR.reply(parts[1], provider));
                Minecraft.getInstance().execute(() -> {
                    working = false;
                    // Whoever typed on in the meantime keeps what they typed.
                    if (!box.getValue().equals(text)) return;
                    typed = text;
                    english = answer;
                    box.setValue(answer);
                });
            } catch (TranslateException e) {
                Minecraft.getInstance().execute(() -> {
                    working = false;
                    Game.addChatLine(NPCTranslatorClient.explain(e).withStyle(ChatFormatting.RED));
                });
            }
        });
    }

    /** The command and the message after it, or null if there is nothing to translate. */
    static String[] split(String text) {
        Matcher matcher = MESSAGE.matcher(text);
        if (!matcher.matches()) return null;
        String command = matcher.group(1) == null ? "" : matcher.group(1);
        String message = matcher.group(2);
        return message.isBlank() || message.startsWith("/") ? null : new String[]{command, message};
    }

    /** Servers kick for a section sign, and a slash at the start would be a command nobody typed. */
    static String clean(String command, String answer) {
        String message = answer.replaceAll("§.?", "").replaceAll("[\\p{Cntrl}\\s]+", " ").strip();
        if (command.isEmpty()) message = message.replaceFirst("^[/\\s]+", "");
        String whole = command + message;
        return whole.length() > LONGEST ? whole.substring(0, LONGEST) : whole;
    }
}
