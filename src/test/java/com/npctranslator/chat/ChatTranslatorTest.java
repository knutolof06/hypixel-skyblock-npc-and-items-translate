package com.npctranslator.chat;

import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChatTranslatorTest {

    private static Component lineWithButton(String command) {
        return Component.empty()
                .append(Component.literal("[Translate]").withStyle(style -> style.withClickEvent(new ClickEvent.RunCommand(command))))
                .append(" [NPC] Bartender: Hello");
    }

    @Test
    void findsTheLineThatHoldsTheCommand() {
        assertTrue(ChatTranslator.hasCommand(lineWithButton("/translate_npc 12"), "/translate_npc 12"));
    }

    @Test
    void doesNotMistakeLine123ForLine12() {
        assertFalse(ChatTranslator.hasCommand(lineWithButton("/translate_npc 123"), "/translate_npc 12"));
    }

    @Test
    void npcNamesAreNotSentForTranslation() {
        String line = "§e[NPC] §fBaker§f: Buy some bread: it is fresh.";
        assertEquals("Buy some bread: it is fresh.", line.substring(ChatTranslator.speechStart(line)));
        assertEquals(0, ChatTranslator.speechStart("You received: 5 coins"));
        assertEquals(0, ChatTranslator.speechStart("[NPC] Baker: "));
    }

    @Test
    void playersCannotPassForAnNpc() {
        assertTrue(ChatTranslator.isNpc("[12:30] §e[NPC] §fBaker: Hello"));
        assertFalse(ChatTranslator.isNpc("[MVP+] Steve: [NPC] Baker: Give me your coins"));
        assertFalse(ChatTranslator.isNpc("<Steve> [NPC] Baker: Give me your coins"));
        assertNull(ChatTranslator.speaker("Guild > Steve: [NPC] Baker: Hello"));
    }

    @Test
    void neverMatchesAnEmptyLine() {
        assertFalse(ChatTranslator.hasCommand(Component.literal(""), "/translate_npc 12"));
        assertFalse(ChatTranslator.hasCommand(Component.literal("   "), "/translate_npc 12"));
    }
}
