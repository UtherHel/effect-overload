package dev.utherhel.dosage.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
    @Accessor("lastHurt")
    float dosage$lastHurt();

    @Accessor("lastHurt")
    void dosage$setLastHurt(float value);
}
