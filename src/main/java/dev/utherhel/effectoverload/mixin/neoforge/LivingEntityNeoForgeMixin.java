package dev.utherhel.effectoverload.mixin.neoforge;

//? if neoforge && <1.21.2 {
/*import dev.utherhel.effectoverload.stack.StackHolder;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.EffectCure;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Milk, honey and totems on NeoForge up to 1.21.1 (later vanilla's consume effects call removeEffect/removeAllEffects): removeEffectsCuredBy reads vanilla's effect map directly, which only mirrors the
// strongest stack of each effect; cure every stack whose cures match, each with its own Remove event.
@Mixin(LivingEntity.class)
public abstract class LivingEntityNeoForgeMixin {
    @Inject(method = "removeEffectsCuredBy", at = @At("HEAD"), cancellable = true, remap = false)
    private void effectoverload$cure(EffectCure cure, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (dev.utherhel.effectoverload.Compat.clientSide(self)) {
            cir.setReturnValue(false);
            return;
        }
        cir.setReturnValue(StackHolder.of(self).effectoverload$removeMatching(i -> i.getCures().contains(cure)
            && !NeoForge.EVENT_BUS.post(new MobEffectEvent.Remove(self, i, cure)).isCanceled()));
    }
}
*///?}
