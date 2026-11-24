package dev.utherhel.effectoverload.mixin.neoforge;

//? if neoforge {
/*import dev.utherhel.effectoverload.dose.DoseHolder;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.EffectCure;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Milk, honey and totems on NeoForge: removeEffectsCuredBy reads vanilla's effect map directly, which only mirrors the
// strongest dose of each effect; cure every dose whose cures match, each with its own Remove event.
@Mixin(LivingEntity.class)
public abstract class LivingEntityNeoForgeMixin {
    @Inject(method = "removeEffectsCuredBy", at = @At("HEAD"), cancellable = true, remap = false)
    private void effectoverload$cure(EffectCure cure, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().isClientSide()) {
            cir.setReturnValue(false);
            return;
        }
        cir.setReturnValue(DoseHolder.of(self).effectoverload$removeMatching(i -> i.getCures().contains(cure)
            && !NeoForge.EVENT_BUS.post(new MobEffectEvent.Remove(self, i, cure)).isCanceled()));
    }
}
*///?}
