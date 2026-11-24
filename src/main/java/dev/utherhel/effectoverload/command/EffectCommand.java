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
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Vanilla's {@code /effect} with one addition: {@code /effect give <targets> <effect> <seconds|infinite> <amplifier>
 * <hideParticles> <doses>} gives that many separate doses (1-256). Without it the command gives (or refreshes) the dose
 * of whoever runs it, like vanilla.
 */
public final class EffectCommand {
    private static final SimpleCommandExceptionType GIVE_FAILED =
        new SimpleCommandExceptionType(Component.translatable("commands.effect.give.failed"));
    private static final SimpleCommandExceptionType CLEAR_EVERYTHING_FAILED =
        new SimpleCommandExceptionType(Component.translatable("commands.effect.clear.everything.failed"));
    private static final SimpleCommandExceptionType CLEAR_SPECIFIC_FAILED =
        new SimpleCommandExceptionType(Component.translatable("commands.effect.clear.specific.failed"));

    private EffectCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context) {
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
                    .then(Commands.argument("effect", ResourceArgument.resource(context, Registries.MOB_EFFECT))
                        .executes(c -> clear(c.getSource(), EntityArgument.getEntities(c, "targets"),
                            ResourceArgument.getMobEffect(c, "effect").value())))))
            .then(Commands.literal("give")
                .then(Commands.argument("targets", EntityArgument.entities())
                    .then(Commands.argument("effect", ResourceArgument.resource(context, Registries.MOB_EFFECT))
                        .executes(c -> give(c, null, 0, true, 1))
                        .then(levels(Commands.argument("seconds", IntegerArgumentType.integer(1, 1000000))
                            .executes(c -> give(c, IntegerArgumentType.getInteger(c, "seconds"), 0, true, 1)), false))
                        .then(levels(Commands.literal("infinite").executes(c -> give(c, -1, 0, true, 1)), true))))));
    }

    /** {@code <amplifier> [<hideParticles> [<doses>]]} under a seconds / infinite node. */
    private static ArgumentBuilder<CommandSourceStack, ?> levels(ArgumentBuilder<CommandSourceStack, ?> duration, boolean infinite) {
        return duration.then(Commands.argument("amplifier", IntegerArgumentType.integer(0, 255))
            .executes(c -> give(c, seconds(c, infinite), amp(c), true, 1))
            .then(Commands.argument("hideParticles", BoolArgumentType.bool())
                .executes(c -> give(c, seconds(c, infinite), amp(c), !BoolArgumentType.getBool(c, "hideParticles"), 1))
                .then(Commands.argument("doses", IntegerArgumentType.integer(1, 256))
                    .executes(c -> give(c, seconds(c, infinite), amp(c), !BoolArgumentType.getBool(c, "hideParticles"),
                        IntegerArgumentType.getInteger(c, "doses"))))));
    }

    private static int seconds(CommandContext<CommandSourceStack> c, boolean infinite) {
        return infinite ? -1 : IntegerArgumentType.getInteger(c, "seconds");
    }

    private static int amp(CommandContext<CommandSourceStack> c) {
        return IntegerArgumentType.getInteger(c, "amplifier");
    }

    private static int give(CommandContext<CommandSourceStack> c, Integer seconds, int amplifier, boolean visible, int doses)
            throws CommandSyntaxException {
        CommandSourceStack source = c.getSource();
        Collection<? extends Entity> targets = EntityArgument.getEntities(c, "targets");
        MobEffect effect = ResourceArgument.getMobEffect(c, "effect").value();
        int duration;
        if (seconds == null) duration = effect.isInstantenous() ? 1 : 600;
        else if (effect.isInstantenous()) duration = seconds;
        else duration = seconds == -1 ? MobEffectInstance.INFINITE_DURATION : seconds * 20;

        int affected = 0;
        for (Entity target : targets) {
            if (!(target instanceof LivingEntity)) continue;
            LivingEntity living = (LivingEntity) target;
            boolean any = false;
            for (int i = 0; i < doses; i++) {
                MobEffectInstance instance = new MobEffectInstance(Compat.ref(effect), duration, amplifier, false, visible);
                any |= doses == 1 ? living.addEffect(instance, source.getEntity())
                    : EffectOverloadApi.addDose(living, instance, UUID.randomUUID(), source.getEntity());
            }
            if (any) affected++;
        }
        if (affected == 0) throw GIVE_FAILED.create();

        int secs = duration == MobEffectInstance.INFINITE_DURATION ? -1 : duration / 20;
        Component name = effect.getDisplayName();
        if (targets.size() == 1) {
            Component who = targets.iterator().next().getDisplayName();
            source.sendSuccess(() -> doses > 1
                ? Component.translatable("commands.effect_overload.effect.give.single", doses, name, who, secs)
                : Component.translatable("commands.effect.give.success.single", name, who, secs), true);
        } else {
            int n = targets.size();
            source.sendSuccess(() -> doses > 1
                ? Component.translatable("commands.effect_overload.effect.give.multiple", doses, name, n, secs)
                : Component.translatable("commands.effect.give.success.multiple", name, n, secs), true);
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
            source.sendSuccess(() -> effect == null
                ? Component.translatable("commands.effect.clear.everything.success.single", who)
                : Component.translatable("commands.effect.clear.specific.success.single", effect.getDisplayName(), who), true);
        } else {
            int n = targets.size();
            source.sendSuccess(() -> effect == null
                ? Component.translatable("commands.effect.clear.everything.success.multiple", n)
                : Component.translatable("commands.effect.clear.specific.success.multiple", effect.getDisplayName(), n), true);
        }
        return cleared;
    }
}
