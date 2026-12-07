package com.npctranslator.platform;

import com.mojang.blaze3d.Blaze3D;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.SignBlockEntity;

import java.nio.file.Path;
import java.util.List;

/** Signs in the world and folders on the disk, as Minecraft 26.3 reaches them. */
public final class Outside {

    private Outside() {
    }

    public static List<Component> read(SignBlockEntity sign, Player reader) {
        return sign.getText(sign.getSlotPlayerIsFacing(reader)).getMessages(false);
    }

    public static void open(Path folder) {
        Blaze3D.openPath(folder);
    }
}
