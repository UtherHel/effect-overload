package dev.utherhel.effectoverload.client;

import net.minecraft.world.effect.MobEffectInstance;

/**
 * Whether an effect shows in the HUD and the inventory. Forge and NeoForge let an effect hide itself
 * ({@code IClientMobEffectExtensions}); their modules plug that in, so the stack counts land on the icons vanilla
 * actually drew. Elsewhere every effect shows.
 */
public interface EffectRendering {
    EffectRendering VANILLA = new EffectRendering() {
    };

    default boolean visibleInGui(MobEffectInstance instance) {
        return true;
    }

    default boolean visibleInInventory(MobEffectInstance instance) {
        return true;
    }

    final class Holder {
        public static EffectRendering current = VANILLA;

        private Holder() {
        }
    }
}
