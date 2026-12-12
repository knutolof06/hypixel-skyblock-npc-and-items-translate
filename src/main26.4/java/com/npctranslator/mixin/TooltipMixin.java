package com.npctranslator.mixin;

import com.npctranslator.item.ItemTranslator;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;

/** Tooltips drawn straight to the screen: traders, items linked in chat, other mods. Slots are in SlotTooltipMixin. */
@Mixin(GuiGraphicsExtractor.class)
abstract class TooltipMixin {

    @ModifyVariable(method = "createTooltipComponents", at = @At("HEAD"), argsOnly = true)
    private static List<Component> npctranslator$translate(List<Component> lines) {
        return ItemTranslator.onTooltip(lines);
    }

    @ModifyVariable(method = "setComponentTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/resources/Identifier;)V",
            at = @At("HEAD"), argsOnly = true)
    private List<Component> npctranslator$translateText(List<Component> lines) {
        return ItemTranslator.onTooltip(lines);
    }
}
