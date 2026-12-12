package com.npctranslator.mixin;

import com.npctranslator.item.ItemTranslator;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;

/** Since Minecraft 26.4 a slot builds its tooltip anew in every frame the cursor rests on it. */
@Mixin(Tooltip.class)
abstract class SlotTooltipMixin {

    @ModifyVariable(method = "createForItem(Ljava/util/List;Lnet/minecraft/network/chat/Component;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/client/gui/components/Tooltip;",
            at = @At("HEAD"), argsOnly = true)
    private static List<Component> npctranslator$translate(List<Component> lines) {
        return ItemTranslator.onTooltip(lines);
    }
}
