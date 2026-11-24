package dev.utherhel.effectsoverhaul.mixin;

import dev.utherhel.effectsoverhaul.enchantment.NegativeEffectProtectionContribution;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Periodically reconciles attribute modifiers contributed by armor enchantments
 * (currently only {@code negative_effect_protection}). Runs every 10 ticks on the
 * server side; the resulting attribute changes propagate to clients through
 * vanilla's attribute syncing.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityArmorEnchantmentMixin {

    @Inject(method = "tick", at = @At("TAIL"))
    private void effectsoverhaul$reconcileEnchantmentModifiers(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().isClientSide) return;
        if (self.tickCount % 10 != 0) return;
        NegativeEffectProtectionContribution.sync(self);
    }
}
