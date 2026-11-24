package dev.utherhel.effectsoverhaul.mixin;

import dev.utherhel.effectsoverhaul.attribute.EffectsOverhaulAttributes;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Adds the Effects Overhaul attributes to the base attribute supplier shared by every
 * living entity. Without this, only entities whose {@code DefaultAttributes} supplier
 * explicitly references our attributes would have them available.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityCreateAttributesMixin {

    @Inject(method = "createLivingAttributes", at = @At("RETURN"))
    private static void effectsoverhaul$registerAttributes(CallbackInfoReturnable<AttributeSupplier.Builder> cir) {
        AttributeSupplier.Builder builder = cir.getReturnValue();
        // Avoidance.
        builder.add(EffectsOverhaulAttributes.chanceToAvoidEffects());
        builder.add(EffectsOverhaulAttributes.chanceToAvoidEffects(MobEffectCategory.HARMFUL));
        builder.add(EffectsOverhaulAttributes.chanceToAvoidEffects(MobEffectCategory.BENEFICIAL));
        builder.add(EffectsOverhaulAttributes.chanceToAvoidEffects(MobEffectCategory.NEUTRAL));
        // Duration multipliers.
        builder.add(EffectsOverhaulAttributes.effectsDuration());
        builder.add(EffectsOverhaulAttributes.effectsDuration(MobEffectCategory.HARMFUL));
        builder.add(EffectsOverhaulAttributes.effectsDuration(MobEffectCategory.BENEFICIAL));
        builder.add(EffectsOverhaulAttributes.effectsDuration(MobEffectCategory.NEUTRAL));
    }
}
