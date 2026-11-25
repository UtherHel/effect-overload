package dev.utherhel.effectoverload.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.utherhel.effectoverload.Compat;
import dev.utherhel.effectoverload.EffectOverload;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Every rule of Effect Overload is data, from the mod's own data and every data pack, read from the server's resources
 * when the server first needs them and again after each {@code /reload}:
 *
 * <ul>
 *   <li>{@code data/effect_overload/settings.json}: the numbers. The mod's own copy holds the defaults; every pack's
 *   copy comes after it, the lowest pack first: a field a pack sets wins, map entries are merged one by one,
 *   {@code "replace": true} goes back to the mod's defaults first.</li>
 *   <li>mob effect tags {@code #effect_overload:single_stack}, {@code unavoidable}, {@code fixed_duration} and
 *   {@code respects_hurt_cooldown} ({@code data/<namespace>/tags/mob_effect/<name>.json}). The mod resolves them
 *   itself ({@code replace}, nested {@code #tags}, {@code required}), so they work the same in every version, also
 *   before 1.18.2 where the game has no effect tags.</li>
 * </ul>
 *
 * The mod's own files always count first: they are read from the mod jar and their copy among the server's resources
 * is skipped, since Fabric puts the mods' data above the world's packs in some versions (1.18.2), which would let the
 * mod's defaults hide a pack's values. The constants below are only a fallback for a damaged jar.
 * Server side: a client (without an integrated server) only shows what the server sends and keeps the defaults.
 */
public final class EffectOverloadSettings {
    public static final ResourceLocation FILE = EffectOverload.id("settings.json");
    public static final String SINGLE_STACK = "single_stack";
    public static final String UNAVOIDABLE = "unavoidable";
    public static final String FIXED_DURATION = "fixed_duration";
    public static final String RESPECTS_HURT_COOLDOWN = "respects_hurt_cooldown";
    private static final String[] TAGS = {SINGLE_STACK, UNAVOIDABLE, FIXED_DURATION, RESPECTS_HURT_COOLDOWN};

    private static final int DEFAULT_MAX_STACKS = 8;
    private static final double DEFAULT_CLEANSING = -0.5D / 16.0D;

    private static volatile EffectOverloadSettings current = new EffectOverloadSettings();
    private static WeakReference<Object> loadedFrom = new WeakReference<>(null);
    private static volatile boolean dirty;

    /** How many stacks of one effect an entity can carry at once; 1 = vanilla (every source refreshes one stack). */
    public final int maxStacks;
    /** Effect id -> its own cap; {@code "#tag"} keys are expanded when the settings load. */
    private final Map<String, Integer> maxStacksByEffect;
    /** Whether the extra stacks of a damaging effect (Poison, Wither, ...) hurt despite the 10-tick hurt cooldown. */
    public final boolean stacksBypassHurtCooldown;
    /** Mod effect id -> the attribute change per level ({@code effect_overload:warding} 0.25, ...). */
    private final Map<String, Double> effectStrength;
    /** Cleansing, up to 1.20.6 (a code enchantment there): the harmful duration change per level per armour piece. */
    public final double cleansingPerLevel;
    /** Tag name -> effect ids. */
    private final Map<String, Set<String>> tags;

    private EffectOverloadSettings() {
        this(DEFAULT_MAX_STACKS, Collections.<String, Integer>emptyMap(), true, Collections.<String, Double>emptyMap(),
            DEFAULT_CLEANSING, Collections.<String, Set<String>>emptyMap());
    }

    private EffectOverloadSettings(int maxStacks, Map<String, Integer> maxStacksByEffect, boolean stacksBypassHurtCooldown,
                                   Map<String, Double> effectStrength, double cleansingPerLevel, Map<String, Set<String>> tags) {
        this.maxStacks = Math.max(1, maxStacks);
        this.maxStacksByEffect = maxStacksByEffect;
        this.stacksBypassHurtCooldown = stacksBypassHurtCooldown;
        this.effectStrength = effectStrength;
        this.cleansingPerLevel = cleansingPerLevel;
        this.tags = tags;
    }

    /* ---------------------------------------------------------------- access */

    /** The settings of the server {@code entity} lives on (loading them if its data changed), or the last loaded ones. */
    public static EffectOverloadSettings of(Entity entity) {
        Level level = Compat.level(entity);
        return level instanceof ServerLevel ? of(((ServerLevel) level).getServer()) : current;
    }

    public static EffectOverloadSettings of(MinecraftServer server) {
        ResourceManager resources = Compat.serverResources(server);
        if (dirty || loadedFrom.get() != resources) {
            synchronized (EffectOverloadSettings.class) {
                if (dirty || loadedFrom.get() != resources) {
                    dirty = false;
                    current = load(resources);
                    loadedFrom = new WeakReference<>(resources);
                }
            }
        }
        return current;
    }

    /** The last loaded settings (the defaults on a client that has no server). */
    public static EffectOverloadSettings get() {
        return current;
    }

    /** Up to 1.15 a reload refills the same resource manager: the reload hook marks the settings stale. */
    public static void invalidate() {
        dirty = true;
    }

    /* ---------------------------------------------------------------- rules */

    public boolean is(String tag, MobEffect effect) {
        Set<String> ids = tags.get(tag);
        return ids != null && ids.contains(String.valueOf(Compat.key(effect)));
    }

    /** Effects that never take more than one stack: every source refreshes the same stack, as in vanilla. */
    public boolean singleStack(MobEffect effect) {
        return is(SINGLE_STACK, effect);
    }

    /** The avoidance attributes never stop these effects. */
    public boolean unavoidable(MobEffect effect) {
        return is(UNAVOIDABLE, effect);
    }

    /** The duration attributes never change how long these effects last. */
    public boolean fixedDuration(MobEffect effect) {
        return is(FIXED_DURATION, effect);
    }

    public int maxStacks(MobEffect effect) {
        if (singleStack(effect)) return 1;
        Integer n = maxStacksByEffect.get(String.valueOf(Compat.key(effect)));
        return n == null ? maxStacks : Math.max(1, n);
    }

    public boolean bypassHurtCooldown(MobEffect effect) {
        return stacksBypassHurtCooldown && !is(RESPECTS_HURT_COOLDOWN, effect);
    }

    /** The per-level change of one of the mod's effects, {@code fallback} unless the settings set it. */
    public double effectStrength(String effectId, double fallback) {
        Double v = effectStrength.get(effectId);
        return v == null ? fallback : v;
    }

    /* ---------------------------------------------------------------- loading */

    /** The fields while the copies of settings.json are merged. */
    private static final class Values {
        int maxStacks = DEFAULT_MAX_STACKS;
        boolean bypass = true;
        double cleansing = DEFAULT_CLEANSING;
        final Map<String, Integer> byEffect = new LinkedHashMap<>();
        final Map<String, Double> strength = new HashMap<>();

        void apply(JsonObject o) {
            if (o.has("max_stacks")) maxStacks = o.get("max_stacks").getAsInt();
            if (o.has("stacks_bypass_hurt_cooldown")) bypass = o.get("stacks_bypass_hurt_cooldown").getAsBoolean();
            if (o.has("cleansing_per_level")) cleansing = o.get("cleansing_per_level").getAsDouble();
            if (o.has("max_stacks_by_effect")) {
                for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("max_stacks_by_effect").entrySet()) {
                    byEffect.remove(e.getKey()); // a later pack's entry also comes later in the order
                    byEffect.put(e.getKey(), e.getValue().getAsInt());
                }
            }
            if (o.has("effect_strength")) {
                for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("effect_strength").entrySet()) {
                    strength.put(e.getKey(), e.getValue().getAsDouble());
                }
            }
        }
    }

    static EffectOverloadSettings load(ResourceManager resources) {
        String own = own(FILE);
        if (own == null) EffectOverload.LOGGER.warn("The mod jar has no {}: using the built-in fallback", FILE);
        JsonObject defaults = own == null ? null : json(own, FILE);
        Values v = new Values();
        if (defaults != null) v.apply(defaults);
        for (String text : packs(resources, FILE, own)) {
            JsonObject o = json(text, FILE);
            if (o == null) continue;
            if (o.has("replace") && o.get("replace").getAsBoolean()) {
                v = new Values();
                if (defaults != null) v.apply(defaults);
            }
            try {
                v.apply(o);
            } catch (RuntimeException e) {
                EffectOverload.LOGGER.warn("Skipping a broken {}: {}", FILE, e.toString());
            }
        }
        int maxStacks = v.maxStacks;
        boolean bypass = v.bypass;
        double cleansing = v.cleansing;
        Map<String, Integer> byEffect = v.byEffect;
        Map<String, Double> strength = v.strength;
        Map<String, Set<String>> tags = new HashMap<>();
        for (String t : TAGS) tags.put(t, tag(resources, EffectOverload.MOD_ID + ":" + t, new HashSet<String>()));
        // tag keys first (in order), then single effects, which beat any tag they are in
        Map<String, Integer> resolved = new HashMap<>();
        for (Map.Entry<String, Integer> e : byEffect.entrySet()) {
            if (e.getKey().startsWith("#")) {
                for (String id : tag(resources, e.getKey().substring(1), new HashSet<String>())) resolved.put(id, e.getValue());
            }
        }
        for (Map.Entry<String, Integer> e : byEffect.entrySet()) {
            if (!e.getKey().startsWith("#")) resolved.put(normalize(e.getKey()), e.getValue());
        }
        EffectOverload.LOGGER.info("Effect Overload settings: max_stacks {}, {} effect caps, {} single stack, {} unavoidable, {} fixed duration",
            maxStacks, resolved.size(), tags.get(SINGLE_STACK).size(), tags.get(UNAVOIDABLE).size(), tags.get(FIXED_DURATION).size());
        return new EffectOverloadSettings(maxStacks, resolved, bypass, strength, cleansing, tags);
    }

    /** The effect ids in the mob effect tag {@code name} ("namespace:path"), resolved like vanilla resolves tags. */
    static Set<String> tag(ResourceManager resources, String name, Set<String> visiting) {
        Set<String> ids = new HashSet<>();
        String full = normalize(name);
        if (!visiting.add(full)) return ids; // a cycle
        int colon = full.indexOf(':');
        ResourceLocation file;
        try {
            file = Compat.id(full.substring(0, colon), "tags/mob_effect/" + full.substring(colon + 1) + ".json");
        } catch (RuntimeException e) {
            EffectOverload.LOGGER.warn("Bad tag name {}", name);
            return ids;
        }
        String own = own(file);
        List<String> copies = new ArrayList<>();
        if (own != null) copies.add(own);
        copies.addAll(packs(resources, file, own));
        for (String text : copies) {
            try {
                JsonObject o = new JsonParser().parse(text).getAsJsonObject();
                if (o.has("replace") && o.get("replace").getAsBoolean()) ids.clear();
                if (!o.has("values")) continue;
                for (JsonElement v : o.getAsJsonArray("values")) {
                    // "minecraft:x", "#ns:tag" or {"id": ..., "required": false}
                    String entry = v.isJsonObject() ? v.getAsJsonObject().get("id").getAsString() : v.getAsString();
                    if (entry.startsWith("#")) ids.addAll(tag(resources, entry.substring(1), visiting));
                    else ids.add(normalize(entry));
                }
            } catch (RuntimeException e) {
                EffectOverload.LOGGER.warn("Skipping a broken {}: {}", file, e.toString());
            }
        }
        visiting.remove(full);
        return ids;
    }

    /** The mod's own copy of {@code file}, from the jar; null when there is none. */
    @Nullable
    private static String own(ResourceLocation file) {
        String path = "/data/" + file.getNamespace() + "/" + file.getPath();
        try (InputStream in = EffectOverloadSettings.class.getResourceAsStream(path)) {
            if (in == null) return null;
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            for (int n; (n = in.read(chunk)) > 0; ) buf.write(chunk, 0, n);
            return new String(buf.toByteArray(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }

    /** The packs' copies of {@code file}, lowest first, without the mod's own copy (read first on its own). */
    private static List<String> packs(ResourceManager resources, ResourceLocation file, @Nullable String own) {
        List<String> out = new ArrayList<>();
        for (String text : Compat.readAll(resources, file)) {
            if (own == null || !text.equals(own)) out.add(text);
        }
        return out;
    }

    @Nullable
    private static JsonObject json(String text, ResourceLocation file) {
        try {
            return new JsonParser().parse(text).getAsJsonObject();
        } catch (RuntimeException e) {
            EffectOverload.LOGGER.warn("Skipping a broken {}: {}", file, e.toString());
            return null;
        }
    }

    private static String normalize(String id) {
        return id.indexOf(':') < 0 ? "minecraft:" + id : id;
    }
}
