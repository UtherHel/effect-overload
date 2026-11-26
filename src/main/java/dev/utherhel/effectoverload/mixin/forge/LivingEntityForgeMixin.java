package dev.utherhel.effectoverload.mixin.forge;

//? if forge && <1.20.5 {
/*import dev.utherhel.effectoverload.stack.StackHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Milk on Forge up to 1.20.4 (later milk calls removeAllEffects): {@code curePotionEffects} reads vanilla's effect map directly, which only mirrors the strongest
// stack of each effect; cure every stack whose curative items match instead.
@Mixin(LivingEntity.class)
public abstract class LivingEntityForgeMixin {
    @Inject(method = "curePotionEffects", at = @At("HEAD"), cancellable = true, remap = false)
    private void effectoverload$cure(ItemStack curativeItem, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (dev.utherhel.effectoverload.Compat.clientSide(self)) {
            cir.setReturnValue(false);
            return;
        }
        cir.setReturnValue(StackHolder.of(self).effectoverload$removeIf(i -> i.isCurativeItem(curativeItem)));
    }
}
*///?}
