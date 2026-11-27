package dev.utherhel.effectoverload.mixin;

//? if fabric && >=1.18.2 <1.19.3 {
/*import dev.utherhel.effectoverload.EffectOverload;
import net.minecraft.server.Bootstrap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 1.18.2 - 1.19.2: the built-in registries freeze at the end of the bootstrap, before mod initializers run; register
// the content just before (from 1.19.3 BuiltInRegistriesMixin does this).
@Mixin(Bootstrap.class)
public abstract class BootstrapMixin {
    @Inject(method = "bootStrap", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/Registry;freezeBuiltins()V"))
    private static void effectoverload$register(CallbackInfo ci) {
        EffectOverload.registerContent();
    }
}
*///?}
