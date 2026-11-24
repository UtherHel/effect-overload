package dev.utherhel.effectoverload.mixin;

import dev.utherhel.effectoverload.dose.DoseContext;
import java.util.UUID;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Per-dose attribute modifier UUIDs, see {@link DoseContext}. {@code @ModifyArg} only, so it stacks with other mods. */
@Mixin(MobEffect.class)
public abstract class MobEffectMixin {
    @ModifyArg(method = "addAttributeModifiers", index = 0, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/ai/attributes/AttributeModifier;<init>(Ljava/util/UUID;Ljava/lang/String;DLnet/minecraft/world/entity/ai/attributes/AttributeModifier$Operation;)V"))
    private UUID effectoverload$doseModifierId(UUID vanilla) {
        return DoseContext.modifierId(vanilla);
    }

    @ModifyArg(method = {"addAttributeModifiers", "removeAttributeModifiers"}, index = 0, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/ai/attributes/AttributeInstance;removeModifier(Lnet/minecraft/world/entity/ai/attributes/AttributeModifier;)V"))
    private AttributeModifier effectoverload$doseModifierToRemove(AttributeModifier modifier) {
        UUID id = DoseContext.modifierId(modifier.getId());
        return id.equals(modifier.getId()) ? modifier
            : new AttributeModifier(id, modifier.getName(), modifier.getAmount(), modifier.getOperation());
    }
}
