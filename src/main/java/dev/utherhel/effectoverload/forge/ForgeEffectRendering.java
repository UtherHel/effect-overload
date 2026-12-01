package dev.utherhel.effectoverload.forge;

//? if forge {
/*import dev.utherhel.effectoverload.client.EffectRendering;
import net.minecraft.world.effect.MobEffectInstance;
//? if >=1.19 {
import net.minecraftforge.client.extensions.common.IClientMobEffectExtensions;
//?} else {
/^import net.minecraftforge.client.RenderProperties;
^///?}

// Forge effects can hide themselves from the HUD; vanilla's HUD list (patched by Forge) skips them, so the stack counts
// must too. Client only: never loaded on a dedicated server.
final class ForgeEffectRendering implements EffectRendering {
    static void install() {
        EffectRendering.Holder.install(new ForgeEffectRendering());
    }

    @Override
    public boolean visibleInGui(MobEffectInstance instance) {
        //? if >=1.19 {
        return IClientMobEffectExtensions.of(instance).isVisibleInGui(instance);
        //?} else {
        /^return RenderProperties.getEffectRenderer(instance).shouldRenderHUD(instance);
        ^///?}
    }
}
*///?}
