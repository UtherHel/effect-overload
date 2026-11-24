package dev.utherhel.effectoverload.mixin;

import dev.utherhel.effectoverload.dose.DoseContext;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
//? if >=1.21 {
/*import net.minecraft.resources.ResourceLocation;
*///?} else {
import java.util.UUID;
//?}

/** Per-dose attribute modifier ids, see {@link DoseContext}; outside a dose's callbacks it changes nothing. */
@Mixin(AttributeInstance.class)
public abstract class AttributeInstanceMixin {
    @ModifyVariable(method = {"addPermanentModifier", "addTransientModifier"}, at = @At("HEAD"), argsOnly = true)
    private AttributeModifier effectoverload$doseModifier(AttributeModifier modifier) {
        return DoseContext.remap(modifier);
    }

    //? if >=1.21 {
    /*@ModifyVariable(method = "removeModifier(Lnet/minecraft/resources/ResourceLocation;)Z", at = @At("HEAD"), argsOnly = true)
    private ResourceLocation effectoverload$doseModifierId(ResourceLocation id) {
        return DoseContext.modifierId(id);
    }
    *///?} else {
    @ModifyVariable(method = "removeModifier(Ljava/util/UUID;)V", at = @At("HEAD"), argsOnly = true)
    private UUID effectoverload$doseModifierId(UUID id) {
        return DoseContext.modifierId(id);
    }
    //?}

    //? if <1.20.2 {
    @ModifyVariable(method = "removeModifier(Lnet/minecraft/world/entity/ai/attributes/AttributeModifier;)V", at = @At("HEAD"), argsOnly = true)
    private AttributeModifier effectoverload$doseModifierRemoved(AttributeModifier modifier) {
        return DoseContext.remap(modifier);
    }
    //?}
}
