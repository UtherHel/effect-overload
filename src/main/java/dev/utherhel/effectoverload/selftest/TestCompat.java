package dev.utherhel.effectoverload.selftest;

import dev.utherhel.effectoverload.Compat;
import dev.utherhel.effectoverload.EffectOverloadApi;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attribute;
import java.util.List;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AreaEffectCloud;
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
    /** Source stand-ins: marker entities from 1.17, invisible armour stands before. */
    //? if >=1.17 {
    static final String MARKER = "minecraft:marker";
    static final String MARKER_NBT = "";
    //?} else {
    /*static final String MARKER = "minecraft:armor_stand";
    static final String MARKER_NBT = ",Marker:1b,Invisible:1b,NoGravity:1b";
    *///?}
    /** The top of the superflat test world's ground (it moved down with the world's bottom in 1.18). */
    //? if >=1.18 {
    static final int GROUND = -60;
    //?} else {
    /*static final int GROUND = 4;
    *///?}

    private TestCompat() {
    }

    static ServerLevel overworld(MinecraftServer server) {
        //? if >=1.16 {
        return server.overworld();
        //?} else {
        /*return server.getLevel(net.minecraft.world.level.dimension.DimensionType.OVERWORLD);
        *///?}
    }

    /** A stack from {@code source}: vanilla's addEffect from 1.17; before, vanilla knows no source and the API adds it. */
    static boolean addEffect(LivingEntity e, MobEffectInstance instance, Entity source) {
        //? if >=1.17 {
        return e.addEffect(instance, source);
        //?} else {
        /*// the scenes same_source / same_source_global do not work with this branch: addStack keys the stack itself and
        // gives it no owner, so stack_same_source (hits, latestBy) never applies
        return EffectOverloadApi.addStack(e, instance, source.getUUID(), source);
        *///?}
    }

    static AttributeInstance speed(LivingEntity e) {
        //? if >=1.16 {
        return e.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        //?} else {
        /*return e.getAttribute(net.minecraft.world.entity.monster.SharedMonsterAttributes.MOVEMENT_SPEED);
        *///?}
    }

    static double value(LivingEntity e, Attribute attribute) {
        return e.getAttribute(Compat.ref(attribute)).getValue();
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
        //? if >=1.19 {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
        //?} else {
        /*server.getCommands().performCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
        *///?}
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
        return Compat.effect(Compat.id("effect_overload", id)) != null; // containsKey is client-only up to 1.15
    }

    static boolean hasAttribute(String id) {
        //? if >=1.16 {
        return Compat.ATTRIBUTES.get(Compat.id("effect_overload", id)) != null;
        //?} else {
        /*return dev.utherhel.effectoverload.attribute.EffectOverloadAttributes.effectAvoidance != null; // no attribute registry
        *///?}
    }

    //? if >=1.21 {
    /*static boolean hasCleansing(MinecraftServer server) {
        return server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Cleansing.KEY).isPresent();
    }

    static Holder<Enchantment> cleansing(MinecraftServer server) {
        return server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Cleansing.KEY);
    }

    // Vanilla's Speed modifier: the ambient stack keeps it.
    static AttributeModifier speedModifier(AttributeInstance speed) {
        return speed.getModifier(Compat.id("minecraft", "effect.speed"));
    }
    *///?} else {
    static boolean hasCleansing(MinecraftServer server) {
        return Cleansing.instance != null;
    }

    static Enchantment cleansing(MinecraftServer server) {
        return Cleansing.instance;
    }

    /** Vanilla's Speed modifier: the ambient stack keeps it. */
    static AttributeModifier speedModifier(AttributeInstance speed) {
        return speed.getModifier(UUID.fromString("91AEAA56-376B-4498-935B-2F7F68070635"));
    }
    //?}

    static LivingEntity pig(MinecraftServer server) {
        //? if >=26.2 {
        /*return net.minecraft.world.entity.EntityTypes.PIG.create(server.overworld(), net.minecraft.world.entity.EntitySpawnReason.LOAD);
        *///?} else if >=1.21.2 {
        /*return EntityType.PIG.create(server.overworld(), net.minecraft.world.entity.EntitySpawnReason.LOAD);
        *///?} else {
        return EntityType.PIG.create(overworld(server));
        //?}
    }

    /** A hit of {@code amount} from {@code attacker} as real melee damage, the hurt cooldown cleared first; true if it hurt. */
    static boolean hurtBy(LivingEntity target, LivingEntity attacker, float amount) {
        Compat.setInvulnerableTime(target, 0);
        return hurtKeepingCooldown(target, attacker, amount);
    }

    /** {@link #hurtBy} without clearing the hurt cooldown first: right after a hit it hurts nothing and returns false. */
    static boolean hurtKeepingCooldown(LivingEntity target, LivingEntity attacker, float amount) {
        DamageSource source = target.damageSources().mobAttack(attacker);
        //? if >=1.21.2 {
        /*return target.hurtServer((ServerLevel) Compat.level(target), source, amount);
        *///?} else {
        return target.hurt(source, amount);
        //?}
    }

    /**
     * An area effect cloud of {@code owner} where it stands, not added to the world (it only has to be the source of an
     * addEffect). The constructor (Level, x, y, z) and setOwner(LivingEntity) are the same from 1.20 to 26.3.
     */
    static Entity cloud(LivingEntity owner) {
        AreaEffectCloud cloud = new AreaEffectCloud(Compat.level(owner), owner.getX(), owner.getY(), owner.getZ());
        cloud.setOwner(owner);
        return cloud;
    }

    /**
     * {@code instance} applied to {@code target} from inside Projectile.onHit of a snowball shot by {@code owner} (see
     * {@link TestBolt}); returns HitTracker.isHit as seen while the effect was applied.
     */
    static boolean projectileHit(LivingEntity target, LivingEntity owner, MobEffectInstance instance) {
        TestBolt bolt = new TestBolt(Compat.level(owner), owner, instance);
        bolt.strike(target);
        return bolt.hitSeen;
    }

    /**
     * A real splash potion of {@code owner} carrying {@code instance}, hitting {@code target} (see {@link TestSplash}):
     * every living entity within 4 blocks of the target is splashed.
     */
    static void splash(LivingEntity target, LivingEntity owner, MobEffectInstance instance) {
        new TestSplash(owner, instance, target).strike(target);
    }

    /** {@link #splash}, the potion also applying {@code onHitEntity} to {@code target} from inside its onHit. */
    static void splash(LivingEntity target, LivingEntity owner, MobEffectInstance instance, MobEffectInstance onHitEntity) {
        TestSplash potion = new TestSplash(owner, instance, target);
        potion.alsoOnHitEntity = onHitEntity;
        potion.strike(target);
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
        *///?} else if >=1.16 {
        return String.valueOf(level.dimension().location());
        //?} else {
        /*return String.valueOf(net.minecraft.world.level.dimension.DimensionType.getName(level.getDimension().getType()));
        *///?}
    }
}
