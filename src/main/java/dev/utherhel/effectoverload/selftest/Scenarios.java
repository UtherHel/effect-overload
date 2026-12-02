package dev.utherhel.effectoverload.selftest;

import dev.utherhel.effectoverload.Compat;
import dev.utherhel.effectoverload.EffectOverload;
import dev.utherhel.effectoverload.EffectOverloadApi;
import dev.utherhel.effectoverload.attribute.EffectOverloadAttributes;
import dev.utherhel.effectoverload.config.EffectOverloadSettings;
import dev.utherhel.effectoverload.stack.EffectStack;
import dev.utherhel.effectoverload.stack.EffectStacks;
import dev.utherhel.effectoverload.stack.HitTracker;
import dev.utherhel.effectoverload.stack.StackHolder;
import dev.utherhel.effectoverload.effect.EffectOverloadEffects;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Server scenes of Effect Overload: pigs take stacks from marker entities standing in for the sources. Each scene checks one
 * rule through the plain vanilla calls ({@code addEffect}, {@code getActiveEffects}, {@code removeEffect}) the rest of
 * the game uses. Several of them failed in Effects Overhaul 1.0.0 (absorption, beacons and wither roses piling up
 * instances, level II of a duration effect, the vanilla save format, milk on Forge).
 */
final class Scenarios {
    private static CompoundTag saved;
    private static float hurtOne, hurtThree;
    // same_source, same_source_global
    private static CompoundTag sameSourceSaved;
    private static final List<UUID> sameSourceIds = new ArrayList<>();
    private static UUID latestId;
    private static Entity cloud1, cloud2;
    private static int hurtFailures, cloudCount, offCount;
    private static boolean lastHitSeen, boltsSeen, cooldownHurt;
    private static byte[] configBackup;
    private static boolean configChanged;

    private Scenarios() {
    }

    private static void reset(MinecraftServer srv, String... tags) {
        Probe.cmd(srv, "gamerule doMobSpawning false", "difficulty normal", "kill @e[type=!minecraft:player]");
        for (String t : tags) {
            String type = t.startsWith("src") ? TestCompat.MARKER : "minecraft:pig";
            Probe.cmd(srv, "summon " + type + " 0 " + TestCompat.GROUND + " " + (t.hashCode() & 7) + " {NoAI:1b,Silent:1b,PersistenceRequired:1b" + (t.startsWith("src") ? TestCompat.MARKER_NBT : "") + ",Tags:[\"mt_" + t + "\"]}");
        }
    }

    private static LivingEntity pig(MinecraftServer srv, String tag) {
        return Probe.living(srv, "mt_" + tag);
    }

    private static Entity src(MinecraftServer srv, String tag) {
        return Probe.tagged(srv, "mt_" + tag).get(0);
    }

    /** {@code effect}: a {@code MobEffects} constant or one of the mod's effects. */
    private static String count(LivingEntity e, Object effect, int expected) {
        MobEffect m = TestCompat.effect(effect);
        int n = EffectOverloadApi.count(e, m);
        return n == expected ? null : m.getDescriptionId() + ": " + n + " stacks, expected " + expected;
    }

    /** A vanilla effect by its id ("haste"): the MobEffects field names change between versions. */
    private static MobEffect byId(String path) {
        return Compat.effect(Compat.id("minecraft", path));
    }

    private static MobEffectInstance stack(String path, int ticks, int amplifier) {
        return new MobEffectInstance(Compat.ref(byId(path)), ticks, amplifier);
    }

    private static String count(LivingEntity e, String path, int expected) {
        return count(e, (Object) byId(path), expected);
    }

    /** Regeneration's file in the test data pack (dev/modtest.toml files_server). */
    static final String TEST_PACK_REGENERATION = "world/datapacks/eo_test/data/minecraft/effect_overload/effect/regeneration.json";

