package dev.utherhel.effectoverload.selftest;

import dev.utherhel.effectoverload.Compat;
import java.util.List;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.level.Level;
//? if >=1.20.5 {
/*import net.minecraft.core.Holder;
*///?}
//? if >=1.21 {
/*import dev.utherhel.effectoverload.enchantment.Cleansing;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.enchantment.Enchantment;
*///?} else {
import dev.utherhel.effectoverload.enchantment.Cleansing;
import java.util.UUID;
import net.minecraft.world.item.enchantment.Enchantment;
//?}
//? if >=1.21.6 {
/*import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
*///?}

/**
 * The common calls of the self-test that differ between Minecraft versions (Stonecutter conditions; the active version
 * decides which branch is uncommented). Created by dev/modtest/sync.py when missing; owned by the mod (scenes add their
 * own helpers here).
 */
final class TestCompat {
    private TestCompat() {
    }

    static String versionName() {
//? if >=1.21.6 {
/*        return SharedConstants.getCurrentVersion().name();
*///?} else {
        return SharedConstants.getCurrentVersion().getName();
//?}
    }

    /** Runs a console command as the server (permission level 4, output suppressed). */
    static void command(MinecraftServer server, String command) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
    }

    /** Scoreboard tags of an entity. */
    static Set<String> tags(Entity e) {
//? if >=26.1 {
/*        return e.entityTags();
*///?} else {
        return e.getTags();
//?}
    }

    /** Vanilla attribute id as commands and datapacks spell it: "generic." / "player." prefixes were dropped in 1.21.2. */
    static String attributeId(String name) {
//? if >=1.21.2 {
/*        return "minecraft:" + name;
*///?} else {
        return "minecraft:" + (name.equals("block_interaction_range") || name.equals("entity_interaction_range")
            || name.equals("block_break_speed") ? "player." : "generic.") + name;
//?}
    }

    /** The effect behind a {@code MobEffects} constant (the effect itself up to 1.20.4, its holder from 1.20.5). */
    @SuppressWarnings("unchecked")
    static MobEffect effect(Object vanilla) {
        //? if >=1.20.5 {
        /*return vanilla instanceof Holder ? ((Holder<MobEffect>) vanilla).value() : (MobEffect) vanilla;
        *///?} else {
        return (MobEffect) vanilla;
        //?}
    }

    static boolean hasEffect(String id) {
        return BuiltInRegistries.MOB_EFFECT.containsKey(Compat.id("effect_overload", id));
    }

    static boolean hasAttribute(String id) {
        return BuiltInRegistries.ATTRIBUTE.containsKey(Compat.id("effect_overload", id));
    }

    //? if >=1.21 {
    /*static boolean hasCleansing(MinecraftServer server) {
        return server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Cleansing.KEY).isPresent();
    }

    static Holder<Enchantment> cleansing(MinecraftServer server) {
        return server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Cleansing.KEY);
    }

    // Vanilla's Speed modifier: the ambient dose keeps it.
    static AttributeModifier speedModifier(AttributeInstance speed) {
        return speed.getModifier(Compat.id("minecraft", "effect.speed"));
    }
    *///?} else {
    static boolean hasCleansing(MinecraftServer server) {
        return BuiltInRegistries.ENCHANTMENT.containsKey(Compat.id("effect_overload", "cleansing"));
    }

    static Enchantment cleansing(MinecraftServer server) {
        return Cleansing.instance;
    }

    /** Vanilla's Speed modifier: the ambient dose keeps it. */
    static AttributeModifier speedModifier(AttributeInstance speed) {
        return speed.getModifier(UUID.fromString("91AEAA56-376B-4498-935B-2F7F68070635"));
    }
    //?}

    static LivingEntity pig(MinecraftServer server) {
        //? if >=26.3 {
        /*return net.minecraft.world.entity.EntityTypes.PIG.create(server.overworld(), net.minecraft.world.entity.EntitySpawnReason.LOAD);
        *///?} else if >=1.21.2 {
        /*return EntityType.PIG.create(server.overworld(), net.minecraft.world.entity.EntitySpawnReason.LOAD);
        *///?} else {
        return EntityType.PIG.create(server.overworld());
        //?}
    }

    static CompoundTag save(LivingEntity e) {
        //? if >=1.21.6 {
        /*TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, e.level().registryAccess());
        e.saveWithoutId(out);
        return out.buildResult();
        *///?} else {
        return e.saveWithoutId(new CompoundTag());
        //?}
    }

    static void load(LivingEntity e, CompoundTag tag) {
        //? if >=1.21.6 {
        /*e.load(TagValueInput.create(ProblemReporter.DISCARDING, e.level().registryAccess(), tag));
        *///?} else {
        e.load(tag);
        //?}
    }

    /** How many effects vanilla wrote in its own list of {@code saved}. */
    static int vanillaEffects(CompoundTag saved) {
        //? if >=1.20.2 {
        /*List<CompoundTag> list = Compat.list(saved, "active_effects");
        *///?} else {
        List<CompoundTag> list = Compat.list(saved, "ActiveEffects");
        //?}
        return list == null ? 0 : list.size();
    }

    static String dimension(Level level) {
        //? if >=1.21.11 {
        /*return String.valueOf(level.dimension().identifier());
        *///?} else {
        return String.valueOf(level.dimension().location());
        //?}
    }
}
