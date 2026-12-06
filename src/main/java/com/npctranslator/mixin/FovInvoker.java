package com.npctranslator.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The field of view as drawn: sprinting, bows and potions change it. */
@Mixin(GameRenderer.class)
public interface FovInvoker {

    @Invoker("getFov")
    float npctranslator$getFov(Camera camera, float partialTick, boolean useSetting);
}
