package com.npctranslator.platform;

import com.npctranslator.NPCTranslatorClient;
import com.npctranslator.mixin.ChatLinesAccessor;
import com.npctranslator.mixin.FovInvoker;
import com.npctranslator.ui.Canvas;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Camera;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Calls that are spelled differently in Minecraft 1.21.11 and 26.x. This is the 1.21.11 side. */
public final class Game {

    private Game() {
    }

    public static void setScreen(Screen screen) {
        Minecraft.getInstance().setScreen(screen);
    }

    public static Screen screen() {
        return Minecraft.getInstance().screen;
    }

    public static Camera camera() {
        return Minecraft.getInstance().gameRenderer.getMainCamera();
    }

    public static float fov() {
        Minecraft client = Minecraft.getInstance();
        float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        return ((FovInvoker) client.gameRenderer).npctranslator$getFov(camera(), partialTick, true);
    }

    public static void register(KeyMapping key) {
        KeyBindingHelper.registerKeyBinding(key);
    }

    public static void drawUnderHud(Consumer<Canvas> painter) {
        HudElementRegistry.addFirst(Identifier.fromNamespaceAndPath(NPCTranslatorClient.MOD_ID, "bubbles"),
                (graphics, delta) -> painter.accept(new GuiCanvas(graphics)));
    }

    public static void addChatLine(Component line) {
        Minecraft.getInstance().gui.getChat().addMessage(line);
    }

    /** Swaps the newest chat line that matches and keeps its place, its signature and the scroll position. */
    public static void replaceChatLine(Predicate<Component> match, Component replacement) {
        ChatLinesAccessor chat = (ChatLinesAccessor) Minecraft.getInstance().gui.getChat();
        List<GuiMessage> lines = chat.npctranslator$lines();
        for (int i = 0; i < lines.size(); i++) {
            GuiMessage line = lines.get(i);
            if (!match.test(line.content())) continue;
            lines.set(i, new GuiMessage(line.addedTime(), replacement, line.signature(), line.tag()));
            int scroll = chat.npctranslator$scroll();
            chat.npctranslator$refresh();
            chat.npctranslator$setScroll(scroll);
            return;
        }
    }
}
