package com.npctranslator.mixin;

import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;

@Mixin(ChatComponent.class)
public interface ChatLinesAccessor {

    @Accessor("allMessages")
    List<GuiMessage> npctranslator$lines();

    @Accessor("chatScrollbarPos")
    int npctranslator$scroll();

    @Accessor("chatScrollbarPos")
    void npctranslator$setScroll(int lines);

    @Invoker("refreshTrimmedMessages")
    void npctranslator$refresh();
}
