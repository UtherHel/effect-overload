package dev.utherhel.effectoverload.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.world.effect.MobEffectInstance;

/**
 * How an effect wants to be drawn. Forge lets an effect hide itself or draw its own icon and text
 * ({@code IClientMobEffectExtensions}); the Forge module plugs that in, elsewhere every effect is drawn the vanilla way.
 */
@Environment(EnvType.CLIENT)
public interface EffectRendering {
    EffectRendering VANILLA = new EffectRendering() {
    };

    default boolean visibleInGui(MobEffectInstance instance) {
        return true;
    }

    default boolean visibleInInventory(MobEffectInstance instance) {
        return true;
    }

    /** @return true when the effect drew its own HUD icon */
    default boolean renderGuiIcon(MobEffectInstance instance, Gui gui, GuiGraphics g, int x, int y, float alpha) {
        return false;
    }

    /** @return true when the effect drew its own inventory icon */
    default boolean renderInventoryIcon(MobEffectInstance instance, EffectRenderingInventoryScreen<?> screen, GuiGraphics g, int x, int y) {
        return false;
    }

    /** @return true when the effect drew its own inventory label */
    default boolean renderInventoryText(MobEffectInstance instance, EffectRenderingInventoryScreen<?> screen, GuiGraphics g, int x, int y) {
        return false;
    }

    final class Holder {
        public static EffectRendering current = VANILLA;

        private Holder() {
        }
    }
}
