package dev.utherhel.effectoverload.mixin;

//? if <1.17 {
/*import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// Up to 1.16 MobEffect.getCategory() exists on the client only.
@Mixin(MobEffect.class)
public interface MobEffectAccessor {
    @Accessor("category")
    MobEffectCategory effectoverload$category();
}
*///?}
