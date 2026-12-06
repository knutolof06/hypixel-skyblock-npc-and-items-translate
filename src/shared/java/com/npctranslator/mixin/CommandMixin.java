package com.npctranslator.mixin;

import com.npctranslator.NPCTranslatorClient;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The buttons in chat are commands. They must never reach the server. */
@Mixin(ClientPacketListener.class)
abstract class CommandMixin {

    @Inject(method = "sendCommand", at = @At("HEAD"), cancellable = true)
    private void npctranslator$typed(String command, CallbackInfo ci) {
        if (NPCTranslatorClient.onCommand(command)) ci.cancel();
    }

    @Inject(method = "sendUnattendedCommand", at = @At("HEAD"), cancellable = true)
    private void npctranslator$clicked(String command, Screen screen, CallbackInfo ci) {
        if (NPCTranslatorClient.onCommand(command)) ci.cancel();
    }
}
