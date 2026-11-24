package dev.utherhel.dosage.mixin.client;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Accessor("leftPos")
    int dosage$leftPos();

    @Accessor("topPos")
    int dosage$topPos();

    @Accessor("imageWidth")
    int dosage$imageWidth();
}
