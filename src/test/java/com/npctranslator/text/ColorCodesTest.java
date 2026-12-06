package com.npctranslator.text;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ColorCodesTest {

    @Test
    void writesStylesAsCodes() {
        Component line = Component.empty()
                .append(Component.literal("Damage: ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("+100").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        assertEquals("§7Damage: §c§l+100", ColorCodes.write(line));
    }

    @Test
    void survivesARoundTrip() {
        String coded = "§7Damage: §c§l+100§r left";
        assertEquals(coded, ColorCodes.write(ColorCodes.read(coded)));
        assertEquals("Damage: +100 left", ColorCodes.read(coded).getString());
    }

    @Test
    void keepsASignAtTheVeryEnd() {
        assertEquals("a§", ColorCodes.read("a§").getString());
    }

    @Test
    void customColoursTakeTheClosestCode() {
        assertEquals(6, ColorCodes.nearest(0xF5A510));
    }
}
