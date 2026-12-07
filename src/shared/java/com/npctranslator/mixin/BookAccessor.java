package com.npctranslator.mixin;

import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BookViewScreen.class)
public interface BookAccessor {

    @Accessor("bookAccess")
    BookViewScreen.BookAccess npctranslator$pages();
}
