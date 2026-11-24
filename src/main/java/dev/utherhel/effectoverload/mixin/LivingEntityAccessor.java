package dev.utherhel.effectoverload.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
    @Accessor("lastHurt")
    float effectoverload$lastHurt();

    @Accessor("lastHurt")
    void effectoverload$setLastHurt(float value);
}
