package dev.utherhel.effectoverload.mixin;

import com.mojang.brigadier.CommandDispatcher;
import dev.utherhel.effectoverload.command.EffectCommand;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.commands.EffectCommands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds the {@code <stacks>} branch to the {@code /effect} vanilla has just registered, see {@link EffectCommand}.
 * Vanilla's command itself stays (it already works on the stacks through {@code addEffect} / {@code removeEffect}).
 * The tail of {@code EffectCommands.register} rather than the loaders' command events: it is the same hook in every
 * version and loader, including Fabric 1.14 - 1.15, and it always runs right after vanilla's tree exists.
 */
@Mixin(EffectCommands.class)
public abstract class EffectCommandsMixin {
    @Inject(method = "register", at = @At("TAIL"))
    //? if >=1.19.3 {
    private static void effectoverload$register(CommandDispatcher<CommandSourceStack> dispatcher,
                                                net.minecraft.commands.CommandBuildContext context, CallbackInfo ci) {
        EffectCommand.register(dispatcher, context);
    }
    //?} else {
    /*private static void effectoverload$register(CommandDispatcher<CommandSourceStack> dispatcher, CallbackInfo ci) {
        EffectCommand.register(dispatcher, null);
    }
    *///?}
}
