package dev.utherhel.effectoverload.mixin;

import dev.utherhel.effectoverload.stack.StackContext;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
//? if >=1.21 {
/*import net.minecraft.resources.ResourceLocation;
*///?} else {
import java.util.UUID;
//?}
//? if >=1.16 {
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
//?} else {
/*import net.minecraft.world.entity.ai.attributes.ModifiableAttributeInstance;
*///?}

/** Per-stack attribute modifier ids, see {@link StackContext}; outside a stack's callbacks it changes nothing. */
//? if >=1.16 {
@Mixin(AttributeInstance.class)
//?} else {
/*@Mixin(ModifiableAttributeInstance.class)
*///?}
public abstract class AttributeInstanceMixin {
    //? if >=1.16 {
    @ModifyVariable(method = {"addPermanentModifier", "addTransientModifier"}, at = @At("HEAD"), argsOnly = true)
    //?} else {
    /*@ModifyVariable(method = "addModifier", at = @At("HEAD"), argsOnly = true)
    *///?}
    private AttributeModifier effectoverload$stackModifier(AttributeModifier modifier) {
        return StackContext.remap(modifier);
    }

    //? if >=1.21 {
    /*@ModifyVariable(method = "removeModifier(Lnet/minecraft/resources/ResourceLocation;)Z", at = @At("HEAD"), argsOnly = true)
    private ResourceLocation effectoverload$stackModifierId(ResourceLocation id) {
        return StackContext.modifierId(id);
    }
    *///?} else {
    @ModifyVariable(method = "removeModifier(Ljava/util/UUID;)V", at = @At("HEAD"), argsOnly = true)
    private UUID effectoverload$stackModifierId(UUID id) {
        return StackContext.modifierId(id);
    }
    //?}

    //? if <1.20.2 {
    @ModifyVariable(method = "removeModifier(Lnet/minecraft/world/entity/ai/attributes/AttributeModifier;)V", at = @At("HEAD"), argsOnly = true)
    private AttributeModifier effectoverload$stackModifierRemoved(AttributeModifier modifier) {
        return StackContext.remap(modifier);
    }
    //?}
}
