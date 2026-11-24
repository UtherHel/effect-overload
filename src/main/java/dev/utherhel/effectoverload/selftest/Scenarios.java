package dev.utherhel.effectoverload.selftest;

import dev.utherhel.effectoverload.EffectOverloadApi;
import dev.utherhel.effectoverload.attribute.EffectOverloadAttributes;
import dev.utherhel.effectoverload.config.EffectOverloadConfig;
import dev.utherhel.effectoverload.dose.Dose;
import dev.utherhel.effectoverload.effect.EffectOverloadEffects;
import dev.utherhel.effectoverload.enchantment.Cleansing;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Server scenes of Effect Overload: pigs take doses from marker entities standing in for the sources. Each scene checks one
 * rule through the plain vanilla calls ({@code addEffect}, {@code getActiveEffects}, {@code removeEffect}) the rest of
 * the game uses. Several of them failed in Effects Overhaul 1.0.0 (absorption, beacons and wither roses piling up
 * instances, level II of a duration effect, the vanilla save format, milk on Forge).
 */
final class Scenarios {
    /** Vanilla's Speed modifier UUID: the ambient dose keeps it. */
    private static final UUID SPEED_ID = UUID.fromString("91AEAA56-376B-4498-935B-2F7F68070635");
    private static CompoundTag saved;
    private static float hurtOne, hurtThree;

    private Scenarios() {
    }

    private static void reset(MinecraftServer srv, String... tags) {
        Probe.cmd(srv, "gamerule doMobSpawning false", "difficulty normal", "kill @e[type=!minecraft:player]");
        for (String t : tags) {
            String type = t.startsWith("src") ? "minecraft:marker" : "minecraft:pig";
            Probe.cmd(srv, "summon " + type + " 0 -60 " + (t.hashCode() & 7) + " {NoAI:1b,Silent:1b,PersistenceRequired:1b,Tags:[\"mt_" + t + "\"]}");
        }
    }

    private static LivingEntity pig(MinecraftServer srv, String tag) {
        return Probe.living(srv, "mt_" + tag);
    }

    private static Entity src(MinecraftServer srv, String tag) {
        return Probe.tagged(srv, "mt_" + tag).get(0);
    }

