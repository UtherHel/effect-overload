package dev.utherhel.effectoverload.mixin;

//? if <1.16 {
/*import dev.utherhel.effectoverload.config.EffectOverloadSettings;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Up to 1.15 /reload refills the same resource manager, so EffectOverloadSettings cannot tell a reload by the object.
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerReloadMixin {
    @Inject(method = "reloadResources", at = @At("RETURN"))
    private void effectoverload$reloaded(CallbackInfo ci) {
        EffectOverloadSettings.invalidate();
    }
}
*///?}
