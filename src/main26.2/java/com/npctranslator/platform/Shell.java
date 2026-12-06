package com.npctranslator.platform;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.Screen;

/** Where Minecraft 26.2 and later keeps its screen, chat and camera. */
final class Shell {

    private Shell() {
    }

    static void setScreen(Screen screen) {
        Minecraft.getInstance().gui.setScreen(screen);
    }

    static Screen screen() {
        return Minecraft.getInstance().gui.screen();
    }

    static ChatComponent chat() {
        return Minecraft.getInstance().gui.hud.getChat();
    }

    static Camera camera() {
        return Minecraft.getInstance().gameRenderer.mainCamera();
    }
}
