package dev.utherhel.effectoverload.forge;

//? if forge {
/*import dev.utherhel.effectoverload.client.EffectRendering;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.client.extensions.common.IClientMobEffectExtensions;

// Forge effects can hide themselves from the HUD and the inventory; vanilla's lists (patched by Forge) skip them, so
// the dose counts must too. Client only: never loaded on a dedicated server.
final class ForgeEffectRendering implements EffectRendering {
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
}
*///?}
