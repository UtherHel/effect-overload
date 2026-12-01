package dev.utherhel.effectoverload.mixin.client;

import dev.kikugie.fletching_table.mixin.MixinEnvironment;
import dev.utherhel.effectoverload.stack.StackView;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Every client frame starts with a clean {@link StackView}: an effect list another mod cancelled, or that threw, never
 * reached its RETURN hook, and must not leave {@code getActiveEffects()} grouped for the ticks and draws that follow.
 */
@MixinEnvironment(type = MixinEnvironment.Env.CLIENT)
@Mixin(Minecraft.class)
public abstract class MinecraftFrameMixin {
    @Inject(method = "runTick", at = @At("HEAD"))
    private void effectoverload$frameStart(CallbackInfo ci) {
        StackView.reset();
    }
}
