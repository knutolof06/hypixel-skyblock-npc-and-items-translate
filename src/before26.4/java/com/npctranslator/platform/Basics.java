package com.npctranslator.platform;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvent;

import java.util.Optional;

/** Reading styled text and playing a sound, as Minecraft does it before 26.4. */
public final class Basics {

    private Basics() {
    }

    public static <T> Optional<T> visit(FormattedText text, FormattedText.StyledContentConsumer<T> visitor) {
        return text.visit(visitor, Style.EMPTY);
    }

    public static void play(SoundEvent sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }
}
