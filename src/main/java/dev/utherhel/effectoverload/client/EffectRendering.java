package dev.utherhel.effectoverload.client;

import net.minecraft.world.effect.MobEffectInstance;

/**
 * Whether an effect shows in the HUD. Forge and NeoForge let an effect hide itself ({@code IClientMobEffectExtensions});
 * their modules plug that in, so the stack counts land on the icons vanilla actually drew. Elsewhere every effect shows.
 * The inventory needs no such check: its counts follow the list vanilla (with the loader's patches) drew.
 */
public interface EffectRendering {
    EffectRendering VANILLA = new EffectRendering() {
    };

    default boolean visibleInGui(MobEffectInstance instance) {
        return true;
    }

    final class Holder {
        private static volatile EffectRendering current = VANILLA;

        private Holder() {
        }

        public static EffectRendering current() {
            return current;
        }

        /** The loader's client module, once at startup. */
        public static void install(EffectRendering rendering) {
            current = rendering;
        }
    }
}
