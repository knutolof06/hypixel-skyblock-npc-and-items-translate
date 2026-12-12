package com.npctranslator.platform;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvent;

import java.util.Optional;
import java.util.function.Function;

/** Reading styled text and playing a sound, as Minecraft does it since 26.4. */
public final class Basics {

    private Basics() {
    }

    /** Minecraft stops this after 65536 pieces: a server can send a short text that unfolds into millions. */
    public static <T> Optional<T> visit(FormattedText text, FormattedText.StyledContentConsumer<T> visitor) {
        Optional<Optional<T>> found = text.visit((style, part) -> Optional.of(visitor.accept(style, part)).filter(Optional::isPresent), Optional.empty(), Style.EMPTY);
        return found.flatMap(Function.identity());
    }

    public static void play(SoundEvent sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(sound), pitch, volume));
    }
}
