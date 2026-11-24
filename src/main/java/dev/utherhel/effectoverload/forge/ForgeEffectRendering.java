package dev.utherhel.effectoverload.forge;

//? if forge {
/*import dev.utherhel.effectoverload.client.EffectRendering;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.client.extensions.common.IClientMobEffectExtensions;

// Forge effects can hide themselves or draw their own icon and label; Forge's own renderers ask the same questions.
final class ForgeEffectRendering implements EffectRendering {
    // Client only: this class is never loaded on a dedicated server.
    static void install() {
        EffectRendering.Holder.current = new ForgeEffectRendering();
    }

    @Override
    public boolean visibleInGui(MobEffectInstance instance) {
        return IClientMobEffectExtensions.of(instance).isVisibleInGui(instance);
    }

    @Override
    public boolean visibleInInventory(MobEffectInstance instance) {
        return IClientMobEffectExtensions.of(instance).isVisibleInInventory(instance);
    }

    @Override
    public boolean renderGuiIcon(MobEffectInstance instance, Gui gui, GuiGraphics g, int x, int y, float alpha) {
        return IClientMobEffectExtensions.of(instance).renderGuiIcon(instance, gui, g, x, y, 0, alpha);
    }

    @Override
    public boolean renderInventoryIcon(MobEffectInstance instance, EffectRenderingInventoryScreen<?> screen, GuiGraphics g, int x, int y) {
        return IClientMobEffectExtensions.of(instance).renderInventoryIcon(instance, screen, g, x, y, 0);
    }

    @Override
    public boolean renderInventoryText(MobEffectInstance instance, EffectRenderingInventoryScreen<?> screen, GuiGraphics g, int x, int y) {
        return IClientMobEffectExtensions.of(instance).renderInventoryText(instance, screen, g, x, y, 0);
    }
}
*///?}
