package dev.utherhel.effectoverload.command;

import com.google.common.collect.ImmutableList;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import dev.utherhel.effectoverload.Compat;
import dev.utherhel.effectoverload.EffectOverloadApi;
import java.util.Collection;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
//? if >=1.19.3 {
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.core.registries.Registries;
//?} else {
/*import net.minecraft.commands.arguments.MobEffectArgument;
*///?}

/**
 * Vanilla's {@code /effect} with one addition: {@code /effect give <targets> <effect> <seconds|infinite> <amplifier>
 * <hideParticles> <stacks>} gives that many separate stacks (1-256). Without it the command gives (or refreshes) the stack
 * of whoever runs it, like vanilla. ({@code infinite} exists from 1.19.4, like in vanilla.)
 */
public final class EffectCommand {
    private static final SimpleCommandExceptionType GIVE_FAILED =
        new SimpleCommandExceptionType(Compat.text("commands.effect.give.failed"));
    private static final SimpleCommandExceptionType CLEAR_EVERYTHING_FAILED =
        new SimpleCommandExceptionType(Compat.text("commands.effect.clear.everything.failed"));
    private static final SimpleCommandExceptionType CLEAR_SPECIFIC_FAILED =
        new SimpleCommandExceptionType(Compat.text("commands.effect.clear.specific.failed"));

    private EffectCommand() {
    }

