package dev.utherhel.effectoverload.neoforge;

//? if neoforge {
/*import dev.utherhel.effectoverload.client.EffectRendering;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.neoforge.client.extensions.common.IClientMobEffectExtensions;

// NeoForge effects can hide themselves from the HUD; vanilla's HUD list (patched by NeoForge) skips them, so the stack
// counts must too. Client only: never loaded on a dedicated server.
final class NeoForgeEffectRendering implements EffectRendering {
    static void install() {
        EffectRendering.Holder.install(new NeoForgeEffectRendering());
    }

    @Override
    public boolean visibleInGui(MobEffectInstance instance) {
        return IClientMobEffectExtensions.of(instance).isVisibleInGui(instance);
    }
}
*///?}
