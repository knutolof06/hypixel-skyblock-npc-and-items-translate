package com.npctranslator.ui;

import com.npctranslator.NPCTranslatorClient;
import com.npctranslator.config.ModConfig.Design;
import net.minecraft.resources.Identifier;

/**
 * Paper and ink of one design: its cards, its notes and the dotted line around the focused part.
 *
 * @param ink     what is written on a card
 * @param faded   captions and choices not taken
 * @param accent  crosses, pressed stamps and bad news
 * @param heading the card's title and its closing stamp
 * @param board   not every design has a picture of its board and parts; the easy ones are drawn line by line
 * @param torn    notes are cut from paper by hand; otherwise they have straight edges
 */
record Look(Identifier board, Identifier parts, Identifier card, int ink, int faded, int accent, int heading,
            int noteFace, int noteEdge, int noteInk, int noteBody, int focus, boolean torn) {

    static Look of(Design design) {
        return switch (design) {
            case PLAIN -> look("plain", 0x2E2E2E, 0x6A6A6A, 0x8C3A33, 0x2E2E2E, 0x100010, 0x3C1A7A, 0xFFFFFF, 0xB4B4B4, 0xFFFFFF, false);
            case LIST -> look("list", 0xE4E2DC, 0x94928B, 0xEF8A6E, 0xFFFFFF, 0x111214, 0x5A5D63, 0xFFFFFF, 0xB4B2AB, 0xFFFFFF, false);
            case TILES -> look("tiles", 0x2B2B2B, 0x77736A, 0xB3362B, 0xFFFFFF, 0x16171A, 0xFFFFFF, 0xFFFFFF, 0xD0D0D0, 0xFFFFFF, false);
            case NOTEPAD -> look("notepad", 0x33363B, 0x777B82, 0xC23B30, 0x2B4A9B, 0xFFF0A0, 0xD2B94E, 0x33363B, 0x5E5634, 0xC23B30, false);
            case SWITCHBOARD -> look("switchboard", 0x3B3229, 0x84765A, 0xA63326, 0xA63326, 0xECE2C6, 0x9C8B63, 0x3B3229, 0x6B5C43, 0xF7F0DC, true);
            case RADIO -> look("radio", 0x4B2A14, 0x8B6F4E, 0xA3261A, 0x8E3A1D, 0xEADCC0, 0x57401A, 0x4B2A14, 0x7A5A3A, 0xA3261A, false);
            case LOOM -> look("loom", 0x33251D, 0x8A6E52, 0x9C3328, 0x2C4168, 0xE6D9B8, 0x6D4A27, 0x33251D, 0x6B5340, 0xF3EAD0, true);
            case STATION -> look("station", 0x16181A, 0x69737B, 0xC23324, 0xEEF0EA, 0x1D4E89, 0xEEF0EA, 0xFFFFFF, 0xBCD3EE, 0xF2C230, false);
            case CHART -> look("chart", 0x3A2A1B, 0x8C6E48, 0xA5301F, 0xA5301F, 0xEFE0B8, 0x3A2A1B, 0xA5301F, 0x5A432B, 0xA5301F, false);
            case HANDHELD -> look("handheld", 0x1E2A1A, 0x4B5E32, 0x1E2A1A, 0x1E2A1A, 0xC3CC7A, 0x1E2A1A, 0x1E2A1A, 0x4B5E32, 0x1E2A1A, false);
        };
    }

    private static Look look(String folder, int ink, int faded, int accent, int heading, int noteFace, int noteEdge, int noteInk, int noteBody, int focus, boolean torn) {
        int solid = 0xFF000000;
        return new Look(texture(folder, "board"), texture(folder, "parts"), texture(folder, "card"), solid | ink, solid | faded, solid | accent, solid | heading,
                solid | noteFace, solid | noteEdge, solid | noteInk, solid | noteBody, solid | focus, torn);
    }

    private static Identifier texture(String folder, String name) {
        return Identifier.fromNamespaceAndPath(NPCTranslatorClient.MOD_ID, "textures/gui/" + folder + "/" + name + ".png");
    }
}