    private static void writeRegenerationCap(int stacks) {
        try {
            java.nio.file.Files.write(java.nio.file.Paths.get(TEST_PACK_REGENERATION),
                ("{\"max_stacks\": " + stacks + "}\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (java.io.IOException e) {
            throw new IllegalStateException("could not write " + TEST_PACK_REGENERATION, e);
        }
    }

    private static MobEffectInstance speed(int ticks) {
        return new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, 0);
    }

    /* ---------------------------------------------------------------- stack_same_source */

    private static MobEffect healthBoost() {
        return byId("health_boost");
    }

    /** Health Boost I: stack_same_source true in the test pack (dev/modtest.toml), max_stacks 8 from the mod's own file. */
    private static MobEffectInstance healthBoost(int ticks) {
        return stack("health_boost", ticks, 0);
    }

    private static EffectStacks stacksOf(LivingEntity e) {
        return StackHolder.of(e).effectoverload$stacks();
    }

    /**
     * A hit from {@code attacker} through real melee damage (the hurt cooldown cleared first, the health topped up after)
     * and then its effect, in the same tick. A hit that does not hurt only counts against the checks (their messages say
     * so): a step that throws would skip the rest of its scene, the config restore of same_source_global included.
     */
    private static void hitAndApply(LivingEntity target, LivingEntity attacker, MobEffectInstance instance) {
        if (!TestCompat.hurtBy(target, attacker, 0.5F)) hurtFailures++;
        lastHitSeen = HitTracker.isHit(target, attacker);
        target.setHealth(target.getMaxHealth());
        TestCompat.addEffect(target, instance, attacker);
    }

    private static String hitInfo(String fail) {
        return fail == null ? null : fail + " (hits that did not hurt: " + hurtFailures + ", HitTracker.isHit after the last hit: "
            + lastHitSeen + ")";
    }

    private static String describe(List<EffectStack> list) {
        StringBuilder b = new StringBuilder("[");
        for (EffectStack d : list) {
            if (b.length() > 1) b.append(", ");
            b.append(d.instance().getDuration()).append(" ticks, owner ").append(d.owner());
        }
        return b.append(']').toString();
    }

    /** null when every stack in {@code list} is owned by {@code owner}. */
    private static String ownedBy(List<EffectStack> list, Entity owner) {
        for (EffectStack d : list) {
            if (!owner.getUUID().equals(d.owner())) return "a stack owned by " + d.owner() + ", expected " + owner.getUUID() + ": " + describe(list);
        }
        return null;
    }

    private static Path configFile() {
        return EffectOverload.platform().configDir().resolve(EffectOverloadSettings.CONFIG_FILE);
    }

    /** Turns stack_same_source on in the general config, keeping the rest of the test config; restoreConfig puts the file back. */
    private static void enableSameSourceInConfig() {
        Path file = configFile();
        try {
            byte[] old = Files.exists(file) ? Files.readAllBytes(file) : null;
            JsonObject o = old == null ? new JsonObject()
                : JsonParser.parseString(new String(old, StandardCharsets.UTF_8)).getAsJsonObject();
            o.addProperty("stack_same_source", true);
            if (!configChanged) {
                configBackup = old;
                configChanged = true;
            }
            Files.write(file, (o + "\n").getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("could not write " + file, e);
        }
    }

    /** Puts back the config file enableSameSourceInConfig changed (also run by the reload scene, in case a scene failed). */
    private static void restoreConfig() {
        if (!configChanged) return;
        Path file = configFile();
        try {
            if (configBackup == null) Files.deleteIfExists(file);
            else Files.write(file, configBackup);
        } catch (IOException e) {
            throw new IllegalStateException("could not restore " + file, e);
        }
        configChanged = false;
        configBackup = null;
    }

    static void server(Script<MinecraftServer> s) {
        if (s.scene("content")) {
            s.run(srv -> reset(srv, "pig"))
                .waitTicks(2)
                .check("registered", srv -> {
                    for (String id : new String[]{"warding", "immunity", "vulnerability", "potency", "dissipation"}) {
                        if (!TestCompat.hasEffect(id)) return "no effect effect_overload:" + id;
                    }
                    if (!TestCompat.hasCleansing(srv)) return "no enchantment";
                    return !TestCompat.hasAttribute("harmful_effect_avoidance")
                        ? "no attribute effect_overload:harmful_effect_avoidance" : null;
                })
                .check("living_has_attributes", srv -> {
                    LivingEntity p = pig(srv, "pig");
                    return p.getAttribute(Compat.ref(EffectOverloadAttributes.effectAvoidance)) != null
                        && p.getAttribute(Compat.ref(EffectOverloadAttributes.duration(MobEffectCategory.HARMFUL))) != null ? null
                        : "a pig has no Effect Overload attributes";
                })
                .check("effect_files", srv -> {
                    EffectOverloadSettings st = EffectOverloadSettings.of(srv);
                    if (!st.singleStack(TestCompat.effect(MobEffects.NIGHT_VISION))) return "night vision is not single stack (the mod's effect files not read?)";
                    return st.maxStacks(TestCompat.effect(MobEffects.MOVEMENT_SPEED)) == 8 ? null
                        : "speed takes " + st.maxStacks(TestCompat.effect(MobEffects.MOVEMENT_SPEED)) + " stacks, its file says 8";
                });
        }

        if (s.scene("stacks")) {
            s.run(srv -> reset(srv, "pig", "src1", "src2"))
                .waitTicks(2)
                .run(srv -> {
                    LivingEntity p = pig(srv, "pig");
                    TestCompat.addEffect(p, speed(600), src(srv, "src1"));
                    TestCompat.addEffect(p, speed(600), src(srv, "src2"));
                })
                .check("two_sources_two_stacks", srv -> {
                    LivingEntity p = pig(srv, "pig");
                    String c = count(p, MobEffects.MOVEMENT_SPEED, 2);
                    if (c != null) return c;
                    return p.getActiveEffects().size() == 2 && p.hasEffect(MobEffects.MOVEMENT_SPEED)
                        && p.getEffect(MobEffects.MOVEMENT_SPEED) != null ? null
                        : "getActiveEffects " + p.getActiveEffects().size() + ", hasEffect " + p.hasEffect(MobEffects.MOVEMENT_SPEED);
                })
                .check("speed_stacks", srv -> {
                    AttributeInstance a = TestCompat.speed(pig(srv, "pig"));
                    return Probe.near("pig speed", a.getValue(), a.getBaseValue() * 1.2 * 1.2, 1.0E-4);
                })
                .run(srv -> TestCompat.addEffect(pig(srv, "pig"), speed(1200), src(srv, "src1")))
                .check("same_source_refreshes", srv -> {
                    LivingEntity p = pig(srv, "pig");
                    String c = count(p, MobEffects.MOVEMENT_SPEED, 2);
                    if (c != null) return c;
                    for (EffectStack d : EffectOverloadApi.stacks(p)) {
                        if (src(srv, "src1").getUUID().equals(d.source()) && d.instance().getDuration() > 1000) return null;
                    }
                    return "src1's stack was not extended to 1200 ticks";
                })
                .run(srv -> {
                    LivingEntity p = pig(srv, "pig");
                    p.addEffect(speed(300)); // potion, beacon, block: no source
                    p.addEffect(speed(300));
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 0, true, true));
                })
                .check("ambient_is_one_stack", srv -> count(pig(srv, "pig"), MobEffects.MOVEMENT_SPEED, 3))
                .check("ambient_keeps_vanilla_modifier", srv -> TestCompat.speedModifier(TestCompat.speed(pig(srv, "pig")))
                    != null ? null : "the ambient Speed stack does not use vanilla's modifier UUID")
                .run(srv -> pig(srv, "pig").removeEffect(MobEffects.MOVEMENT_SPEED))
                .check("remove_clears_every_stack", srv -> {
                    LivingEntity p = pig(srv, "pig");
                    String c = count(p, MobEffects.MOVEMENT_SPEED, 0);
                    if (c != null) return c;
                    AttributeInstance a = TestCompat.speed(p);
                    return a.getModifiers().isEmpty() ? null : "modifiers left on speed: " + a.getModifiers();
                });
        }

        if (s.scene("single_stack")) {
            s.run(srv -> reset(srv, "pig", "src1", "src2"))
                .waitTicks(2)
                .run(srv -> {
                    LivingEntity p = pig(srv, "pig");
                    TestCompat.addEffect(p, new MobEffectInstance(MobEffects.NIGHT_VISION, 600), src(srv, "src1"));
                    TestCompat.addEffect(p, new MobEffectInstance(MobEffects.NIGHT_VISION, 600), src(srv, "src2"));
                })
                .check("night_vision_one_stack", srv -> count(pig(srv, "pig"), MobEffects.NIGHT_VISION, 1));
        }

        if (s.scene("max_stacks")) {
            s.run(srv -> reset(srv, "pig"))
                .waitTicks(2)
                .run(srv -> {
                    LivingEntity p = pig(srv, "pig");
                    for (int i = 0; i < 12; i++) EffectOverloadApi.addStack(p, speed(200 + i * 20), UUID.randomUUID(), null);
                })
                .check("capped", srv -> count(pig(srv, "pig"), MobEffects.MOVEMENT_SPEED,
                    EffectOverloadSettings.of(srv).maxStacks(TestCompat.effect(MobEffects.MOVEMENT_SPEED))))
                .check("full_set_refreshes_the_shortest", srv -> {
                    // 200, 220 ... 340 fill the 8 stacks; 360 ... 420 then refresh the four that end first (200 ... 260)
                    for (EffectStack d : EffectOverloadApi.stacks(pig(srv, "pig"))) {
                        if (d.instance().getDuration() < 270) return "a stack of " + d.instance().getDuration() + " ticks is left";
                    }
                    return null;
                })
                // the mod's poison.json: "max_stacks": "unlimited"
                .run(srv -> {
                    LivingEntity p = pig(srv, "pig");
                    for (int i = 0; i < 20; i++) EffectOverloadApi.addStack(p, new MobEffectInstance(MobEffects.POISON, 400, 0), UUID.randomUUID(), null);
                })
                .check("poison_unlimited", srv -> count(pig(srv, "pig"), MobEffects.POISON, 20));
        }

        if (s.scene("absorption")) {
            s.run(srv -> reset(srv, "pig", "src1", "src2"))
                .waitTicks(2)
                .run(srv -> {
                    LivingEntity p = pig(srv, "pig");
                    TestCompat.addEffect(p, new MobEffectInstance(MobEffects.ABSORPTION, 600, 0), src(srv, "src1"));
                    TestCompat.addEffect(p, new MobEffectInstance(MobEffects.ABSORPTION, 600, 0), src(srv, "src2"));
                })
                //? if >=1.20.2 {
                /*// from 1.20.2 Absorption raises the cap (max_absorption: one modifier per stack) and tops the hearts up
                .check("absorption_cap", srv -> Probe.near("max absorption",
                    pig(srv, "pig").getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MAX_ABSORPTION), 8.0, 1.0E-4))
                .check("absorption_hearts", srv -> pig(srv, "pig").getAbsorptionAmount() >= 4.0F ? null
                    : "absorption = " + pig(srv, "pig").getAbsorptionAmount())
                *///?} else {
                .check("absorption_hearts", srv -> Probe.near("absorption", pig(srv, "pig").getAbsorptionAmount(), 8.0, 1.0E-4))
                //?}
                .run(srv -> pig(srv, "pig").removeEffect(MobEffects.ABSORPTION))
                .check("absorption_removed", srv -> Probe.near("absorption", pig(srv, "pig").getAbsorptionAmount(), 0.0, 1.0E-4));
        }

        if (s.scene("poison_stacks_hurt")) {
            s.run(srv -> reset(srv, "one", "three", "src1", "src2", "src3"))
                .waitTicks(2)
                .run(srv -> {
                    TestCompat.addEffect(pig(srv, "one"), new MobEffectInstance(MobEffects.POISON, 200, 0), src(srv, "src1"));
                    for (String t : new String[]{"src1", "src2", "src3"}) {
                        TestCompat.addEffect(pig(srv, "three"), new MobEffectInstance(MobEffects.POISON, 200, 0), src(srv, t));
                    }
                })
                .waitTicks(60)
                .run(srv -> {
                    hurtOne = pig(srv, "one").getMaxHealth() - pig(srv, "one").getHealth();
                    hurtThree = pig(srv, "three").getMaxHealth() - pig(srv, "three").getHealth();
                })
                .check("three_stacks_hurt_more", srv -> hurtOne > 0 && hurtThree >= hurtOne * 2 ? null
                    : "one stack took " + hurtOne + " health, three stacks " + hurtThree);
        }

        if (s.scene("expiry")) {
            s.run(srv -> reset(srv, "pig", "src1", "src2"))
                .waitTicks(2)
                .run(srv -> {
                    LivingEntity p = pig(srv, "pig");
                    TestCompat.addEffect(p, speed(20), src(srv, "src1"));
                    TestCompat.addEffect(p, speed(600), src(srv, "src2"));
                })
                .waitTicks(40)
                .check("short_stack_ran_out", srv -> count(pig(srv, "pig"), MobEffects.MOVEMENT_SPEED, 1))
                .check("its_modifier_went_with_it", srv -> {
                    AttributeInstance a = TestCompat.speed(pig(srv, "pig"));
                    return Probe.near("pig speed", a.getValue(), a.getBaseValue() * 1.2, 1.0E-4);
                });
        }

        if (s.scene("save_load")) {
            s.run(srv -> reset(srv, "pig", "src1", "src2"))
                .waitTicks(2)
                .run(srv -> {
                    LivingEntity p = pig(srv, "pig");
                    TestCompat.addEffect(p, speed(600), src(srv, "src1"));
                    TestCompat.addEffect(p, new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 1), src(srv, "src2"));
                    p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 0));
                    saved = TestCompat.save(p);
                })
                .check("vanilla_format_too", srv -> {
                    int vanilla = TestCompat.vanillaEffects(saved);
                    return vanilla == 2 ? null : "ActiveEffects has " + vanilla + " entries, expected the "
                        + "strongest Speed and Regeneration";
                })
                .check("stacks_survive", srv -> {
                    LivingEntity copy = TestCompat.pig(srv);
                    TestCompat.load(copy, saved);
                    String c = count(copy, MobEffects.MOVEMENT_SPEED, 2);
                    if (c != null) return c;
                    MobEffectInstance strongest = copy.getEffect(MobEffects.MOVEMENT_SPEED);
                    return strongest != null && strongest.getAmplifier() == 1 ? null : "getEffect is not the level II stack";
                })
                .check("vanilla_save_imports", srv -> {
                    CompoundTag plain = saved.copy();
                    plain.remove("effect_overload:stacks");
                    LivingEntity copy = TestCompat.pig(srv);
                    TestCompat.load(copy, plain);
                    return count(copy, MobEffects.MOVEMENT_SPEED, 1) == null && copy.hasEffect(MobEffects.REGENERATION) ? null
                        : "a save without Effect Overload's tag: " + copy.getActiveEffects();
                });
        }

        if (s.scene("avoidance")) {
            s.run(srv -> reset(srv, "pig", "src1"))
                .waitTicks(2)
                .run(srv -> pig(srv, "pig").getAttribute(Compat.ref(EffectOverloadAttributes.avoidance(MobEffectCategory.HARMFUL))).setBaseValue(1.0))
                .check("harmful_avoided", srv -> !TestCompat.addEffect(pig(srv, "pig"), new MobEffectInstance(MobEffects.POISON, 200), src(srv, "src1"))
                    && count(pig(srv, "pig"), MobEffects.POISON, 0) == null ? null : "poison went through 100% avoidance")
                .check("beneficial_not_avoided", srv -> TestCompat.addEffect(pig(srv, "pig"), speed(200), src(srv, "src1")) ? null
                    : "speed was avoided by the harmful avoidance");
        }

        if (s.scene("duration")) {
            s.run(srv -> reset(srv, "pig", "pig2", "src1"))
                .waitTicks(2)
                .run(srv -> {
                    LivingEntity p = pig(srv, "pig");
                    p.getAttribute(Compat.ref(EffectOverloadAttributes.duration(MobEffectCategory.HARMFUL))).setBaseValue(0.5);
                    TestCompat.addEffect(p, new MobEffectInstance(MobEffects.POISON, 200), src(srv, "src1"));
                    LivingEntity q = pig(srv, "pig2");
                    q.addEffect(new MobEffectInstance(Compat.ref(EffectOverloadEffects.dissipation), 1000, 1)); // level II: x0.25
                    TestCompat.addEffect(q, speed(400), src(srv, "src1"));
                })
                .check("harmful_halved", srv -> {
                    MobEffectInstance i = pig(srv, "pig").getEffect(MobEffects.POISON);
                    return i != null && i.getDuration() <= 100 && i.getDuration() > 90 ? null : "poison lasts " + i;
                })
                .check("dissipation_ii_quarters", srv -> {
                    MobEffectInstance i = pig(srv, "pig2").getEffect(MobEffects.MOVEMENT_SPEED);
                    return i != null && i.getDuration() <= 100 && i.getDuration() > 90 ? null
                        : "speed under Dissipation II lasts " + i + " (expected 100 ticks; 1.0.0 dropped it)";
                });
        }

        if (s.scene("cleansing")) {
            s.run(srv -> reset(srv, "pig"))
                .waitTicks(2)
                .run(srv -> {
                    ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
                    helmet.enchant(TestCompat.cleansing(srv), 4);
                    pig(srv, "pig").setItemSlot(EquipmentSlot.HEAD, helmet);
                })
                .waitTicks(12) // up to 1.15 the armour is checked every 10 ticks
                .check("helmet_iv", srv -> {
                    //? if >=1.21 {
                    /*double perLevel = -0.03125; // the enchantment's own data file
                    *///?} else {
                    double perLevel = EffectOverloadSettings.of(srv).cleansingPerLevel; // the test config: -0.0625
                    //?}
                    return Probe.near("harmful duration",
                        TestCompat.value(pig(srv, "pig"), EffectOverloadAttributes.duration(MobEffectCategory.HARMFUL)), 1.0 + 4 * perLevel, 1.0E-6);
                })
                .run(srv -> pig(srv, "pig").setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY))
                .waitTicks(12) // up to 1.15 the armour is checked every 10 ticks
                .check("helmet_off", srv -> Probe.near("harmful duration",
                    TestCompat.value(pig(srv, "pig"), EffectOverloadAttributes.duration(MobEffectCategory.HARMFUL)), 1.0, 1.0E-6));
        }

        if (s.scene("command")) {
            s.run(srv -> reset(srv, "pig"))
                .waitTicks(2)
                .run(srv -> Probe.cmd(srv, "effect give @e[tag=mt_pig] minecraft:strength 30 0 true 3"))
                .check("three_stacks", srv -> count(pig(srv, "pig"), MobEffects.DAMAGE_BOOST, 3))
                .run(srv -> Probe.cmd(srv, "effect give @e[tag=mt_pig] minecraft:strength 30 0"))
                .check("console_stack_added", srv -> count(pig(srv, "pig"), MobEffects.DAMAGE_BOOST, 4))
                .run(srv -> Probe.cmd(srv, "effect clear @e[tag=mt_pig] minecraft:strength"))
                .check("cleared", srv -> count(pig(srv, "pig"), MobEffects.DAMAGE_BOOST, 0));
        }

        if (s.scene("milk")) {
            s.run(srv -> reset(srv, "pig", "src1", "src2"))
                .waitTicks(2)
                .run(srv -> {
                    LivingEntity p = pig(srv, "pig");
                    TestCompat.addEffect(p, speed(600), src(srv, "src1"));
                    TestCompat.addEffect(p, speed(600), src(srv, "src2"));
                    p.addEffect(new MobEffectInstance(MobEffects.POISON, 600));
                    new ItemStack(Items.MILK_BUCKET).finishUsingItem(TestCompat.overworld(srv), p);
                })
                .check("milk_cures_every_stack", srv -> pig(srv, "pig").getActiveEffects().isEmpty() ? null
                    : "left after milk: " + pig(srv, "pig").getActiveEffects())
                .run(srv -> Probe.cmd(srv, "kill @e[type=!minecraft:player]"));
        }

        // the test config and data pack (dev/modtest.toml) override the mod's general parameters and effect files
        if (s.scene("data_pack")) {
            s.run(srv -> reset(srv, "pig", "pig2", "src1", "src2", "src3"))
                .waitTicks(2)
                .check("config_file", srv -> EffectOverloadSettings.of(srv).cleansingPerLevel == -0.0625 ? null
                    : "cleansing_per_level " + EffectOverloadSettings.of(srv).cleansingPerLevel + ", config/effect_overload.json says -0.0625")
                .check("pack_overrides_effect_file", srv -> {
                    EffectOverloadSettings st = EffectOverloadSettings.of(srv);
                    if (!st.singleStack(byId("haste"))) return "haste is not single stack (the test data pack is not loaded?)";
                    return !st.unavoidable(byId("haste")) ? null : "the pack's haste.json dropped the mod's other fields";
                })
                .run(srv -> {
                    for (String t : new String[]{"src1", "src2", "src3"}) TestCompat.addEffect(pig(srv, "pig"), stack("regeneration", 600, 0), src(srv, t));
                })
                .check("effect_max_stacks", srv -> count(pig(srv, "pig"), "regeneration", 2))
                .run(srv -> {
                    LivingEntity q = pig(srv, "pig2");
                    q.addEffect(new MobEffectInstance(Compat.ref(EffectOverloadEffects.immunity), 1000, 3)); // avoids any effect
                    TestCompat.addEffect(q, stack("luck", 400, 0), src(srv, "src1"));
                    TestCompat.addEffect(q, speed(400), src(srv, "src1"));
                })
                .check("effect_not_avoidable", srv -> {
                    String c = count(pig(srv, "pig2"), "luck", 1);
                    return c != null ? c : count(pig(srv, "pig2"), MobEffects.MOVEMENT_SPEED, 0);
                })
                .run(srv -> {
                    LivingEntity p = pig(srv, "pig");
                    p.addEffect(new MobEffectInstance(Compat.ref(EffectOverloadEffects.vulnerability), 1000, 0)); // harmful x1.5
                    TestCompat.addEffect(p, stack("unluck", 200, 0), src(srv, "src1"));
                    TestCompat.addEffect(p, stack("weakness", 200, 0), src(srv, "src1"));
                })
                .check("effect_duration_scaling", srv -> {
                    MobEffectInstance unluck = pig(srv, "pig").getEffect(Compat.ref(byId("unluck")));
                    MobEffectInstance weakness = pig(srv, "pig").getEffect(Compat.ref(byId("weakness")));
                    return unluck != null && unluck.getDuration() <= 200 && weakness != null && weakness.getDuration() > 250 ? null
                        : "under Vulnerability: unluck (fixed) " + unluck + ", weakness " + weakness;
                })
                .run(srv -> pig(srv, "pig").addEffect(new MobEffectInstance(Compat.ref(EffectOverloadEffects.warding), 1000, 0)))
                .check("effect_strength", srv -> {
                    String c = Probe.near("harmful avoidance under Warding I",
                        TestCompat.value(pig(srv, "pig"), EffectOverloadAttributes.avoidance(MobEffectCategory.HARMFUL)), 0.5, 1.0E-6);
                    return c == null ? null : c + " (settings: " + EffectOverloadSettings.of(srv).effectStrength("effect_overload:warding", -1)
                        + ", modifiers " + pig(srv, "pig").getAttribute(Compat.ref(EffectOverloadAttributes.avoidance(MobEffectCategory.HARMFUL))).getModifiers()
                        + ", effects " + pig(srv, "pig").getActiveEffects() + ")";
                });
        }

        // stack_same_source: off in the general config (the default); the test pack turns it on for Health Boost and off
        // for Slowness. Pigs att1 / att2 are the attackers (NoAI): their hits are real damage, each on a tick of its own.
        // Pig spl stands 12 blocks off the others: a splash potion splashes every living entity within 4 blocks.
        if (s.scene("same_source")) {
            s.run(srv -> {
                reset(srv, "pig", "amb", "cld", "prj", "off", "cmd", "spl", "spd", "cd", "one", "ins", "att1", "att2");
                Probe.cmd(srv, "tp @e[tag=mt_spl] 12 " + TestCompat.GROUND + " 4", "tp @e[tag=mt_spd] -12 " + TestCompat.GROUND + " 4");
                sameSourceIds.clear();
                hurtFailures = 0;
            })
                .waitTicks(2)
                .check("default_off", srv -> {
                    EffectOverloadSettings st = EffectOverloadSettings.of(srv);
                    if (st.stackSameSource) return "stack_same_source is on in the general config, the default is false";
                    if (st.stackSameSource(TestCompat.effect(MobEffects.MOVEMENT_SPEED))) return "speed stacks by hits, its file has no stack_same_source";
                    if (!st.stackSameSource(healthBoost())) return "health_boost.json of the test pack (stack_same_source true) is not applied";
                    return st.stackSameSource(TestCompat.effect(MobEffects.NIGHT_VISION)) ? "night vision (single stack) stacks by hits" : null;
                });
            for (int i = 0; i < 3; i++) {
                s.waitTicks(2).run(srv -> hitAndApply(pig(srv, "pig"), pig(srv, "att1"), healthBoost(600)));
            }
            s.check("hit_adds", srv -> {
                List<EffectStack> list = stacksOf(pig(srv, "pig")).of(healthBoost());
                Set<UUID> ids = new HashSet<>();
                for (EffectStack d : list) ids.add(d.id());
                if (list.size() != 3 || ids.size() != 3) return hitInfo(list.size() + " stacks (" + ids.size() + " ids) after 3 hits from att1, expected 3: " + describe(list));
                sameSourceIds.addAll(ids);
                return hitInfo(ownedBy(list, pig(srv, "att1")));
            })
                .check("own_modifiers", srv -> {
                    LivingEntity p = pig(srv, "pig");
                    int n = EffectOverloadApi.count(p, healthBoost());
                    if (n != 3) return n + " Health Boost stacks, expected 3";
                    return Probe.near("max health with 3 stacks of Health Boost I", p.getMaxHealth(),
                        p.getAttribute(Attributes.MAX_HEALTH).getBaseValue() + 4.0 * n, 1.0E-4);
                })
                .waitTicks(2)
                .run(srv -> {
                    LivingEntity p = pig(srv, "pig");
                    EffectStack last = stacksOf(p).latestBy(healthBoost(), pig(srv, "att1").getUUID());
                    latestId = last == null ? null : last.id();
                    TestCompat.addEffect(p, healthBoost(1200), pig(srv, "att1")); // no damage on this tick
                })
                .check("no_hit_refreshes_latest", srv -> {
                    LivingEntity p = pig(srv, "pig");
                    List<EffectStack> list = stacksOf(p).of(healthBoost());
                    if (list.size() != 3) return list.size() + " stacks after a re-application without a hit, expected 3: " + describe(list);
                    EffectStack last = stacksOf(p).latestBy(healthBoost(), pig(srv, "att1").getUUID());
                    if (latestId == null || last == null || !latestId.equals(last.id())) {
                        return "att1's latest stack was " + latestId + ", now " + (last == null ? null : last.id());
                    }
                    for (EffectStack d : list) {
                        int t = d.instance().getDuration();
                        if (d.id().equals(latestId) ? t <= 1000 : t > 600) return "not only the latest stack got 1200 ticks: " + describe(list);
                    }
                    return null;
                })
                .waitTicks(2)
                .run(srv -> hitAndApply(pig(srv, "pig"), pig(srv, "att2"), healthBoost(600)))
                .check("other_owner", srv -> {
                    LivingEntity p = pig(srv, "pig");
                    String c = count(p, "health_boost", 4);
                    if (c != null) return hitInfo(c);
                    EffectStack d = stacksOf(p).latestBy(healthBoost(), pig(srv, "att2").getUUID());
                    return d != null && pig(srv, "att2").getUUID().equals(d.owner()) && !sameSourceIds.contains(d.id()) ? null
                        : hitInfo("no new stack owned by att2: " + describe(stacksOf(p).of(healthBoost())));
                });
            for (int i = 0; i < 10; i++) {
                s.waitTicks(2).run(srv -> hitAndApply(pig(srv, "pig"), pig(srv, "att1"), healthBoost(300)));
            }
            s.check("capped", srv -> hitInfo(count(pig(srv, "pig"), "health_boost", 8))) // max_stacks 8 of the mod's file survives the pack's
                .run(srv -> sameSourceSaved = TestCompat.save(pig(srv, "pig")))
                .check("save_load", srv -> {
                    int vanilla = TestCompat.vanillaEffects(sameSourceSaved);
                    if (vanilla != 1) return "ActiveEffects has " + vanilla + " entries, expected the strongest Health Boost";
                    LivingEntity copy = TestCompat.pig(srv);
                    TestCompat.load(copy, sameSourceSaved);
                    List<EffectStack> before = stacksOf(pig(srv, "pig")).of(healthBoost());
                    List<EffectStack> after = stacksOf(copy).of(healthBoost());
                    if (before.size() != after.size()) return after.size() + " stacks after a load, " + before.size() + " before";
                    for (EffectStack d : before) {
                        EffectStack e = stacksOf(copy).byId(d.id());
                        if (e == null) return "stack " + d.id() + " is gone after a load";
                        if (d.owner() == null ? e.owner() != null : !d.owner().equals(e.owner())) {
                            return "stack " + d.id() + " was owned by " + d.owner() + ", after a load by " + e.owner();
                        }
                    }
                    return null;
                })
                // no source: the one ambient stack, next to att1's own
                .run(srv -> hitAndApply(pig(srv, "amb"), pig(srv, "att1"), healthBoost(600)))
                .waitTicks(2)
                .run(srv -> {
                    LivingEntity p = pig(srv, "amb");
                    p.addEffect(healthBoost(400));
                    p.addEffect(healthBoost(400));
                })
                .check("ambient_one", srv -> {
                    List<EffectStack> list = stacksOf(pig(srv, "amb")).of(healthBoost());
                    int ambient = 0;
                    for (EffectStack d : list) {
                        if (d.source() == null) ambient++;
                    }
                    return list.size() == 2 && ambient == 1 ? null
                        : hitInfo(list.size() + " stacks, " + ambient + " ambient, expected att1's and one ambient stack: " + describe(list));
                })
                // area effect clouds: a stack per cloud, whatever its owner did on that tick
                .run(srv -> {
                    cloud1 = TestCompat.cloud(pig(srv, "att1"));
                    cloud2 = TestCompat.cloud(pig(srv, "att1"));
                    TestCompat.addEffect(pig(srv, "cld"), healthBoost(600), cloud1);
                })
                .waitTicks(2)
                .run(srv -> {
                    TestCompat.addEffect(pig(srv, "cld"), healthBoost(700), cloud1);
                    cloudCount = EffectOverloadApi.count(pig(srv, "cld"), healthBoost());
                    TestCompat.addEffect(pig(srv, "cld"), healthBoost(600), cloud2);
                })
                .check("cloud_own", srv -> {
                    List<EffectStack> list = stacksOf(pig(srv, "cld")).of(healthBoost());
                    if (cloudCount != 1) return "cloud1 applied twice: " + cloudCount + " stacks, expected 1";
                    if (list.size() != 2) return "cloud2 of the same owner: " + list.size() + " stacks, expected 2: " + describe(list);
                    for (EffectStack d : list) {
                        if (d.owner() != null) return "a cloud's own stack is owned by " + d.owner() + ", expected none: " + describe(list);
                    }
                    return null;
                })
                // a projectile's hit (Projectile.onHit, no damage) starts a stack of its own like a melee hit
                .run(srv -> boltsSeen = TestCompat.projectileHit(pig(srv, "prj"), pig(srv, "att1"), healthBoost(600)))
                .waitTicks(2)
                .run(srv -> boltsSeen &= TestCompat.projectileHit(pig(srv, "prj"), pig(srv, "att1"), healthBoost(600)))
                .waitTicks(2)
                .run(srv -> TestCompat.addEffect(pig(srv, "prj"), healthBoost(900), pig(srv, "att1"))) // no hit: a refresh
                .check("projectile_hit", srv -> {
                    List<EffectStack> list = stacksOf(pig(srv, "prj")).of(healthBoost());
                    if (list.size() != 2) {
                        return list.size() + " stacks after two snowball hits from att1 and a re-application, expected 2: " + describe(list)
                            + " (HitTracker.isHit inside onHit: " + boltsSeen + ")";
                    }
                    return ownedBy(list, pig(srv, "att1"));
                })
                // the mode off (Speed has no stack_same_source): one stack per owner, hits or clouds
                .run(srv -> hitAndApply(pig(srv, "off"), pig(srv, "att1"), speed(600)))
                .waitTicks(2)
                .run(srv -> {
                    LivingEntity p = pig(srv, "off");
                    hitAndApply(p, pig(srv, "att1"), speed(700));
                    offCount = EffectOverloadApi.count(p, TestCompat.effect(MobEffects.MOVEMENT_SPEED));
                    TestCompat.addEffect(p, speed(800), TestCompat.cloud(pig(srv, "att1")));
                    TestCompat.addEffect(p, speed(900), TestCompat.cloud(pig(srv, "att1")));
                })
                .check("off_regression", srv -> {
                    if (hurtFailures > 0) return hitInfo("hits of att1 / att2 that should have hurt did not, the hit checks above are void");
                    if (offCount != 1) return hitInfo("two hits from att1 with Speed: " + offCount + " stacks, expected 1");
                    String c = count(pig(srv, "off"), MobEffects.MOVEMENT_SPEED, 1);
                    return c == null ? null : c + " after two clouds of att1 (one stack per owner)";
                })
                // a stack under an explicit key (the API, /effect give ... <stacks>) has no owner: att1 applying the
                // effect again without a hit starts a stack of its own instead of refreshing it
                .run(srv -> EffectOverloadApi.addStack(pig(srv, "cmd"), healthBoost(600), UUID.randomUUID(), pig(srv, "att1")))
                .waitTicks(2)
                .run(srv -> TestCompat.addEffect(pig(srv, "cmd"), healthBoost(1200), pig(srv, "att1")))
                .check("command_owner_null", srv -> {
                    List<EffectStack> list = stacksOf(pig(srv, "cmd")).of(healthBoost());
                    if (list.size() != 2) return list.size() + " stacks after addStack and a re-application by att1, expected 2: " + describe(list);
                    EffectStack api = list.get(0), own = list.get(1);
                    if (api.owner() != null) return "the addStack stack is owned by " + api.owner() + ", expected none: " + describe(list);
                    if (api.instance().getDuration() > 600) return "att1's re-application refreshed the addStack stack: " + describe(list);
                    return own.instance().getDuration() > 1000 ? ownedBy(list.subList(1, 2), pig(srv, "att1"))
                        : "att1's own stack did not get 1200 ticks: " + describe(list);
                })
                // real splash potions of att1 (ProjectileMixin on hitTargetOrDeflectSelf from 1.20.5, ThrownPotionMixin
                // before): a stack per potion; att1's re-application without a hit refreshes the latest one
                .run(srv -> TestCompat.splash(pig(srv, "spl"), pig(srv, "att1"), healthBoost(600)))
                .waitTicks(2)
                .run(srv -> TestCompat.splash(pig(srv, "spl"), pig(srv, "att1"), healthBoost(600)))
                .waitTicks(2)
                .run(srv -> TestCompat.addEffect(pig(srv, "spl"), healthBoost(1200), pig(srv, "att1"))) // no hit: a refresh
                .check("splash_potion", srv -> {
                    List<EffectStack> list = stacksOf(pig(srv, "spl")).of(healthBoost());
                    if (list.size() != 2) return list.size() + " stacks after two splash potions of att1 and a re-application, expected 2: " + describe(list);
                    String owned = ownedBy(list, pig(srv, "att1"));
                    if (owned != null) return owned;
                    return list.get(0).instance().getDuration() <= 600 && list.get(1).instance().getDuration() > 1000 ? null
                        : "the re-application did not refresh the latest splash stack only: " + describe(list);
                })
                // one splash potion applying the effect inside its Projectile.onHit (onHitEntity) and then splashing it,
                // inside its own onHit / hitTargetOrDeflectSelf: one hit, one new stack that the splash refreshes
                .run(srv -> TestCompat.splash(pig(srv, "spd"), pig(srv, "att1"), healthBoost(600), healthBoost(900)))
                .check("projectile_one_hit", srv -> {
                    List<EffectStack> list = stacksOf(pig(srv, "spd")).of(healthBoost());
                    if (list.size() != 1) {
                        return list.size() + " stacks after one splash potion of att1 with Health Boost in onHitEntity and in its splash, expected 1: "
                            + describe(list);
                    }
                    return ownedBy(list, pig(srv, "att1"));
                })
                // a blow that does not hurt (the hurt cooldown is still running) is no hit: att1's application right
                // after it refreshes att1's stack
                .run(srv -> hitAndApply(pig(srv, "cd"), pig(srv, "att1"), healthBoost(600)))
                .waitTicks(2)
                .run(srv -> {
                    LivingEntity p = pig(srv, "cd");
                    EffectStack last = stacksOf(p).latestBy(healthBoost(), pig(srv, "att1").getUUID());
                    latestId = last == null ? null : last.id();
                    cooldownHurt = TestCompat.hurtKeepingCooldown(p, pig(srv, "att1"), 0.5F);
                    TestCompat.addEffect(p, healthBoost(1200), pig(srv, "att1")); // after hurt has returned false
                })
                .check("hurt_cooldown_no_hit", srv -> {
                    if (cooldownHurt) return "att1's second blow hurt through the hurt cooldown: no test of a blow that does not hurt";
                    List<EffectStack> list = stacksOf(pig(srv, "cd")).of(healthBoost());
                    if (list.size() != 1) return hitInfo(list.size() + " stacks after a hit and a blow that did not hurt, expected 1: " + describe(list));
                    if (!list.get(0).id().equals(latestId)) return "att1's stack " + latestId + " was replaced by " + list.get(0).id();
                    return list.get(0).instance().getDuration() > 1000 ? null : "the stack was not refreshed: " + describe(list);
                })
                // one hit, the same effect twice in its tick (an aura on the tick of a blow): one new stack, which the
                // second application refreshes
                .run(srv -> hitAndApply(pig(srv, "one"), pig(srv, "att1"), healthBoost(600)))
                .waitTicks(2)
                .run(srv -> {
                    LivingEntity p = pig(srv, "one");
                    hitAndApply(p, pig(srv, "att1"), healthBoost(900));
                    TestCompat.addEffect(p, healthBoost(1000), pig(srv, "att1"));
                })
                .check("one_per_tick", srv -> {
                    List<EffectStack> list = stacksOf(pig(srv, "one")).of(healthBoost());
                    if (list.size() != 2) return hitInfo(list.size() + " stacks after two hits of att1, the second with Health Boost twice, expected 2: " + describe(list));
                    return list.get(0).instance().getDuration() <= 600 && list.get(1).instance().getDuration() > 950 ? null
                        : "the second application in the hit's tick did not refresh the hit's new stack: " + describe(list);
                })
                // an effect applied inside hurt (where the loaders' damage events run, InsideHurt) comes with a hit; nothing
                // is applied after the blow
                .run(srv -> TestCompat.addEffect(pig(srv, "ins"), healthBoost(600), pig(srv, "att1"))) // no hit: att1's stack
                .waitTicks(2)
                .run(srv -> {
                    LivingEntity p = pig(srv, "ins");
                    InsideHurt.arm(p, pig(srv, "att1"), healthBoost(900));
                    if (!TestCompat.hurtBy(p, pig(srv, "att1"), 0.5F)) hurtFailures++;
                    p.setHealth(p.getMaxHealth());
                })
                .check("inside_hurt", srv -> {
                    if (!InsideHurt.ran) return hitInfo("the effect was not applied inside hurt (SelfTestHurtMixin did not run)");
                    List<EffectStack> list = stacksOf(pig(srv, "ins")).of(healthBoost());
                    if (list.size() != 2) {
                        return hitInfo(list.size() + " stacks after att1's application and its effect from inside hurt, expected 2: "
                            + describe(list) + " (HitTracker.isHit inside hurt: " + InsideHurt.hitSeen + ")");
                    }
                    String owned = ownedBy(list, pig(srv, "att1"));
                    if (owned != null) return owned;
                    return list.get(0).instance().getDuration() <= 600 && list.get(1).instance().getDuration() > 800 ? null
                        : "the effect from inside hurt refreshed att1's stack instead of starting one: " + describe(list);
                });
        }

        // the general stack_same_source on (config/effect_overload.json + /reload), then the test config back
        if (s.scene("same_source_global")) {
            s.run(srv -> {
                reset(srv, "pig", "att1");
                hurtFailures = 0;
                enableSameSourceInConfig();
                Probe.cmd(srv, "reload");
            })
                .eventually("global_on", 200, srv -> {
                    EffectOverloadSettings st = EffectOverloadSettings.of(srv);
                    return st.stackSameSource && st.stackSameSource(TestCompat.effect(MobEffects.MOVEMENT_SPEED)) ? null
                        : "after /reload stack_same_source is " + st.stackSameSource + ", for speed "
                        + st.stackSameSource(TestCompat.effect(MobEffects.MOVEMENT_SPEED)) + ", expected true";
                })
                .waitTicks(2)
                .run(srv -> hitAndApply(pig(srv, "pig"), pig(srv, "att1"), speed(600)))
                .waitTicks(2)
                .run(srv -> hitAndApply(pig(srv, "pig"), pig(srv, "att1"), speed(600)))
                .check("global_hits_add", srv -> hitInfo(count(pig(srv, "pig"), MobEffects.MOVEMENT_SPEED, 2)))
                .waitTicks(2)
                .run(srv -> TestCompat.addEffect(pig(srv, "pig"), speed(1200), pig(srv, "att1"))) // no hit: a refresh
                .check("global_no_hit_refreshes", srv -> {
                    LivingEntity p = pig(srv, "pig");
                    MobEffect speed = TestCompat.effect(MobEffects.MOVEMENT_SPEED);
                    String c = count(p, MobEffects.MOVEMENT_SPEED, 2);
                    if (c != null) return hitInfo(c + " after att1's Speed without a hit");
                    EffectStack last = stacksOf(p).latestBy(speed, pig(srv, "att1").getUUID());
                    return last != null && last.instance().getDuration() > 1000 ? null
                        : "att1's latest Speed stack did not get 1200 ticks: " + describe(stacksOf(p).of(speed));
                })
                .waitTicks(2)
                .run(srv -> hitAndApply(pig(srv, "pig"), pig(srv, "att1"), stack("slowness", 600, 0)))
                .waitTicks(2)
                .run(srv -> hitAndApply(pig(srv, "pig"), pig(srv, "att1"), stack("slowness", 600, 0)))
                .check("slowness_off", srv -> {
                    if (EffectOverloadSettings.of(srv).stackSameSource(byId("slowness"))) return "slowness.json of the test pack (false) does not override the general true";
                    if (hurtFailures > 0) return hitInfo("hits of att1 that should have hurt did not, the hit checks of the scene are void");
                    return hitInfo(count(pig(srv, "pig"), "slowness", 1));
                })
                .run(srv -> {
                    restoreConfig();
                    Probe.cmd(srv, "reload");
                })
                .eventually("global_restored", 200, srv -> {
                    EffectOverloadSettings st = EffectOverloadSettings.of(srv);
                    return !st.stackSameSource && !st.stackSameSource(TestCompat.effect(MobEffects.MOVEMENT_SPEED)) ? null
                        : "the test config is back, but stack_same_source is still " + st.stackSameSource;
                });
        }

        if (s.scene("reload")) {
            s.run(srv -> {
                restoreConfig(); // same_source_global failed half way: the test config back first
                writeRegenerationCap(3);
                Probe.cmd(srv, "reload");
            })
                .eventually("reload_rereads_packs", 200, srv -> {
                    int n = EffectOverloadSettings.of(srv).maxStacks(byId("regeneration"));
                    return n == 3 ? null : "regeneration cap " + n + " after /reload, expected 3";
                })
                .run(srv -> writeRegenerationCap(2));
        }
    }

    static void player(Script<MinecraftServer> s) {
        if (s.scene("player_stacks")) {
            s.run(srv -> {
                ServerPlayer p = SelfTest.player(srv);
                String name = p.getScoreboardName();
                Probe.cmd(srv, "gamemode creative " + name, "effect clear " + name, "kill @e[type=" + TestCompat.MARKER + "]");
                reset(srv, "src1", "src2");
            })
                .waitTicks(2)
                .run(srv -> {
                    ServerPlayer p = SelfTest.player(srv);
                    TestCompat.addEffect(p, new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 120, 0), src(srv, "src1"));
                    TestCompat.addEffect(p, new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 120, 0), src(srv, "src2"));
                })
                .check("server_two_stacks", srv -> count(SelfTest.player(srv), MobEffects.MOVEMENT_SPEED, 2))
                .waitTicks(100)
                .run(srv -> Probe.cmd(srv, "execute in minecraft:the_nether run tp " + SelfTest.player(srv).getScoreboardName() + " 0 128 0"))
                .waitTicks(100)
                .run(srv -> Probe.cmd(srv, "execute in minecraft:overworld run tp " + SelfTest.player(srv).getScoreboardName() + " 0 " + (TestCompat.GROUND + 1) + " 0"))
                .waitTicks(200)
                .run(srv -> SelfTest.player(srv).removeEffect(MobEffects.MOVEMENT_SPEED))
                .check("server_cleared", srv -> count(SelfTest.player(srv), MobEffects.MOVEMENT_SPEED, 0))
                .waitTicks(60);
        }
    }
}
