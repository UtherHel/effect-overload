package dev.utherhel.effectoverload.mixin;

import com.mojang.brigadier.CommandDispatcher;
import dev.utherhel.effectoverload.command.EffectCommand;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.commands.EffectCommands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@code /effect} with the extra {@code <stacks>} argument, see {@link EffectCommand}. */
@Mixin(EffectCommands.class)
public abstract class EffectCommandsMixin {
    @Inject(method = "register", at = @At("HEAD"), cancellable = true)
    //? if >=1.19.3 {
    private static void effectoverload$register(CommandDispatcher<CommandSourceStack> dispatcher,
                                                net.minecraft.commands.CommandBuildContext context, CallbackInfo ci) {
        EffectCommand.register(dispatcher, context);
        ci.cancel();
    }
    //?} else {
    /*private static void effectoverload$register(CommandDispatcher<CommandSourceStack> dispatcher, CallbackInfo ci) {
        EffectCommand.register(dispatcher, null);
        ci.cancel();
    }
    *///?}
}
