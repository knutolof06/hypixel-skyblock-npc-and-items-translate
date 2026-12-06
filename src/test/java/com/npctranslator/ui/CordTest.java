package com.npctranslator.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CordTest {

    @Test
    void hangsBelowBothEndsAndComesToRest() {
        Cord cord = new Cord(34);
        cord.place(28, 138, 50, 82);
        float start = cord.lowest();
        assertTrue(start > 138, "lowest point " + start);
        for (int i = 0; i < 600; i++) cord.move(28, 138, 50, 82, 1 / 60f);
        float rest = cord.lowest();
        for (int i = 0; i < 60; i++) cord.move(28, 138, 50, 82, 1 / 60f);
        assertEquals(rest, cord.lowest(), 0.3f);
    }

    @Test
    void aFrozenGameDoesNotMakeItExplode() {
        Cord cord = new Cord(34);
        cord.place(28, 138, 50, 82);
        cord.move(28, 138, 310, 82, 30);
        assertTrue(cord.lowest() < 400, "lowest point " + cord.lowest());
    }
}
