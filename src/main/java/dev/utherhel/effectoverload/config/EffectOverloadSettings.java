package dev.utherhel.effectoverload.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import dev.utherhel.effectoverload.Compat;
import dev.utherhel.effectoverload.EffectOverload;
import dev.utherhel.effectoverload.effect.EffectOverloadEffects;
import dev.utherhel.effectoverload.enchantment.Cleansing;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * The rules of Effect Overload, read when the server first needs them and again after each {@code /reload}:
 *
 * <ul>
 *   <li>{@code config/effect_overload.json}: the general parameters ({@code stacks_bypass_hurt_cooldown},
 *   {@code cleansing_per_level}), written with the defaults when missing.</li>
 *   <li>one data file per effect: {@code data/<effect namespace>/effect_overload/effect/<effect path>.json}
 *   ({@code data/minecraft/effect_overload/effect/poison.json} for Poison) with {@code max_stacks} (a whole number of at
 *   least 1, or {@code "unlimited"}; a negative number also means unlimited),
 *   {@code single_stack}, {@code avoidable}, {@code duration_scaling}, {@code bypass_hurt_cooldown} and, for the mod's
 *   own effects, {@code strength}. The mod ships one for every vanilla effect and for its own; data packs override them.
 *   An effect without a file behaves as in vanilla (one stack, no avoidance, no duration change, the hurt cooldown
 *   applies), and so does every field a file leaves out, except {@code bypass_hurt_cooldown}, which then follows the
 *   general parameter.</li>
 * </ul>
 *
 * Every copy of an effect's file counts: the mod's own first, read from the mod jar (its copy among the server's
 * resources is skipped, since Fabric puts the mods' data above the world's packs in some versions, 1.18.2), then the
 * packs', lowest first; a field set later wins, {@code "replace": true} goes back to the mod's own file. The mod reads
 * the files itself, so they work the same in every version. Server side: a client (without an integrated server) only
 * shows what the server sends.
 *
 * <p>A field of the wrong type or out of range is skipped with a warning (the rest of its file still applies); a file
 * that is not a JSON object is skipped as a whole.
 */
public final class EffectOverloadSettings {
    public static final String CONFIG_FILE = EffectOverload.MOD_ID + ".json";
    public static final String EFFECT_DIR = "effect_overload/effect/";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final double DEFAULT_CLEANSING = -0.5D / 16.0D;
    /** {@code cleansing_per_level} beyond this (per level per piece; a full set of IV is 16 levels) makes no sense. */
    private static final double MAX_CLEANSING = 1.0D;

    private static volatile EffectOverloadSettings current = new EffectOverloadSettings();
    private static volatile WeakReference<Object> loadedFrom = new WeakReference<>(null);
    private static volatile boolean dirty;

    /** Whether the extra stacks of a damaging effect (Poison, Wither, ...) hurt despite the 10-tick hurt cooldown. */
    public final boolean stacksBypassHurtCooldown;
    /** Cleansing, up to 1.20.6 (a code enchantment there): the harmful duration change per level per armour piece. */
    public final double cleansingPerLevel;
    /** Effect id -> its file. */
    private final Map<String, EffectRules> effects;

    /** {@code max_stacks} without a cap: {@code "unlimited"} (or any negative number) in a file. */
    public static final int UNLIMITED = -1;

    /** What one effect's file sets; null = not set there (vanilla). */
    public static final class EffectRules {
        @Nullable Integer maxStacks;
        @Nullable Boolean singleStack;
        @Nullable Boolean avoidable;
        @Nullable Boolean durationScaling;
        @Nullable Boolean bypassHurtCooldown;
        @Nullable Double strength;

        EffectRules copy() {
            EffectRules r = new EffectRules();
            r.maxStacks = maxStacks;
            r.singleStack = singleStack;
            r.avoidable = avoidable;
            r.durationScaling = durationScaling;
            r.bypassHurtCooldown = bypassHurtCooldown;
            r.strength = strength;
            return r;
        }

