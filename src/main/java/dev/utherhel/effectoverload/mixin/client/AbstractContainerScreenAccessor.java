package dev.utherhel.effectoverload.mixin.client;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import dev.kikugie.fletching_table.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@MixinEnvironment(type = MixinEnvironment.Env.CLIENT)
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Accessor("leftPos")
    int effectoverload$leftPos();

    @Accessor("topPos")
    int effectoverload$topPos();

    @Accessor("imageWidth")
    int effectoverload$imageWidth();
}
