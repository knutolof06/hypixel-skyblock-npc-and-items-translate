package com.npctranslator.mixin;

import com.npctranslator.item.ItemKeys;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.CharacterEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EditBox.class)
abstract class EditBoxMixin {

    @Inject(method = "charTyped", at = @At("RETURN"))
    private void npctranslator$typed(CharacterEvent event, CallbackInfoReturnable<Boolean> typed) {
        if (typed.getReturnValue()) ItemKeys.onTextTyped();
    }
}