        /** Applies the valid fields of {@code o}; {@code multiplicative}: the effect multiplies (strength above -1). */
        void apply(JsonObject o, ResourceLocation file, boolean multiplicative) {
            if (o.has("max_stacks")) {
                Integer v = maxStacks(o.get("max_stacks"), file);
                if (v != null) maxStacks = v;
            }
            Boolean b;
            if ((b = bool(o, "single_stack", file)) != null) singleStack = b;
            if ((b = bool(o, "avoidable", file)) != null) avoidable = b;
            if ((b = bool(o, "duration_scaling", file)) != null) durationScaling = b;
            if ((b = bool(o, "bypass_hurt_cooldown", file)) != null) bypassHurtCooldown = b;
            if (o.has("strength")) {
                Double s = number(o.get("strength"));
                if (s == null || !Double.isFinite(s)) {
                    warnField(file, "strength", "is not a number", o.get("strength"));
                } else if (multiplicative && s <= -1.0D) {
                    warnField(file, "strength", "must be above -1 for a multiplying effect", o.get("strength"));
                } else {
                    strength = s;
                }
            }
        }

        @Nullable
        private static Integer maxStacks(JsonElement v, ResourceLocation file) {
            if (v.isJsonPrimitive() && v.getAsJsonPrimitive().isString()) {
                if ("unlimited".equalsIgnoreCase(v.getAsString())) return UNLIMITED;
                warnField(file, "max_stacks", "must be a whole number or \"unlimited\"", v);
                return null;
            }
            Double d = number(v);
            if (d == null || !Double.isFinite(d)) {
                warnField(file, "max_stacks", "must be a whole number or \"unlimited\"", v);
                return null;
            }
            if (d != Math.rint(d)) {
                warnField(file, "max_stacks", "is not a whole number", v);
                return null;
            }
            if (d < 0) return UNLIMITED;
            if (d < 1) {
                warnField(file, "max_stacks", "must be at least 1 (or \"unlimited\")", v);
                return null;
            }
            return d >= Integer.MAX_VALUE ? UNLIMITED : (int) (double) d;
        }
    }

    private EffectOverloadSettings() {
        this(true, DEFAULT_CLEANSING, Collections.<String, EffectRules>emptyMap());
    }

