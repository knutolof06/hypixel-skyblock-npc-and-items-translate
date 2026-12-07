package com.npctranslator.chat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ReplyLineTest {

    @Test
    void onlyTheMessageIsTranslated() {
        assertArrayEquals(new String[]{"", "selam millet"}, ReplyLine.split("selam millet"));
        assertArrayEquals(new String[]{"/pc ", "geliyorum"}, ReplyLine.split("/pc geliyorum"));
        assertArrayEquals(new String[]{"/msg Steve ", "neredesin"}, ReplyLine.split("/msg Steve neredesin"));
    }

    @Test
    void otherCommandsAreLeftAlone() {
        assertNull(ReplyLine.split("/warp hub"));
        assertNull(ReplyLine.split("/msg Steve "));
        assertNull(ReplyLine.split("  "));
    }

    @Test
    void anAnswerCanNeverBecomeACommand() {
        assertEquals("op Steve", ReplyLine.clean("", " / /op\nSteve"));
        assertEquals("hello", ReplyLine.clean("", "§chello§"));
        assertEquals("op Steve", ReplyLine.clean("", "§a/§bop Steve"));
        assertEquals(256, ReplyLine.clean("/pc ", "a".repeat(400)).length());
    }
}
