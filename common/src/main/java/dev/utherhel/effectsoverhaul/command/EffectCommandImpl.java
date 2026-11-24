package dev.utherhel.effectsoverhaul.command;

import com.google.common.collect.ImmutableList;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;

/**
 * Replacement registrar for the vanilla {@code /effect} command. Identical to
 * {@code net.minecraft.server.commands.EffectCommands} except every {@code give} branch
 * accepts an optional {@code count} argument (1..256, default {@code 1}). Every count
 * step calls {@link LivingEntity#addEffect(MobEffectInstance, Entity)}, which creates a
 * fresh parallel effect instance.
 */
public final class EffectCommandImpl {

    private static final SimpleCommandExceptionType ERROR_GIVE_FAILED =
            new SimpleCommandExceptionType(Component.translatable("commands.effect.give.failed"));
    private static final SimpleCommandExceptionType ERROR_CLEAR_EVERYTHING_FAILED =
            new SimpleCommandExceptionType(Component.translatable("commands.effect.clear.everything.failed"));
    private static final SimpleCommandExceptionType ERROR_CLEAR_SPECIFIC_FAILED =
            new SimpleCommandExceptionType(Component.translatable("commands.effect.clear.specific.failed"));

    private EffectCommandImpl() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext build) {
        // /effect clear ...
        LiteralArgumentBuilder<CommandSourceStack> clearRoot = Commands.literal("clear")
                .executes(ctx -> clearEffects(ctx.getSource(),
                        ImmutableList.of(ctx.getSource().getEntityOrException())));

        RequiredArgumentBuilder<CommandSourceStack, ?> clearTargets =
                Commands.argument("targets", EntityArgument.entities())
                        .executes(ctx -> clearEffects(ctx.getSource(),
                                EntityArgument.getEntities(ctx, "targets")));

        clearTargets = clearTargets.then(
                Commands.argument("effect", ResourceArgument.resource(build, Registries.MOB_EFFECT))
                        .executes(ctx -> clearEffect(ctx.getSource(),
                                EntityArgument.getEntities(ctx, "targets"),
                                ResourceArgument.getMobEffect(ctx, "effect"))));

        clearRoot = clearRoot.then(clearTargets);

        // /effect give <targets> <effect> ...
        RequiredArgumentBuilder<CommandSourceStack, ?> effectArg =
                Commands.argument("effect", ResourceArgument.resource(build, Registries.MOB_EFFECT))
                        .executes(ctx -> giveEffect(ctx, null, 0, true, 1));

        // .../<seconds>/<amplifier>/<hideParticles>/<count>
        RequiredArgumentBuilder<CommandSourceStack, ?> seconds =
                Commands.argument("seconds", IntegerArgumentType.integer(1, 1_000_000))
                        .executes(ctx -> giveEffect(ctx, IntegerArgumentType.getInteger(ctx, "seconds"), 0, true, 1));

        RequiredArgumentBuilder<CommandSourceStack, ?> finiteAmplifier =
                Commands.argument("amplifier", IntegerArgumentType.integer(0, 255))
                        .executes(ctx -> giveEffect(ctx,
                                IntegerArgumentType.getInteger(ctx, "seconds"),
                                IntegerArgumentType.getInteger(ctx, "amplifier"), true, 1));

        RequiredArgumentBuilder<CommandSourceStack, ?> finiteHideParticles =
                Commands.argument("hideParticles", BoolArgumentType.bool())
                        .executes(ctx -> giveEffect(ctx,
                                IntegerArgumentType.getInteger(ctx, "seconds"),
                                IntegerArgumentType.getInteger(ctx, "amplifier"),
                                !BoolArgumentType.getBool(ctx, "hideParticles"), 1));

        finiteHideParticles = finiteHideParticles.then(
                Commands.argument("count", IntegerArgumentType.integer(1, 256))
                        .executes(ctx -> giveEffect(ctx,
                                IntegerArgumentType.getInteger(ctx, "seconds"),
                                IntegerArgumentType.getInteger(ctx, "amplifier"),
                                !BoolArgumentType.getBool(ctx, "hideParticles"),
                                IntegerArgumentType.getInteger(ctx, "count"))));

        finiteAmplifier = finiteAmplifier.then(finiteHideParticles);
        seconds = seconds.then(finiteAmplifier);
        effectArg = effectArg.then(seconds);

        // .../infinite[/<amplifier>[/<hideParticles>[/<count>]]]
        LiteralArgumentBuilder<CommandSourceStack> infinite = Commands.literal("infinite")
                .executes(ctx -> giveEffect(ctx, -1, 0, true, 1));

        RequiredArgumentBuilder<CommandSourceStack, ?> infiniteAmplifier =
                Commands.argument("amplifier", IntegerArgumentType.integer(0, 255))
                        .executes(ctx -> giveEffect(ctx, -1,
                                IntegerArgumentType.getInteger(ctx, "amplifier"), true, 1));

        RequiredArgumentBuilder<CommandSourceStack, ?> infiniteHideParticles =
                Commands.argument("hideParticles", BoolArgumentType.bool())
                        .executes(ctx -> giveEffect(ctx, -1,
                                IntegerArgumentType.getInteger(ctx, "amplifier"),
                                !BoolArgumentType.getBool(ctx, "hideParticles"), 1));

        infiniteHideParticles = infiniteHideParticles.then(
                Commands.argument("count", IntegerArgumentType.integer(1, 256))
                        .executes(ctx -> giveEffect(ctx, -1,
                                IntegerArgumentType.getInteger(ctx, "amplifier"),
                                !BoolArgumentType.getBool(ctx, "hideParticles"),
                                IntegerArgumentType.getInteger(ctx, "count"))));

        infiniteAmplifier = infiniteAmplifier.then(infiniteHideParticles);
        infinite = infinite.then(infiniteAmplifier);
        effectArg = effectArg.then(infinite);

        LiteralArgumentBuilder<CommandSourceStack> giveRoot = Commands.literal("give")
                .then(Commands.argument("targets", EntityArgument.entities()).then(effectArg));

        dispatcher.register(
                Commands.literal("effect").requires(s -> s.hasPermission(2))
                        .then(clearRoot)
                        .then(giveRoot));
    }

    private static int giveEffect(CommandContext<CommandSourceStack> ctx,
                                  @Nullable Integer seconds, int amplifier, boolean visible, int count)
            throws CommandSyntaxException {
        Collection<? extends Entity> targets = EntityArgument.getEntities(ctx, "targets");
        Holder<MobEffect> holder = ResourceArgument.getMobEffect(ctx, "effect");
        return giveEffect(ctx.getSource(), targets, holder, seconds, amplifier, visible, count);
    }

    private static int giveEffect(CommandSourceStack source, Collection<? extends Entity> targets,
                                  Holder<MobEffect> holder, @Nullable Integer seconds, int amplifier,
                                  boolean visible, int count) throws CommandSyntaxException {
        MobEffect effect = holder.value();
        int duration;
        if (seconds != null) {
            if (effect.isInstantenous()) {
                duration = seconds;
            } else if (seconds == -1) {
                duration = -1;
            } else {
                duration = seconds * 20;
            }
        } else if (effect.isInstantenous()) {
            duration = 1;
        } else {
            duration = 600;
        }

        int affectedTargets = 0;
        for (Entity entity : targets) {
            if (!(entity instanceof LivingEntity living)) continue;
            int appliedToTarget = 0;
            for (int i = 0; i < count; i++) {
                MobEffectInstance instance = new MobEffectInstance(effect, duration, amplifier, false, visible);
                if (living.addEffect(instance, source.getEntity())) {
                    appliedToTarget++;
                }
            }
            if (appliedToTarget > 0) affectedTargets++;
        }

        if (affectedTargets == 0) {
            throw ERROR_GIVE_FAILED.create();
        }

        final int finalDuration = duration;
        if (targets.size() == 1) {
            Entity only = targets.iterator().next();
            if (count > 1) {
                source.sendSuccess(() -> Component.translatable(
                        "commands.effects_overhaul.effect.give.success.single_count",
                        effect.getDisplayName(), only.getDisplayName(), finalDuration / 20, count), true);
            } else {
                source.sendSuccess(() -> Component.translatable(
                        "commands.effect.give.success.single",
                        effect.getDisplayName(), only.getDisplayName(), finalDuration / 20), true);
            }
        } else {
            int targetCount = targets.size();
            if (count > 1) {
                source.sendSuccess(() -> Component.translatable(
                        "commands.effects_overhaul.effect.give.success.multiple_count",
                        effect.getDisplayName(), targetCount, finalDuration / 20, count), true);
            } else {
                source.sendSuccess(() -> Component.translatable(
                        "commands.effect.give.success.multiple",
                        effect.getDisplayName(), targetCount, finalDuration / 20), true);
            }
        }
        return affectedTargets;
    }

    private static int clearEffects(CommandSourceStack source, Collection<? extends Entity> targets)
            throws CommandSyntaxException {
        int cleared = 0;
        for (Entity entity : targets) {
            if (entity instanceof LivingEntity living && living.removeAllEffects()) cleared++;
        }
        if (cleared == 0) throw ERROR_CLEAR_EVERYTHING_FAILED.create();
        if (targets.size() == 1) {
            Entity only = targets.iterator().next();
            source.sendSuccess(() -> Component.translatable(
                    "commands.effect.clear.everything.success.single", only.getDisplayName()), true);
        } else {
            int n = targets.size();
            source.sendSuccess(() -> Component.translatable(
                    "commands.effect.clear.everything.success.multiple", n), true);
        }
        return cleared;
    }

    private static int clearEffect(CommandSourceStack source, Collection<? extends Entity> targets,
                                   Holder<MobEffect> holder) throws CommandSyntaxException {
        MobEffect effect = holder.value();
        int cleared = 0;
        for (Entity entity : targets) {
            if (entity instanceof LivingEntity living && living.removeEffect(effect)) cleared++;
        }
        if (cleared == 0) throw ERROR_CLEAR_SPECIFIC_FAILED.create();
        if (targets.size() == 1) {
            Entity only = targets.iterator().next();
            source.sendSuccess(() -> Component.translatable(
                    "commands.effect.clear.specific.success.single",
                    effect.getDisplayName(), only.getDisplayName()), true);
        } else {
            int n = targets.size();
            source.sendSuccess(() -> Component.translatable(
                    "commands.effect.clear.specific.success.multiple",
                    effect.getDisplayName(), n), true);
        }
        return cleared;
    }
}