    private EffectOverloadSettings(boolean stacksBypassHurtCooldown, double cleansingPerLevel, Map<String, EffectRules> effects) {
        this.stacksBypassHurtCooldown = stacksBypassHurtCooldown;
        this.cleansingPerLevel = cleansingPerLevel;
        this.effects = effects;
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
            boolean reloaded = false;
            synchronized (EffectOverloadSettings.class) {
                if (dirty || loadedFrom.get() != resources) {
                    dirty = false;
                    current = load(resources, EffectOverload.platform().configDir().resolve(CONFIG_FILE));
                    loadedFrom = new WeakReference<>(resources);
                    reloaded = true;
                }
            }
            // up to 1.20.6 the Cleansing modifiers follow cleansing_per_level: bring the players' in line right away
            // (other entities follow on their next equipment change)
            if (reloaded && server.getPlayerList() != null) {
                for (ServerPlayer player : server.getPlayerList().getPlayers()) Cleansing.update(player);
            }
        }
        return current;
    }

    /** The last loaded settings (vanilla behaviour on a client that has no server). */
    public static EffectOverloadSettings get() {
        return current;
    }

    /** Up to 1.15 a reload refills the same resource manager: the reload hook marks the settings stale. */
    public static void invalidate() {
        dirty = true;
    }

    /** Back to the defaults, e.g. when a server stops, so a client or the next world does not keep its settings. */
    public static void reset() {
        synchronized (EffectOverloadSettings.class) {
            current = new EffectOverloadSettings();
            loadedFrom = new WeakReference<>(null);
            dirty = false;
        }
    }

    /* ---------------------------------------------------------------- rules */

    @Nullable
    private EffectRules rules(MobEffect effect) {
        return effects.get(String.valueOf(Compat.key(effect)));
    }

    /** Whether the effect has a file at all; without one it behaves as in vanilla. */
    public boolean configured(MobEffect effect) {
        return rules(effect) != null;
    }

    /** One stack only: every source refreshes the same stack, as in vanilla (also without a file). */
    public boolean singleStack(MobEffect effect) {
        EffectRules r = rules(effect);
        return r == null || (r.singleStack != null ? r.singleStack : r.maxStacks == null || r.maxStacks == 0 || r.maxStacks == 1);
    }

    /** The avoidance attributes never stop these effects (vanilla: no avoidance). */
    public boolean unavoidable(MobEffect effect) {
        EffectRules r = rules(effect);
        return r == null || r.avoidable == null || !r.avoidable;
    }

    /** The duration attributes never change how long these effects last (vanilla: no change). */
    public boolean fixedDuration(MobEffect effect) {
        EffectRules r = rules(effect);
        return r == null || r.durationScaling == null || !r.durationScaling;
    }

    public int maxStacks(MobEffect effect) {
        if (singleStack(effect)) return 1;
        EffectRules r = rules(effect);
        if (r == null || r.maxStacks == null) return 1;
        return r.maxStacks == UNLIMITED ? Integer.MAX_VALUE : Math.max(1, r.maxStacks);
    }

    /** Without a file the hurt cooldown applies, as in vanilla; a file without the field follows the general parameter. */
    public boolean bypassHurtCooldown(MobEffect effect) {
        EffectRules r = rules(effect);
        if (r == null) return false;
        return r.bypassHurtCooldown != null ? r.bypassHurtCooldown : stacksBypassHurtCooldown;
    }

    /** The per-level change of one of the mod's effects, {@code fallback} unless its file sets {@code strength}. */
    public double effectStrength(String effectId, double fallback) {
        EffectRules r = effects.get(effectId);
        return r != null && r.strength != null ? r.strength : fallback;
    }

    /* ---------------------------------------------------------------- loading */

    static EffectOverloadSettings load(ResourceManager resources, Path config) {
        boolean bypass = true;
        double cleansing = DEFAULT_CLEANSING;
        try {
            if (Files.isRegularFile(config)) {
                // read into locals first: a broken file changes nothing, a bad field only itself
                JsonObject o = parse(new String(Files.readAllBytes(config), StandardCharsets.UTF_8)).getAsJsonObject();
                ResourceLocation name = EffectOverload.id(CONFIG_FILE);
                Boolean b = bool(o, "stacks_bypass_hurt_cooldown", name);
                if (b != null) bypass = b;
                if (o.has("cleansing_per_level")) {
                    Double c = number(o.get("cleansing_per_level"));
                    if (c == null || !Double.isFinite(c) || Math.abs(c) > MAX_CLEANSING) {
                        warnField(name, "cleansing_per_level", "must be a number from -" + MAX_CLEANSING + " to " + MAX_CLEANSING,
                            o.get("cleansing_per_level"));
                    } else {
                        cleansing = c;
                    }
                }
            } else {
                Files.createDirectories(config.getParent());
                JsonObject o = new JsonObject();
                o.addProperty("stacks_bypass_hurt_cooldown", bypass);
                o.addProperty("cleansing_per_level", cleansing);
                Files.write(config, (GSON.toJson(o) + "\n").getBytes(StandardCharsets.UTF_8));
            }
        } catch (IOException | RuntimeException e) {
            bypass = true;
            cleansing = DEFAULT_CLEANSING;
            EffectOverload.LOGGER.warn("Could not read {}, using the defaults: {}", config, e.toString());
        }

        Set<String> multiplicative = multiplicativeEffects();
        Map<String, EffectRules> effects = new HashMap<>();
        for (ResourceLocation id : Compat.EFFECTS.keySet()) {
            ResourceLocation file = Compat.id(id.getNamespace(), EFFECT_DIR + id.getPath() + ".json");
            boolean multiplies = multiplicative.contains(id.toString());
            String own = own(file);
            JsonObject defaults = own == null ? null : json(own, file);
            EffectRules base = new EffectRules();
            if (defaults != null) base = applied(base, defaults, file, multiplies);
            EffectRules r = base;
            boolean any = defaults != null;
            for (String text : packs(resources, file, own)) {
                JsonObject o = json(text, file);
                if (o == null) continue;
                any = true;
                EffectRules from = r;
                JsonElement replace = o.get("replace");
                if (replace != null) {
                    if (replace.isJsonPrimitive() && replace.getAsJsonPrimitive().isBoolean()) {
                        if (replace.getAsBoolean()) from = base;
                    } else {
                        warnField(file, "replace", "must be true or false", replace);
                    }
                }
                r = applied(from, o, file, multiplies);
            }
            if (any) effects.put(id.toString(), r);
        }
        EffectOverload.LOGGER.info("Effect Overload settings: {} of {} effects configured, the rest vanilla",
            effects.size(), Compat.EFFECTS.keySet().size());
        return new EffectOverloadSettings(bypass, cleansing, effects);
    }

    /** {@code from} with {@code o} applied, into a copy: a file that fails half way changes nothing. */
    private static EffectRules applied(EffectRules from, JsonObject o, ResourceLocation file, boolean multiplies) {
        EffectRules next = from.copy();
        try {
            next.apply(o, file, multiplies);
            return next;
        } catch (RuntimeException e) {
            EffectOverload.LOGGER.warn("Skipping a broken {}: {}", file, e.toString());
            return from;
        }
    }

    /** The mod's effects whose {@code strength} multiplies (MULTIPLY_TOTAL): it must stay above -1. */
    private static Set<String> multiplicativeEffects() {
        Set<String> out = new HashSet<>();
        for (MobEffect e : new MobEffect[] {EffectOverloadEffects.vulnerability, EffectOverloadEffects.potency,
                EffectOverloadEffects.dissipation}) {
            if (e != null) out.add(String.valueOf(Compat.key(e)));
        }
        return out;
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
            JsonElement e = parse(text);
            if (e.isJsonObject()) return e.getAsJsonObject();
            EffectOverload.LOGGER.warn("Skipping {}: not a JSON object", file);
            return null;
        } catch (RuntimeException e) {
            EffectOverload.LOGGER.warn("Skipping a broken {}: {}", file, e.toString());
            return null;
        }
    }

    /** Gson 2.8.6 brought the static parser; up to 1.17 Minecraft ships Gson 2.8.0. */
    private static JsonElement parse(String text) {
        //? if >=1.18 {
        return JsonParser.parseString(text);
        //?} else {
        /*return new JsonParser().parse(text);
        *///?}
    }

    /* ---------------------------------------------------------------- typed fields */

    /** A JSON boolean field; null (with a warning) when it is there but not a boolean, null when absent. */
    @Nullable
    private static Boolean bool(JsonObject o, String field, ResourceLocation file) {
        JsonElement v = o.get(field);
        if (v == null) return null;
        if (v.isJsonPrimitive() && v.getAsJsonPrimitive().isBoolean()) return v.getAsBoolean();
        warnField(file, field, "must be true or false", v);
        return null;
    }

    /** A JSON number, or null when the element is no number. */
    @Nullable
    private static Double number(JsonElement v) {
        if (!v.isJsonPrimitive()) return null;
        JsonPrimitive p = v.getAsJsonPrimitive();
        return p.isNumber() ? p.getAsDouble() : null;
    }

    private static void warnField(ResourceLocation file, String field, String problem, JsonElement value) {
        EffectOverload.LOGGER.warn("{}: \"{}\" {} (got {}), ignoring the field", file, field, problem, value);
    }
}
