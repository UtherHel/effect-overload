package dev.utherhel.effectsoverhaul.mixin;

import com.mojang.brigadier.CommandDispatcher;
import dev.utherhel.effectsoverhaul.command.EffectCommandImpl;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.commands.EffectCommands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

/**
 * Replaces vanilla {@code /effect} command registration with the Effects Overhaul
 * version that supports an optional trailing {@code count} argument on every
 * {@code give} branch (1..256, default 1). Each step in the count creates a fresh
 * parallel effect instance.
 */
@Mixin(EffectCommands.class)
public abstract class EffectCommandsMixin {

    /**
     * @author EffectsOverhaul
     * @reason Add a {@code count} argument to {@code /effect give ...} so multiple
     *         parallel instances of the same effect can be applied with a single command.
     */
    @Overwrite
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext build) {
        EffectCommandImpl.register(dispatcher, build);
    }
}
