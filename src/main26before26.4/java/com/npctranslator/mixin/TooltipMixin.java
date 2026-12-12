package com.npctranslator.mixin;

import com.npctranslator.item.ItemTranslator;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;

/** Only tooltips that are really drawn. Search indexes and other mods read item text all the time. */
@Mixin(GuiGraphicsExtractor.class)
abstract class TooltipMixin {

    @ModifyVariable(method = {
            "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Ljava/util/List;Ljava/util/Optional;IILnet/minecraft/resources/Identifier;)V",
            "setComponentTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/resources/Identifier;)V",
            // 26.3 only
            "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Ljava/util/List;Ljava/util/Optional;IILnet/minecraft/resources/Identifier;Z)V"
    }, at = @At("HEAD"), argsOnly = true, require = 2)
    private List<Component> npctranslator$translate(List<Component> lines) {
        return ItemTranslator.onTooltip(lines);
    }
}
