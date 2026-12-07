package com.npctranslator.chatbubble;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChatBubbleTest {

    private static ChatBubble bubble(long duration) {
        return new ChatBubble("Baker", "Hello", duration, 0, 0, 0, -1, true, "1");
    }

    /** It is invisible in its first millisecond, and used to be thrown away for that. */
    @Test
    void aNewBubbleIsNotOver() {
        assertFalse(bubble(5000).isOver());
    }

    @Test
    void anOldOneIs() {
        assertTrue(bubble(-1).isOver());
    }
}
