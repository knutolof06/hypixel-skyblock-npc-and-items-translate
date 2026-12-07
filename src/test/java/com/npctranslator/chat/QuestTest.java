package com.npctranslator.chat;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QuestTest {

    @Test
    void picksTheOrdersOutOfATalk() {
        assertEquals(List.of("Slay 10 of them for me and I will make it worth your time."), Quest.orders(List.of(
                "Welcome to the Village, traveler!", "The §cCrypt Ghouls§f keep scaring my guests away.", "Slay 10 of them for me and I will make it worth your time.")));
    }

    @Test
    void keepsTheLastTwo() {
        assertEquals(List.of("Then bring it here.", "Talk to Jerry."), Quest.orders(List.of("You need to find 3 apples. Then bring it here.", "Talk to Jerry.")));
    }

    @Test
    void chatterIsNoTask() {
        assertEquals(List.of(), Quest.orders(List.of("Lovely weather today!", "I could not find my hat.", "Did someone take it?")));
    }
}
