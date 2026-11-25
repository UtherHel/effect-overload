package dev.utherhel.effectoverload.selftest;

import dev.utherhel.effectoverload.Compat;
import dev.utherhel.effectoverload.EffectOverloadApi;
import dev.utherhel.effectoverload.attribute.EffectOverloadAttributes;
import dev.utherhel.effectoverload.config.EffectOverloadSettings;
import dev.utherhel.effectoverload.stack.EffectStack;
import dev.utherhel.effectoverload.effect.EffectOverloadEffects;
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

        if (s.scene("reload")) {
            s.run(srv -> {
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