    private static String count(LivingEntity e, MobEffect effect, int expected) {
        int n = EffectOverloadApi.count(e, effect);
        return n == expected ? null : effect.getDescriptionId() + ": " + n + " doses, expected " + expected;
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
                        if (BuiltInRegistries.MOB_EFFECT.get(new ResourceLocation("effect_overload", id)) == null) return "no effect effect_overload:" + id;
                    }
                    if (BuiltInRegistries.ENCHANTMENT.get(new ResourceLocation("effect_overload", "cleansing")) == null) return "no enchantment";
                    return BuiltInRegistries.ATTRIBUTE.get(new ResourceLocation("effect_overload", "harmful_effect_avoidance")) == null
                        ? "no attribute effect_overload:harmful_effect_avoidance" : null;
                })
                .check("living_has_attributes", srv -> {
                    LivingEntity p = pig(srv, "pig");
                    return p.getAttribute(EffectOverloadAttributes.effectAvoidance) != null
                        && p.getAttribute(EffectOverloadAttributes.duration(MobEffectCategory.HARMFUL)) != null ? null
                        : "a pig has no Effect Overload attributes";
                })
                .check("single_dose_tag", srv -> dev.utherhel.effectoverload.dose.DoseRules.singleDose(MobEffects.NIGHT_VISION) ? null
                    : "night vision is not in #effect_overload:single_dose (data pack tags not loaded?)");
        }

        if (s.scene("doses")) {
            s.run(srv -> reset(srv, "pig", "src1", "src2"))
                .waitTicks(2)
                .run(srv -> {
                    LivingEntity p = pig(srv, "pig");
                    p.addEffect(speed(600), src(srv, "src1"));
                    p.addEffect(speed(600), src(srv, "src2"));
                })
                .check("two_sources_two_doses", srv -> {
                    LivingEntity p = pig(srv, "pig");
                    String c = count(p, MobEffects.MOVEMENT_SPEED, 2);
                    if (c != null) return c;
                    return p.getActiveEffects().size() == 2 && p.hasEffect(MobEffects.MOVEMENT_SPEED)
                        && p.getEffect(MobEffects.MOVEMENT_SPEED) != null ? null
                        : "getActiveEffects " + p.getActiveEffects().size() + ", hasEffect " + p.hasEffect(MobEffects.MOVEMENT_SPEED);
                })
                .check("speed_stacks", srv -> {
                    AttributeInstance a = pig(srv, "pig").getAttribute(Attributes.MOVEMENT_SPEED);
                    return Probe.near("pig speed", a.getValue(), a.getBaseValue() * 1.2 * 1.2, 1.0E-4);
                })
                .run(srv -> pig(srv, "pig").addEffect(speed(1200), src(srv, "src1")))
                .check("same_source_refreshes", srv -> {
                    LivingEntity p = pig(srv, "pig");
                    String c = count(p, MobEffects.MOVEMENT_SPEED, 2);
                    if (c != null) return c;
                    for (Dose d : EffectOverloadApi.doses(p)) {
                        if (src(srv, "src1").getUUID().equals(d.source()) && d.instance().getDuration() > 1000) return null;
                    }
                    return "src1's dose was not extended to 1200 ticks";
                })
                .run(srv -> {
                    LivingEntity p = pig(srv, "pig");
                    p.addEffect(speed(300)); // potion, beacon, block: no source
                    p.addEffect(speed(300));
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 0, true, true));
                })
                .check("ambient_is_one_dose", srv -> count(pig(srv, "pig"), MobEffects.MOVEMENT_SPEED, 3))
                .check("ambient_keeps_vanilla_modifier", srv -> pig(srv, "pig").getAttribute(Attributes.MOVEMENT_SPEED)
                    .getModifier(SPEED_ID) != null ? null : "the ambient Speed dose does not use vanilla's modifier UUID")
                .run(srv -> pig(srv, "pig").removeEffect(MobEffects.MOVEMENT_SPEED))
                .check("remove_clears_every_dose", srv -> {
                    LivingEntity p = pig(srv, "pig");
                    String c = count(p, MobEffects.MOVEMENT_SPEED, 0);
                    if (c != null) return c;
                    AttributeInstance a = p.getAttribute(Attributes.MOVEMENT_SPEED);
                    return a.getModifiers().isEmpty() ? null : "modifiers left on speed: " + a.getModifiers();
                });
        }

        if (s.scene("single_dose")) {
            s.run(srv -> reset(srv, "pig", "src1", "src2"))
                .waitTicks(2)
                .run(srv -> {
                    LivingEntity p = pig(srv, "pig");
                    p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 600), src(srv, "src1"));
                    p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 600), src(srv, "src2"));
                })
                .check("night_vision_one_dose", srv -> count(pig(srv, "pig"), MobEffects.NIGHT_VISION, 1));
        }

        if (s.scene("max_doses")) {
            s.run(srv -> reset(srv, "pig"))
                .waitTicks(2)
                .run(srv -> {
                    LivingEntity p = pig(srv, "pig");
                    for (int i = 0; i < 12; i++) EffectOverloadApi.addDose(p, speed(200 + i * 20), UUID.randomUUID(), null);
                })
                .check("capped", srv -> count(pig(srv, "pig"), MobEffects.MOVEMENT_SPEED, EffectOverloadConfig.get().maxDoses))
                .check("full_set_refreshes_the_shortest", srv -> {
                    // 200, 220 ... 340 fill the 8 doses; 360 ... 420 then refresh the four that end first (200 ... 260)
                    for (Dose d : EffectOverloadApi.doses(pig(srv, "pig"))) {
                        if (d.instance().getDuration() < 270) return "a dose of " + d.instance().getDuration() + " ticks is left";
                    }
                    return null;
                });
        }

        if (s.scene("absorption")) {
            s.run(srv -> reset(srv, "pig", "src1", "src2"))
                .waitTicks(2)
                .run(srv -> {
                    LivingEntity p = pig(srv, "pig");
                    p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 0), src(srv, "src1"));
                    p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 0), src(srv, "src2"));
                })
                //? if >=1.20.2 {
                /*// from 1.20.2 Absorption raises the cap (max_absorption: one modifier per dose) and tops the hearts up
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

        if (s.scene("poison_doses_hurt")) {
            s.run(srv -> reset(srv, "one", "three", "src1", "src2", "src3"))
                .waitTicks(2)
                .run(srv -> {
                    pig(srv, "one").addEffect(new MobEffectInstance(MobEffects.POISON, 200, 0), src(srv, "src1"));
                    for (String t : new String[]{"src1", "src2", "src3"}) {
                        pig(srv, "three").addEffect(new MobEffectInstance(MobEffects.POISON, 200, 0), src(srv, t));
                    }
                })
                .waitTicks(60)
                .run(srv -> {
                    hurtOne = pig(srv, "one").getMaxHealth() - pig(srv, "one").getHealth();
                    hurtThree = pig(srv, "three").getMaxHealth() - pig(srv, "three").getHealth();
                })
                .check("three_doses_hurt_more", srv -> hurtOne > 0 && hurtThree >= hurtOne * 2 ? null
                    : "one dose took " + hurtOne + " health, three doses " + hurtThree);
        }

        if (s.scene("expiry")) {
            s.run(srv -> reset(srv, "pig", "src1", "src2"))
                .waitTicks(2)
                .run(srv -> {
                    LivingEntity p = pig(srv, "pig");
                    p.addEffect(speed(20), src(srv, "src1"));
                    p.addEffect(speed(600), src(srv, "src2"));
                })
                .waitTicks(40)
                .check("short_dose_ran_out", srv -> count(pig(srv, "pig"), MobEffects.MOVEMENT_SPEED, 1))
                .check("its_modifier_went_with_it", srv -> {
                    AttributeInstance a = pig(srv, "pig").getAttribute(Attributes.MOVEMENT_SPEED);
                    return Probe.near("pig speed", a.getValue(), a.getBaseValue() * 1.2, 1.0E-4);
                });
        }

        if (s.scene("save_load")) {
            s.run(srv -> reset(srv, "pig", "src1", "src2"))
                .waitTicks(2)
                .run(srv -> {
                    LivingEntity p = pig(srv, "pig");
                    p.addEffect(speed(600), src(srv, "src1"));
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 1), src(srv, "src2"));
                    p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 0));
                    saved = p.saveWithoutId(new CompoundTag());
                })
                .check("vanilla_format_too", srv -> {
                    //? if >=1.20.2 {
                    /*ListTag vanilla = saved.getList("active_effects", 10);
                    *///?} else {
                    ListTag vanilla = saved.getList("ActiveEffects", 10);
                    //?}
                    return vanilla.size() == 2 ? null : "ActiveEffects has " + vanilla.size() + " entries, expected the "
                        + "strongest Speed and Regeneration";
                })
                .check("doses_survive", srv -> {
                    LivingEntity copy = EntityType.PIG.create(srv.overworld());
                    copy.load(saved);
                    String c = count(copy, MobEffects.MOVEMENT_SPEED, 2);
                    if (c != null) return c;
                    MobEffectInstance strongest = copy.getEffect(MobEffects.MOVEMENT_SPEED);
                    return strongest != null && strongest.getAmplifier() == 1 ? null : "getEffect is not the level II dose";
                })
                .check("vanilla_save_imports", srv -> {
                    CompoundTag plain = saved.copy();
                    plain.remove("effect_overload:doses");
                    LivingEntity copy = EntityType.PIG.create(srv.overworld());
                    copy.load(plain);
                    return count(copy, MobEffects.MOVEMENT_SPEED, 1) == null && copy.hasEffect(MobEffects.REGENERATION) ? null
                        : "a save without Effect Overload's tag: " + copy.getActiveEffects();
                });
        }

        if (s.scene("avoidance")) {
            s.run(srv -> reset(srv, "pig", "src1"))
                .waitTicks(2)
                .run(srv -> pig(srv, "pig").getAttribute(EffectOverloadAttributes.avoidance(MobEffectCategory.HARMFUL)).setBaseValue(1.0))
                .check("harmful_avoided", srv -> !pig(srv, "pig").addEffect(new MobEffectInstance(MobEffects.POISON, 200), src(srv, "src1"))
                    && count(pig(srv, "pig"), MobEffects.POISON, 0) == null ? null : "poison went through 100% avoidance")
                .check("beneficial_not_avoided", srv -> pig(srv, "pig").addEffect(speed(200), src(srv, "src1")) ? null
                    : "speed was avoided by the harmful avoidance");
        }

        if (s.scene("duration")) {
            s.run(srv -> reset(srv, "pig", "pig2", "src1"))
                .waitTicks(2)
                .run(srv -> {
                    LivingEntity p = pig(srv, "pig");
                    p.getAttribute(EffectOverloadAttributes.duration(MobEffectCategory.HARMFUL)).setBaseValue(0.5);
                    p.addEffect(new MobEffectInstance(MobEffects.POISON, 200), src(srv, "src1"));
                    LivingEntity q = pig(srv, "pig2");
                    q.addEffect(new MobEffectInstance(EffectOverloadEffects.dissipation, 1000, 1)); // level II: x0.25
                    q.addEffect(speed(400), src(srv, "src1"));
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
                    helmet.enchant(Cleansing.instance, 4);
                    pig(srv, "pig").setItemSlot(EquipmentSlot.HEAD, helmet);
                })
                .waitTicks(3)
                .check("helmet_iv", srv -> Probe.near("harmful duration",
                    pig(srv, "pig").getAttributeValue(EffectOverloadAttributes.duration(MobEffectCategory.HARMFUL)), 0.875, 1.0E-6))
                .run(srv -> pig(srv, "pig").setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY))
                .waitTicks(3)
                .check("helmet_off", srv -> Probe.near("harmful duration",
                    pig(srv, "pig").getAttributeValue(EffectOverloadAttributes.duration(MobEffectCategory.HARMFUL)), 1.0, 1.0E-6));
        }

        if (s.scene("command")) {
            s.run(srv -> reset(srv, "pig"))
                .waitTicks(2)
                .run(srv -> Probe.cmd(srv, "effect give @e[tag=mt_pig] minecraft:strength 30 0 true 3"))
                .check("three_doses", srv -> count(pig(srv, "pig"), MobEffects.DAMAGE_BOOST, 3))
                .run(srv -> Probe.cmd(srv, "effect give @e[tag=mt_pig] minecraft:strength 30 0"))
                .check("console_dose_added", srv -> count(pig(srv, "pig"), MobEffects.DAMAGE_BOOST, 4))
                .run(srv -> Probe.cmd(srv, "effect clear @e[tag=mt_pig] minecraft:strength"))
                .check("cleared", srv -> count(pig(srv, "pig"), MobEffects.DAMAGE_BOOST, 0));
        }

        if (s.scene("milk")) {
            s.run(srv -> reset(srv, "pig", "src1", "src2"))
                .waitTicks(2)
                .run(srv -> {
                    LivingEntity p = pig(srv, "pig");
                    p.addEffect(speed(600), src(srv, "src1"));
                    p.addEffect(speed(600), src(srv, "src2"));
                    p.addEffect(new MobEffectInstance(MobEffects.POISON, 600));
                    new ItemStack(Items.MILK_BUCKET).finishUsingItem(srv.overworld(), p);
                })
                .check("milk_cures_every_dose", srv -> pig(srv, "pig").getActiveEffects().isEmpty() ? null
                    : "left after milk: " + pig(srv, "pig").getActiveEffects())
                .run(srv -> Probe.cmd(srv, "kill @e[type=!minecraft:player]"));
        }
    }

    static void player(Script<MinecraftServer> s) {
        if (s.scene("player_doses")) {
            s.run(srv -> {
                ServerPlayer p = SelfTest.player(srv);
                String name = p.getGameProfile().getName();
                Probe.cmd(srv, "gamemode creative " + name, "effect clear " + name, "kill @e[type=minecraft:marker]");
                reset(srv, "src1", "src2");
            })
                .waitTicks(2)
                .run(srv -> {
                    ServerPlayer p = SelfTest.player(srv);
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 120, 0), src(srv, "src1"));
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 120, 0), src(srv, "src2"));
                })
                .check("server_two_doses", srv -> count(SelfTest.player(srv), MobEffects.MOVEMENT_SPEED, 2))
                .waitTicks(100)
                .run(srv -> Probe.cmd(srv, "execute in minecraft:the_nether run tp " + SelfTest.player(srv).getGameProfile().getName() + " 0 128 0"))
                .waitTicks(100)
                .run(srv -> Probe.cmd(srv, "execute in minecraft:overworld run tp " + SelfTest.player(srv).getGameProfile().getName() + " 0 -59 0"))
                .waitTicks(100)
                .run(srv -> SelfTest.player(srv).removeEffect(MobEffects.MOVEMENT_SPEED))
                .check("server_cleared", srv -> count(SelfTest.player(srv), MobEffects.MOVEMENT_SPEED, 0))
                .waitTicks(60);
        }
    }
}
