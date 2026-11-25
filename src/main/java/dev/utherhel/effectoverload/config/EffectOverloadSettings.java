package dev.utherhel.effectoverload.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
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
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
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
 * The rules of Effect Overload, read when the server first needs them and again after each {@code /reload}:
 *
 * <ul>
 *   <li>{@code config/effect_overload.json}: the general parameters ({@code max_stacks},
 *   {@code stacks_bypass_hurt_cooldown}, {@code cleansing_per_level}), written with the defaults when missing.</li>
 *   <li>data packs, one file per effect: {@code data/<effect namespace>/effect_overload/effect/<effect path>.json}
 *   ({@code data/minecraft/effect_overload/effect/poison.json} for Poison) with any of {@code max_stacks},
 *   {@code single_stack}, {@code avoidable}, {@code duration_scaling}, {@code bypass_hurt_cooldown} and, for the mod's
 *   own effects, {@code strength}. A field set there beats the general parameters and the tags. Every copy counts, the
 *   mod's own first, then the packs, lowest first; {@code "replace": true} goes back to the mod's own copy.</li>
 *   <li>data pack tags for groups of effects: {@code #effect_overload:single_stack}, {@code unavoidable},
 *   {@code fixed_duration}, {@code respects_hurt_cooldown} ({@code data/<namespace>/tags/mob_effect/<name>.json}),
 *   resolved by the mod itself ({@code replace}, nested {@code #tags}, {@code required}), so they work the same in every
 *   version, also before 1.18.2 where the game has no effect tags.</li>
 * </ul>
 *
 * The mod's own data files always count first: they are read from the mod jar and their copy among the server's
 * resources is skipped, since Fabric puts the mods' data above the world's packs in some versions (1.18.2), which would
 * let the mod's defaults hide a pack's values. Server side: a client (without an integrated server) only shows what the
 * server sends and keeps the defaults.
 */
public final class EffectOverloadSettings {
    public static final String CONFIG_FILE = EffectOverload.MOD_ID + ".json";
    public static final String EFFECT_DIR = "effect_overload/effect/";
    public static final String SINGLE_STACK = "single_stack";
    public static final String UNAVOIDABLE = "unavoidable";
    public static final String FIXED_DURATION = "fixed_duration";
    public static final String RESPECTS_HURT_COOLDOWN = "respects_hurt_cooldown";
    private static final String[] TAGS = {SINGLE_STACK, UNAVOIDABLE, FIXED_DURATION, RESPECTS_HURT_COOLDOWN};
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final int DEFAULT_MAX_STACKS = 8;
    private static final double DEFAULT_CLEANSING = -0.5D / 16.0D;

    private static volatile EffectOverloadSettings current = new EffectOverloadSettings();
    private static WeakReference<Object> loadedFrom = new WeakReference<>(null);
    private static volatile boolean dirty;

    /** How many stacks of one effect an entity can carry at once; 1 = vanilla (every source refreshes one stack). */
    public final int maxStacks;
    /** Whether the extra stacks of a damaging effect (Poison, Wither, ...) hurt despite the 10-tick hurt cooldown. */
    public final boolean stacksBypassHurtCooldown;
    /** Cleansing, up to 1.20.6 (a code enchantment there): the harmful duration change per level per armour piece. */
    public final double cleansingPerLevel;
    /** Effect id -> its own rules from the data packs. */
    private final Map<String, EffectRules> effects;
    /** Tag name -> effect ids. */
    private final Map<String, Set<String>> tags;

    /** What one effect's file sets; null = not set there. */
    public static final class EffectRules {
        @Nullable Integer maxStacks;
        @Nullable Boolean singleStack;
        @Nullable Boolean avoidable;
        @Nullable Boolean durationScaling;
        @Nullable Boolean bypassHurtCooldown;
        @Nullable Double strength;

        void apply(JsonObject o) {
            if (o.has("max_stacks")) maxStacks = o.get("max_stacks").getAsInt();
            if (o.has("single_stack")) singleStack = o.get("single_stack").getAsBoolean();
            if (o.has("avoidable")) avoidable = o.get("avoidable").getAsBoolean();
            if (o.has("duration_scaling")) durationScaling = o.get("duration_scaling").getAsBoolean();
            if (o.has("bypass_hurt_cooldown")) bypassHurtCooldown = o.get("bypass_hurt_cooldown").getAsBoolean();
            if (o.has("strength")) strength = o.get("strength").getAsDouble();
        }
    }

    private EffectOverloadSettings() {
        this(DEFAULT_MAX_STACKS, true, DEFAULT_CLEANSING, Collections.<String, EffectRules>emptyMap(),
            Collections.<String, Set<String>>emptyMap());
    }

    private EffectOverloadSettings(int maxStacks, boolean stacksBypassHurtCooldown, double cleansingPerLevel,
                                   Map<String, EffectRules> effects, Map<String, Set<String>> tags) {
        this.maxStacks = Math.max(1, maxStacks);
        this.stacksBypassHurtCooldown = stacksBypassHurtCooldown;
        this.cleansingPerLevel = cleansingPerLevel;
        this.effects = effects;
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
                    current = load(resources, EffectOverload.platform().configDir().resolve(CONFIG_FILE));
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

    @Nullable
    private EffectRules rules(MobEffect effect) {
        return effects.get(String.valueOf(Compat.key(effect)));
    }

    public boolean is(String tag, MobEffect effect) {
        Set<String> ids = tags.get(tag);
        return ids != null && ids.contains(String.valueOf(Compat.key(effect)));
    }

    /** Effects that never take more than one stack: every source refreshes the same stack, as in vanilla. */
    public boolean singleStack(MobEffect effect) {
        EffectRules r = rules(effect);
        return r != null && r.singleStack != null ? r.singleStack : is(SINGLE_STACK, effect);
    }

    /** The avoidance attributes never stop these effects. */
    public boolean unavoidable(MobEffect effect) {
        EffectRules r = rules(effect);
        return r != null && r.avoidable != null ? !r.avoidable : is(UNAVOIDABLE, effect);
    }

    /** The duration attributes never change how long these effects last. */
    public boolean fixedDuration(MobEffect effect) {
        EffectRules r = rules(effect);
        return r != null && r.durationScaling != null ? !r.durationScaling : is(FIXED_DURATION, effect);
    }

    public int maxStacks(MobEffect effect) {
        if (singleStack(effect)) return 1;
        EffectRules r = rules(effect);
        return r != null && r.maxStacks != null ? Math.max(1, r.maxStacks) : maxStacks;
    }

    public boolean bypassHurtCooldown(MobEffect effect) {
        EffectRules r = rules(effect);
        if (r != null && r.bypassHurtCooldown != null) return r.bypassHurtCooldown;
        return stacksBypassHurtCooldown && !is(RESPECTS_HURT_COOLDOWN, effect);
    }

    /** The per-level change of one of the mod's effects, {@code fallback} unless its file sets {@code strength}. */
    public double effectStrength(String effectId, double fallback) {
        EffectRules r = effects.get(effectId);
        return r != null && r.strength != null ? r.strength : fallback;
    }

    /* ---------------------------------------------------------------- loading */

    static EffectOverloadSettings load(ResourceManager resources, Path config) {
        int maxStacks = DEFAULT_MAX_STACKS;
        boolean bypass = true;
        double cleansing = DEFAULT_CLEANSING;
        try {
            if (Files.isRegularFile(config)) {
                JsonObject o = new JsonParser().parse(new String(Files.readAllBytes(config), StandardCharsets.UTF_8)).getAsJsonObject();
                if (o.has("max_stacks")) maxStacks = o.get("max_stacks").getAsInt();
                if (o.has("stacks_bypass_hurt_cooldown")) bypass = o.get("stacks_bypass_hurt_cooldown").getAsBoolean();
                if (o.has("cleansing_per_level")) cleansing = o.get("cleansing_per_level").getAsDouble();
            } else {
                Files.createDirectories(config.getParent());
                JsonObject o = new JsonObject();
                o.addProperty("max_stacks", maxStacks);
                o.addProperty("stacks_bypass_hurt_cooldown", bypass);
                o.addProperty("cleansing_per_level", cleansing);
                Files.write(config, (GSON.toJson(o) + "\n").getBytes(StandardCharsets.UTF_8));
            }
        } catch (IOException | RuntimeException e) {
            EffectOverload.LOGGER.warn("Could not read {}, using the defaults: {}", config, e.toString());
        }

        Map<String, EffectRules> effects = new HashMap<>();
        for (ResourceLocation id : Compat.EFFECTS.keySet()) {
            ResourceLocation file = Compat.id(id.getNamespace(), EFFECT_DIR + id.getPath() + ".json");
            String own = own(file);
            JsonObject defaults = own == null ? null : json(own, file);
            EffectRules r = new EffectRules();
            boolean any = defaults != null;
            if (defaults != null) r.apply(defaults);
            for (String text : packs(resources, file, own)) {
                JsonObject o = json(text, file);
                if (o == null) continue;
                any = true;
                try {
                    if (o.has("replace") && o.get("replace").getAsBoolean()) {
                        r = new EffectRules();
                        if (defaults != null) r.apply(defaults);
                    }
                    r.apply(o);
                } catch (RuntimeException e) {
                    EffectOverload.LOGGER.warn("Skipping a broken {}: {}", file, e.toString());
                }
            }
            if (any) effects.put(id.toString(), r);
        }

        Map<String, Set<String>> tags = new HashMap<>();
        for (String t : TAGS) tags.put(t, tag(resources, EffectOverload.MOD_ID + ":" + t, new HashSet<String>()));
        EffectOverload.LOGGER.info("Effect Overload settings: max_stacks {}, {} effect files, {} single stack, {} unavoidable, {} fixed duration",
            maxStacks, effects.size(), tags.get(SINGLE_STACK).size(), tags.get(UNAVOIDABLE).size(), tags.get(FIXED_DURATION).size());
        return new EffectOverloadSettings(maxStacks, bypass, cleansing, effects, tags);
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
