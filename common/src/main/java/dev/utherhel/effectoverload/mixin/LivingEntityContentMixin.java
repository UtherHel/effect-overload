package dev.utherhel.effectoverload.mixin;

import dev.utherhel.effectoverload.attribute.EffectOverloadAttributes;
import dev.utherhel.effectoverload.enchantment.Cleansing;
import java.util.Map;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gives every living entity Effect Overload's attributes and keeps the Cleansing modifiers in line with its armour. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityContentMixin {
    @Inject(method = "createLivingAttributes", at = @At("RETURN"))
    private static void effectoverload$attributes(CallbackInfoReturnable<AttributeSupplier.Builder> cir) {
        EffectOverloadAttributes.addTo(cir.getReturnValue());
    }

    @Inject(method = "collectEquipmentChanges", at = @At("RETURN"))
    private void effectoverload$equipmentChanged(CallbackInfoReturnable<Map<EquipmentSlot, ItemStack>> cir) {
        if (cir.getReturnValue() != null) Cleansing.update((LivingEntity) (Object) this);
    }
}
