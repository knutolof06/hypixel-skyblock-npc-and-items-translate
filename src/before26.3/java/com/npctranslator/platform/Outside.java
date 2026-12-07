package com.npctranslator.platform;

import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.SignBlockEntity;

import java.nio.file.Path;
import java.util.List;

/** Signs in the world and folders on the disk, as Minecraft up to 26.2 reaches them. */
public final class Outside {

    private Outside() {
    }

    public static List<Component> read(SignBlockEntity sign, Player reader) {
        return List.of(sign.getText(sign.isFacingFrontText(reader)).getMessages(false));
    }

    public static void open(Path folder) {
        Util.getPlatform().openPath(folder);
    }
}
