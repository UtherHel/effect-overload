package dev.utherhel.effectoverload.command;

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
 * Adds one branch to vanilla's {@code /effect}: {@code /effect give <targets> <effect> <seconds|infinite> <amplifier>
 * <hideParticles> <stacks>} gives that many separate stacks (1-256). ({@code infinite} exists from 1.19.4, like in
 * vanilla.)
 *
 * <p>The rest of {@code /effect} stays vanilla's own command: its {@code give} goes through {@code addEffect} and its
 * {@code clear} through {@code removeEffect} / {@code removeAllEffects}, which the mod takes over, so they already work
 * on the stacks. The branch is merged into the tree vanilla just registered (Brigadier merges nodes of the same name
 * and keeps their commands), from the tail of {@code EffectCommands.register}: that runs in every version and loader
 * the mod supports, also where no command registration event exists (Fabric 1.14 - 1.15 without the v1 API module),
 * and other mods' changes to {@code /effect} stay in place.
 */
public final class EffectCommand {
    private static final SimpleCommandExceptionType GIVE_FAILED =
        new SimpleCommandExceptionType(Compat.text("commands.effect.give.failed"));

    private EffectCommand() {
    }

    /** {@code context}: the command build context from 1.19.3, null before. */
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, Object context) {
        // only the path down to <hideParticles> is repeated (without commands: vanilla's stay); <stacks> is new
        ArgumentBuilder<CommandSourceStack, ?> effect = Commands.argument("effect", effectArgument(context))
            .then(stacks(Commands.argument("seconds", IntegerArgumentType.integer(1, 1000000)), false));
        //? if >=1.19.4 {
        effect.then(stacks(Commands.literal("infinite"), true));
        //?}
        dispatcher.register(Commands.literal("effect")
            .then(Commands.literal("give")
                .then(Commands.argument("targets", EntityArgument.entities())
                    .then(effect))));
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

    /** {@code <amplifier> <hideParticles> <stacks>} under a seconds / infinite node. */
    private static ArgumentBuilder<CommandSourceStack, ?> stacks(ArgumentBuilder<CommandSourceStack, ?> duration, boolean infinite) {
        return duration.then(Commands.argument("amplifier", IntegerArgumentType.integer(0, 255))
            .then(Commands.argument("hideParticles", BoolArgumentType.bool())
                .then(Commands.argument("stacks", IntegerArgumentType.integer(1, 256))
                    .executes(c -> give(c, infinite ? -1 : IntegerArgumentType.getInteger(c, "seconds"),
                        IntegerArgumentType.getInteger(c, "amplifier"), !BoolArgumentType.getBool(c, "hideParticles"),
                        IntegerArgumentType.getInteger(c, "stacks"))))));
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

    private static int give(CommandContext<CommandSourceStack> c, int seconds, int amplifier, boolean visible, int stacks)
            throws CommandSyntaxException {
        CommandSourceStack source = c.getSource();
        Collection<? extends Entity> targets = EntityArgument.getEntities(c, "targets");
        MobEffect effect = effect(c);
        int duration;
        if (effect.isInstantenous()) duration = seconds;
        else duration = seconds == -1 ? infiniteTicks() : seconds * 20;

        int affected = 0;
        int added = 0; // new stacks: a single-stack effect or a full max_stacks set refreshes instead of adding
        for (Entity target : targets) {
            if (!(target instanceof LivingEntity)) continue;
            LivingEntity living = (LivingEntity) target;
            int before = EffectOverloadApi.count(living, effect);
            boolean any = false;
            for (int i = 0; i < stacks; i++) {
                MobEffectInstance instance = new MobEffectInstance(Compat.ref(effect), duration, amplifier, false, visible);
                any |= EffectOverloadApi.addStack(living, instance, UUID.randomUUID(), source.getEntity());
            }
            if (any) affected++;
            added += Math.max(0, EffectOverloadApi.count(living, effect) - before);
        }
        if (affected == 0) throw GIVE_FAILED.create();

        // vanilla's /effect reads the number of an instant effect as ticks and its message shows no duration: the
        // instant keys leave it out too, the infinite keys say "infinite" instead of a number of seconds
        boolean instant = effect.isInstantenous();
        boolean infinite = !instant && seconds == -1;
        int secs = duration / 20;
        Component name = effect.getDisplayName();
        int n = added;
        if (n == 0) { // every stack refreshed an existing one: a single-stack effect or max_stacks reached
            if (targets.size() == 1) {
                Component who = targets.iterator().next().getDisplayName();
                success(source, () -> Compat.textWithFallback("commands.effect_overload.effect.give.refreshed.single",
                    "Refreshed %s on %s. No new stack: this effect has one stack or has reached its stack limit", name, who));
            } else {
                int count = targets.size();
                success(source, () -> Compat.textWithFallback("commands.effect_overload.effect.give.refreshed.multiple",
                    "Refreshed %s on %s targets. No new stack: this effect has one stack or has reached its stack limit", name, count));
            }
        } else if (targets.size() == 1) {
            Component who = targets.iterator().next().getDisplayName();
            if (instant) success(source, () -> Compat.textWithFallback("commands.effect_overload.effect.give.single.instant",
                "Applied %2$s to %3$s (new stacks: %1$s)", n, name, who));
            else if (infinite) success(source, () -> Compat.textWithFallback("commands.effect_overload.effect.give.single.infinite",
                "Applied %2$s to %3$s for an infinite duration (new stacks: %1$s)", n, name, who));
            else success(source, () -> Compat.textWithFallback("commands.effect_overload.effect.give.single",
                "Applied %2$s to %3$s for %4$s seconds (new stacks: %1$s)", n, name, who, secs));
        } else {
            int count = targets.size();
            if (instant) success(source, () -> Compat.textWithFallback("commands.effect_overload.effect.give.multiple.instant",
                "Applied %2$s to %3$s targets (new stacks: %1$s)", n, name, count));
            else if (infinite) success(source, () -> Compat.textWithFallback("commands.effect_overload.effect.give.multiple.infinite",
                "Applied %2$s to %3$s targets for an infinite duration (new stacks: %1$s)", n, name, count));
            else success(source, () -> Compat.textWithFallback("commands.effect_overload.effect.give.multiple",
                "Applied %2$s to %3$s targets for %4$s seconds (new stacks: %1$s)", n, name, count, secs));
        }
        return affected;
    }
}
