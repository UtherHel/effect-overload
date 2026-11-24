package dev.utherhel.effectoverload.mixin;

import dev.utherhel.effectoverload.attribute.EffectOverloadAttributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if <1.21 {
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
    @Inject(method = "createLivingAttributes", at = @At("RETURN"))
    private static void effectoverload$attributes(CallbackInfoReturnable<AttributeSupplier.Builder> cir) {
        EffectOverloadAttributes.addTo(cir.getReturnValue());
    }

    //? if <1.21 {
    @Inject(method = "collectEquipmentChanges", at = @At("RETURN"))
    private void effectoverload$equipmentChanged(CallbackInfoReturnable<Map<EquipmentSlot, ItemStack>> cir) {
        if (cir.getReturnValue() != null) Cleansing.update((LivingEntity) (Object) this);
    }
    //?}
}
