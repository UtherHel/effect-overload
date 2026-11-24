package dev.utherhel.effectoverload.mixin;

import dev.utherhel.effectoverload.attribute.EffectOverloadAttributes;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if >=1.16 {
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
//?}
//? if <1.21 {
import dev.utherhel.effectoverload.Compat;
import dev.utherhel.effectoverload.enchantment.Cleansing;
import java.util.Map;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
//?}

/**
 * Gives every living entity Effect Overload's attributes and, up to 1.20.6, keeps the Cleansing modifiers in line with
 * its armour (from 1.21 the enchantment is data and vanilla applies its attribute effect).
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityContentMixin {
    //? if >=1.16 {
    @Inject(method = "createLivingAttributes", at = @At("RETURN"))
    private static void effectoverload$attributes(CallbackInfoReturnable<AttributeSupplier.Builder> cir) {
        EffectOverloadAttributes.addTo(cir.getReturnValue());
    }
    //?} else {
    /*@Inject(method = "registerAttributes", at = @At("TAIL"))
    private void effectoverload$attributes(CallbackInfo ci) {
        EffectOverloadAttributes.addTo(((LivingEntity) (Object) this).getAttributes());
    }
    *///?}

    //? if >=1.16 <1.21 {
    @Inject(method = "collectEquipmentChanges", at = @At("RETURN"))
    private void effectoverload$equipmentChanged(CallbackInfoReturnable<Map<EquipmentSlot, ItemStack>> cir) {
        if (cir.getReturnValue() != null) Cleansing.update((LivingEntity) (Object) this);
    }
    //?} else if <1.16 {
    /*// up to 1.15 there is no hook for equipment changes: check twice a second (nothing changes when the armour did not)
    @Inject(method = "tick", at = @At("TAIL"))
    private void effectoverload$equipmentChanged(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.tickCount % 10 == 0 && !Compat.clientSide(self)) Cleansing.update(self);
    }
    *///?}
}
