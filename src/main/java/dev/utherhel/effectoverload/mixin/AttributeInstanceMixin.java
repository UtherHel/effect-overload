package dev.utherhel.effectoverload.mixin;

import dev.utherhel.effectoverload.stack.EffectStack;
import dev.utherhel.effectoverload.stack.StackContext;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
//? if >=1.21 {
/*import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
*///?} else {
import java.util.UUID;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}
//? if >=1.16 {
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
//?} else {
/*import net.minecraft.world.entity.ai.attributes.ModifiableAttributeInstance;
*///?}

/**
 * Per-stack attribute modifier ids, see {@link StackContext}; outside a stack's callbacks it changes nothing.
 *
 * <p>Every public way to add a modifier is covered, at its head, so the method's later uses of the argument (the
 * permanent-modifier set, {@code addOrReplacePermanentModifier}'s removal by id) all see the stack's id; the private
 * {@code addModifier} they share only ever gets the remapped modifier. {@code addOrUpdateTransientModifier} (1.20.5+)
 * writes the maps itself and {@code addOrReplacePermanentModifier} (1.21+) calls {@code addModifier} directly, so both
 * are listed. Remapping is idempotent, so the nested calls never derive twice. Removal by id is the path every removal
 * goes through (from 1.20.2 {@code removeModifier(AttributeModifier)} delegates to it; before, it is the other way
 * round and both are covered); it also removes the id older versions of the mod derived.
 */
//? if >=1.16 {
@Mixin(AttributeInstance.class)
//?} else {
/*@Mixin(ModifiableAttributeInstance.class)
*///?}
public abstract class AttributeInstanceMixin {
    //? if >=1.21 {
    /*@ModifyVariable(method = {"addTransientModifier", "addPermanentModifier", "addOrUpdateTransientModifier",
        "addOrReplacePermanentModifier"}, at = @At("HEAD"), argsOnly = true)
    *///?} else if >=1.20.5 {
    /*@ModifyVariable(method = {"addTransientModifier", "addPermanentModifier", "addOrUpdateTransientModifier"},
        at = @At("HEAD"), argsOnly = true)
    *///?} else if >=1.16 {
    @ModifyVariable(method = {"addTransientModifier", "addPermanentModifier"}, at = @At("HEAD"), argsOnly = true)
    //?} else {
    /*@ModifyVariable(method = "addModifier", at = @At("HEAD"), argsOnly = true)
    *///?}
    private AttributeModifier effectoverload$stackModifier(AttributeModifier modifier) {
        return StackContext.remap(modifier);
    }

    //? if >=1.21 {
    /*@Shadow
    public abstract boolean removeModifier(ResourceLocation id);

    @Inject(method = "removeModifier(Lnet/minecraft/resources/ResourceLocation;)Z", at = @At("HEAD"), cancellable = true)
    private void effectoverload$removeStackModifier(ResourceLocation id, CallbackInfoReturnable<Boolean> cir) {
        ResourceLocation stackId = StackContext.modifierId(id);
        if (stackId.equals(id)) return;
        ResourceLocation legacy = StackContext.legacyModifierId(id);
        EffectStack stack = StackContext.suspend();
        try {
            boolean removed = removeModifier(stackId);
            if (legacy != null) removed |= removeModifier(legacy);
            cir.setReturnValue(removed);
        } finally {
            StackContext.resume(stack);
        }
    }
    *///?} else {
    @Shadow
    public abstract void removeModifier(UUID id);

    @Inject(method = "removeModifier(Ljava/util/UUID;)V", at = @At("HEAD"), cancellable = true)
    private void effectoverload$removeStackModifier(UUID id, CallbackInfo ci) {
        UUID stackId = StackContext.modifierId(id);
        if (stackId.equals(id)) return;
        UUID legacy = StackContext.legacyModifierId(id);
        EffectStack stack = StackContext.suspend();
        try {
            removeModifier(stackId);
            if (legacy != null) removeModifier(legacy);
        } finally {
            StackContext.resume(stack);
        }
        ci.cancel();
    }
    //?}

    //? if <1.20.2 {
    @Shadow
    public abstract void removeModifier(AttributeModifier modifier);

    @Inject(method = "removeModifier(Lnet/minecraft/world/entity/ai/attributes/AttributeModifier;)V", at = @At("HEAD"), cancellable = true)
    private void effectoverload$removeStackModifierValue(AttributeModifier modifier, CallbackInfo ci) {
        AttributeModifier stackModifier = StackContext.remap(modifier);
        if (stackModifier == modifier) return;
        AttributeModifier legacy = StackContext.legacyRemap(modifier);
        EffectStack stack = StackContext.suspend();
        try {
            removeModifier(stackModifier);
            if (legacy != null) removeModifier(legacy);
        } finally {
            StackContext.resume(stack);
        }
        ci.cancel();
    }
    //?}
}
