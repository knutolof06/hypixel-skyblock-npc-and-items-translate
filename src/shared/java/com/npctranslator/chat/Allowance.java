package com.npctranslator.chat;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * How much of the player's money may be spent without a click. The server decides what appears in chat, and it could
 * write without end. Lines beyond this get the button, which only the player can press.
 */
final class Allowance {

    static final int LINES_A_MINUTE = 20;
    static final int LONGEST = 1000;
    /** One for everything that asks by itself. Used on the render thread. */
    static final Allowance AUTOMATIC = new Allowance();
    private static final long MINUTE_MS = 60_000;

    private final Deque<Long> taken = new ArrayDeque<>();

    boolean take(int length, long now) {
        while (!taken.isEmpty() && now - taken.peekFirst() >= MINUTE_MS) taken.pollFirst();
        if (length > LONGEST || taken.size() >= LINES_A_MINUTE) return false;
        taken.addLast(now);
        return true;
    }
}
