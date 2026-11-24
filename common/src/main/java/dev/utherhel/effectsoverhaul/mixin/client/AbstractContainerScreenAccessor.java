package dev.utherhel.effectsoverhaul.mixin.client;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Accessor mixin exposing the protected layout fields of {@link AbstractContainerScreen}. */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Accessor("leftPos")
    int effectsoverhaul$leftPos();

    @Accessor("topPos")
    int effectsoverhaul$topPos();

    @Accessor("imageWidth")
    int effectsoverhaul$imageWidth();
}