    /** {@code context}: the command build context from 1.19.3, null before. */
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, Object context) {
        dispatcher.register(Commands.literal("effect")
            //? if >=1.21.11 {
            /*.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            *///?} else {
            .requires(s -> s.hasPermission(2))
            //?}
            .then(Commands.literal("clear")
                .executes(c -> clear(c.getSource(), ImmutableList.of(c.getSource().getEntityOrException()), null))
                .then(Commands.argument("targets", EntityArgument.entities())
                    .executes(c -> clear(c.getSource(), EntityArgument.getEntities(c, "targets"), null))
                    .then(Commands.argument("effect", effectArgument(context))
                        .executes(c -> clear(c.getSource(), EntityArgument.getEntities(c, "targets"), effect(c))))))
            .then(Commands.literal("give")
                .then(Commands.argument("targets", EntityArgument.entities())
                    .then(Commands.argument("effect", effectArgument(context))
                        .executes(c -> give(c, null, 0, true, 1))
                        .then(levels(Commands.argument("seconds", IntegerArgumentType.integer(1, 1000000))
                            .executes(c -> give(c, IntegerArgumentType.getInteger(c, "seconds"), 0, true, 1)), false))
                        //? if >=1.19.4 {
                        .then(levels(Commands.literal("infinite").executes(c -> give(c, -1, 0, true, 1)), true))
                        //?}
                    ))));
    }

    //? if >=1.19.3 {
    private static ResourceArgument<MobEffect> effectArgument(Object context) {
        return ResourceArgument.resource((CommandBuildContext) context, Registries.MOB_EFFECT);
    }

    private static MobEffect effect(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        return ResourceArgument.getMobEffect(c, "effect").value();
    }
    //?} else {
    /*private static MobEffectArgument effectArgument(Object context) {
        return MobEffectArgument.effect();
    }

    private static MobEffect effect(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        return MobEffectArgument.getEffect(c, "effect");
    }
    *///?}

    /** {@code <amplifier> [<hideParticles> [<stacks>]]} under a seconds / infinite node. */
    private static ArgumentBuilder<CommandSourceStack, ?> levels(ArgumentBuilder<CommandSourceStack, ?> duration, boolean infinite) {
        return duration.then(Commands.argument("amplifier", IntegerArgumentType.integer(0, 255))
            .executes(c -> give(c, seconds(c, infinite), amp(c), true, 1))
            .then(Commands.argument("hideParticles", BoolArgumentType.bool())
                .executes(c -> give(c, seconds(c, infinite), amp(c), !BoolArgumentType.getBool(c, "hideParticles"), 1))
                .then(Commands.argument("stacks", IntegerArgumentType.integer(1, 256))
                    .executes(c -> give(c, seconds(c, infinite), amp(c), !BoolArgumentType.getBool(c, "hideParticles"),
                        IntegerArgumentType.getInteger(c, "stacks"))))));
    }

    private static int seconds(CommandContext<CommandSourceStack> c, boolean infinite) {
        return infinite ? -1 : IntegerArgumentType.getInteger(c, "seconds");
    }

    private static int amp(CommandContext<CommandSourceStack> c) {
        return IntegerArgumentType.getInteger(c, "amplifier");
    }

    /** Vanilla's infinite duration (1.19.4+); -1 seconds asks for it. */
    private static int infiniteTicks() {
        //? if >=1.19.4 {
        return MobEffectInstance.INFINITE_DURATION;
        //?} else {
        /*return Integer.MAX_VALUE;
        *///?}
    }

    private static void success(CommandSourceStack source, Supplier<Component> message) {
        //? if >=1.20 {
        source.sendSuccess(message, true);
        //?} else {
        /*source.sendSuccess(message.get(), true);
        *///?}
    }

    private static int give(CommandContext<CommandSourceStack> c, Integer seconds, int amplifier, boolean visible, int stacks)
            throws CommandSyntaxException {
        CommandSourceStack source = c.getSource();
        Collection<? extends Entity> targets = EntityArgument.getEntities(c, "targets");
        MobEffect effect = effect(c);
        int duration;
        if (seconds == null) duration = effect.isInstantenous() ? 1 : 600;
        else if (effect.isInstantenous()) duration = seconds;
        else duration = seconds == -1 ? infiniteTicks() : seconds * 20;

        int affected = 0;
        for (Entity target : targets) {
            if (!(target instanceof LivingEntity)) continue;
            LivingEntity living = (LivingEntity) target;
            boolean any = false;
            for (int i = 0; i < stacks; i++) {
                MobEffectInstance instance = new MobEffectInstance(Compat.ref(effect), duration, amplifier, false, visible);
                any |= stacks == 1 ? Compat.addEffect(living, instance, source.getEntity())
                    : EffectOverloadApi.addStack(living, instance, UUID.randomUUID(), source.getEntity());
            }
            if (any) affected++;
        }
        if (affected == 0) throw GIVE_FAILED.create();

        int secs = duration == infiniteTicks() ? -1 : duration / 20;
        Component name = effect.getDisplayName();
        if (targets.size() == 1) {
            Component who = targets.iterator().next().getDisplayName();
            success(source, () -> stacks > 1
                ? Compat.text("commands.effect_overload.effect.give.single", stacks, name, who, secs)
                : Compat.text("commands.effect.give.success.single", name, who, secs));
        } else {
            int n = targets.size();
            success(source, () -> stacks > 1
                ? Compat.text("commands.effect_overload.effect.give.multiple", stacks, name, n, secs)
                : Compat.text("commands.effect.give.success.multiple", name, n, secs));
        }
        return affected;
    }

    private static int clear(CommandSourceStack source, Collection<? extends Entity> targets, MobEffect effect)
            throws CommandSyntaxException {
        int cleared = 0;
        for (Entity e : targets) {
            if (!(e instanceof LivingEntity)) continue;
            LivingEntity l = (LivingEntity) e;
            if (effect == null ? l.removeAllEffects() : l.removeEffect(Compat.ref(effect))) cleared++;
        }
        if (cleared == 0) throw (effect == null ? CLEAR_EVERYTHING_FAILED : CLEAR_SPECIFIC_FAILED).create();
        if (targets.size() == 1) {
            Component who = targets.iterator().next().getDisplayName();
            success(source, () -> effect == null
                ? Compat.text("commands.effect.clear.everything.success.single", who)
                : Compat.text("commands.effect.clear.specific.success.single", effect.getDisplayName(), who));
        } else {
            int n = targets.size();
            success(source, () -> effect == null
                ? Compat.text("commands.effect.clear.everything.success.multiple", n)
                : Compat.text("commands.effect.clear.specific.success.multiple", effect.getDisplayName(), n));
        }
        return cleared;
    }
}
