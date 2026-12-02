package dev.utherhel.effectoverload.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import dev.utherhel.effectoverload.Compat;
import dev.utherhel.effectoverload.EffectOverload;
import dev.utherhel.effectoverload.LogText;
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
 *   {@code stack_same_source}, {@code cleansing_per_level}), written with the defaults when missing.</li>
 *   <li>one data file per effect: {@code data/<effect namespace>/effect_overload/effect/<effect path>.json}
 *   ({@code data/minecraft/effect_overload/effect/poison.json} for Poison) with {@code max_stacks} (a whole number of at
 *   least 1, or {@code "unlimited"}; a negative number also means unlimited),
 *   {@code single_stack}, {@code avoidable}, {@code duration_scaling}, {@code bypass_hurt_cooldown},
 *   {@code stack_same_source} and, for the mod's own effects, {@code strength}. The mod ships one for every vanilla
 *   effect and for its own; data packs override them. An effect without a file behaves as in vanilla (one stack, no
 *   avoidance, no duration change, the hurt cooldown applies), and so does every field a file leaves out, except
 *   {@code bypass_hurt_cooldown} and {@code stack_same_source}, which then follow the general parameters.</li>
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
    private static final String CONFIG_DEFAULTS = "stacks_bypass_hurt_cooldown true, stack_same_source false, cleansing_per_level "
        + DEFAULT_CLEANSING;

    private static volatile EffectOverloadSettings current = new EffectOverloadSettings();
    private static volatile WeakReference<Object> loadedFrom = new WeakReference<>(null);
    private static volatile boolean dirty;
    // what the current load skipped, for its summary line (load runs under the class lock)
    private static int skippedFiles;
    private static int ignoredFields;

    /** Whether the extra stacks of a damaging effect (Poison, Wither, ...) hurt despite the 10-tick hurt cooldown. */
    public final boolean stacksBypassHurtCooldown;
    /**
     * Whether every hit from one source adds a stack of its own ({@code stack_same_source}): the same source applying
     * the effect without a hit (auras, armour sets, an elder guardian, spells) refreshes its latest stack instead. Off:
     * one stack per source, every application refreshes it.
     */
    public final boolean stackSameSource;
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
        @Nullable Boolean stackSameSource;
        @Nullable Double strength;

        EffectRules copy() {
            EffectRules r = new EffectRules();
            r.maxStacks = maxStacks;
            r.singleStack = singleStack;
            r.avoidable = avoidable;
            r.durationScaling = durationScaling;
            r.bypassHurtCooldown = bypassHurtCooldown;
            r.stackSameSource = stackSameSource;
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
            if ((b = bool(o, "stack_same_source", file)) != null) stackSameSource = b;
            if (o.has("strength")) {
                Double s = number(o.get("strength"));
                if (s == null || !Double.isFinite(s)) {
                    warnField(file, "strength", "must be a number", o.get("strength"));
                } else if (multiplicative && s <= -1.0D) {
                    warnField(file, "strength", "must be greater than -1 for this effect (its strength multiplies the value)",
                        o.get("strength"));
                } else {
                    strength = s;
                }
            }
        }

        @Nullable
        private static Integer maxStacks(JsonElement v, ResourceLocation file) {
            if (v.isJsonPrimitive() && v.getAsJsonPrimitive().isString()) {
                if ("unlimited".equalsIgnoreCase(v.getAsString())) return UNLIMITED;
                warnField(file, "max_stacks", "must be a whole number of at least 1, or \"unlimited\"", v);
                return null;
            }
            Double d = number(v);
            if (d == null || !Double.isFinite(d)) {
                warnField(file, "max_stacks", "must be a whole number of at least 1, or \"unlimited\"", v);
                return null;
            }
            if (d != Math.rint(d)) {
                warnField(file, "max_stacks", "must be a whole number (or \"unlimited\")", v);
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
        this(true, false, DEFAULT_CLEANSING, Collections.<String, EffectRules>emptyMap());
    }

    private EffectOverloadSettings(boolean stacksBypassHurtCooldown, boolean stackSameSource, double cleansingPerLevel,
                                   Map<String, EffectRules> effects) {
        this.stacksBypassHurtCooldown = stacksBypassHurtCooldown;
        this.stackSameSource = stackSameSource;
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

    /**
     * Whether a hit from a source adds a new stack of {@code effect} ({@code stack_same_source}). Off without a file and
     * for single-stack effects; a file without the field follows the general parameter.
     */
    public boolean stackSameSource(MobEffect effect) {
        EffectRules r = rules(effect);
        if (r == null || singleStack(effect)) return false;
        return r.stackSameSource != null ? r.stackSameSource : stackSameSource;
    }

    /** The per-level change of one of the mod's effects, {@code fallback} unless its file sets {@code strength}. */
    public double effectStrength(String effectId, double fallback) {
        EffectRules r = effects.get(effectId);
        return r != null && r.strength != null ? r.strength : fallback;
    }

    /* ---------------------------------------------------------------- loading */

    static EffectOverloadSettings load(ResourceManager resources, Path config) {
        LogText.forgetWarnings();
        skippedFiles = 0;
        ignoredFields = 0;
        boolean bypass = true;
        boolean sameSource = false;
        double cleansing = DEFAULT_CLEANSING;
        boolean existed = Files.isRegularFile(config);
        try {
            if (existed) {
                // read into locals first: a broken file changes nothing, a bad field only itself
                JsonElement root = parse(new String(Files.readAllBytes(config), StandardCharsets.UTF_8));
                if (!root.isJsonObject()) {
                    skippedFiles++;
                    LogText.warnOnce("Config file {} is not a JSON object: write it as {\"stacks_bypass_hurt_cooldown\": true, "
                        + "\"stack_same_source\": false, \"cleansing_per_level\": {}}. The general settings use their defaults "
                        + "({}). Fix the file and run /reload.", config, DEFAULT_CLEANSING, CONFIG_DEFAULTS);
                    return loadEffects(resources, true, false, DEFAULT_CLEANSING);
                }
                JsonObject o = root.getAsJsonObject();
                Boolean b = bool(o, "stacks_bypass_hurt_cooldown", null);
                if (b != null) bypass = b;
                b = bool(o, "stack_same_source", null);
                if (b != null) sameSource = b;
                if (o.has("cleansing_per_level")) {
                    Double c = number(o.get("cleansing_per_level"));
                    if (c == null || !Double.isFinite(c) || Math.abs(c) > MAX_CLEANSING) {
                        warnField(null, "cleansing_per_level", "must be a number from -" + MAX_CLEANSING + " to " + MAX_CLEANSING,
                            o.get("cleansing_per_level"));
                    } else {
                        cleansing = c;
                    }
                }
            } else {
                Files.createDirectories(config.getParent());
                JsonObject o = new JsonObject();
                o.addProperty("stacks_bypass_hurt_cooldown", bypass);
                o.addProperty("stack_same_source", sameSource);
                o.addProperty("cleansing_per_level", cleansing);
                Files.write(config, (GSON.toJson(o) + "\n").getBytes(StandardCharsets.UTF_8));
            }
        } catch (IOException | RuntimeException e) {
            bypass = true;
            sameSource = false;
            cleansing = DEFAULT_CLEANSING;
            if (!existed) {
                LogText.warnOnce("Config file {} is missing and could not be created: {}. The general settings use their "
                    + "defaults ({}). Check that the game can write to the config folder.", config, LogText.reason(e), CONFIG_DEFAULTS);
            } else {
                skippedFiles++;
                LogText.warnOnce("Config file {} {}: {}. The general settings use their defaults ({}). Fix the file and run "
                    + "/reload.", config, e instanceof JsonParseException ? "is not valid JSON" : "could not be read",
                    LogText.reason(e), CONFIG_DEFAULTS);
            }
            if (!(e instanceof JsonParseException)) LogText.debug("the problem with " + config, e);
        }
        return loadEffects(resources, bypass, sameSource, cleansing);
    }

    /**
     * The effect files, then the summary line; {@code bypass}, {@code sameSource} and {@code cleansing} come from the
     * config file.
     */
    private static EffectOverloadSettings loadEffects(ResourceManager resources, boolean bypass, boolean sameSource,
                                                      double cleansing) {
        Set<String> multiplicative = multiplicativeEffects();
        Map<String, EffectRules> effects = new HashMap<>();
        for (ResourceLocation id : Compat.EFFECTS.keySet()) {
            ResourceLocation file = Compat.id(id.getNamespace(), EFFECT_DIR + id.getPath() + ".json");
            boolean multiplies = multiplicative.contains(id.toString());
            String own = own(file);
            JsonObject defaults = own == null ? null : json(own, file, true);
            EffectRules base = new EffectRules();
            if (defaults != null) base = applied(base, defaults, file, multiplies);
            EffectRules r = base;
            boolean any = defaults != null;
            for (String text : packs(resources, file, own)) {
                JsonObject o = json(text, file, false);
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
        List<String> problems = new ArrayList<>();
        if (skippedFiles > 0) problems.add(skippedFiles + (skippedFiles == 1 ? " file" : " files") + " skipped");
        if (ignoredFields > 0) problems.add(ignoredFields + (ignoredFields == 1 ? " field" : " fields") + " ignored");
        int total = Compat.EFFECTS.keySet().size();
        EffectOverload.LOGGER.info("Effect Overload settings loaded: {} of {} effects configured{}{}", effects.size(), total,
            effects.size() < total ? ", the others behave as in vanilla" : "",
            problems.isEmpty() ? "" : "; " + String.join(", ", problems) + " - see the warnings above");
        return new EffectOverloadSettings(bypass, sameSource, cleansing, effects);
    }

    /** {@code from} with {@code o} applied, into a copy: a file that fails half way changes nothing. */
    private static EffectRules applied(EffectRules from, JsonObject o, ResourceLocation file, boolean multiplies) {
        EffectRules next = from.copy();
        try {
            next.apply(o, file, multiplies);
            return next;
        } catch (RuntimeException e) {
            skippedFiles++;
            LogText.warnOnce("Effect settings file {} could not be applied: {}. This copy is skipped and {} keeps the settings "
                + "of the copies before it. Fix the file and run /reload.", shown(file), LogText.reason(e), effectOf(file));
            LogText.debug("the problem with " + shown(file), e);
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

    /** {@code text} as a JSON object, or null (with a warning) if it is none; {@code own}: the mod's own copy. */
    @Nullable
    private static JsonObject json(String text, ResourceLocation file, boolean own) {
        String where = shown(file) + (own ? " (the mod's own copy)" : " (in a data pack)");
        String skipped = own ? "This copy is skipped and " + effectOf(file) + " uses only the data packs' copies. Please report "
            + "this to the mod's author." : "This copy is skipped and " + effectOf(file) + " keeps the settings of the mod's own "
            + "file and the other data packs. Fix the file and run /reload.";
        try {
            JsonElement e = parse(text);
            if (e.isJsonObject()) return e.getAsJsonObject();
            skippedFiles++;
            LogText.warnOnce("Effect settings file {} is not a JSON object: write it as {\"field\": value, ...}. {}", where, skipped);
            return null;
        } catch (RuntimeException e) {
            skippedFiles++;
            LogText.warnOnce("Effect settings file {} {}: {}. {}", where,
                e instanceof JsonParseException ? "is not valid JSON" : "could not be read", LogText.reason(e), skipped);
            if (!(e instanceof JsonParseException)) LogText.debug("the problem with " + where, e);
            return null;
        }
    }

    /** A copy of {@code file} in a data pack could not be read at all ({@link Compat#readAll}). */
    public static void unreadable(ResourceLocation file, Exception e) {
        skippedFiles++;
        LogText.warnOnce("Effect settings file {} (in a data pack) could not be read: {}. This copy is skipped and {} keeps "
            + "the settings of its other copies. Check the pack and run /reload.", shown(file), LogText.reason(e), effectOf(file));
        LogText.debug("the problem with " + shown(file), e);
    }

    /** {@code file} as it is written in a data pack: data/minecraft/effect_overload/effect/poison.json. */
    private static String shown(ResourceLocation file) {
        return "data/" + file.getNamespace() + "/" + file.getPath();
    }

    /** The effect a settings file is for: minecraft:poison for .../effect/poison.json. */
    private static String effectOf(ResourceLocation file) {
        String path = file.getPath();
        if (path.startsWith(EFFECT_DIR)) path = path.substring(EFFECT_DIR.length());
        if (path.endsWith(".json")) path = path.substring(0, path.length() - ".json".length());
        return "the effect " + file.getNamespace() + ":" + path;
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
    private static Boolean bool(JsonObject o, String field, @Nullable ResourceLocation file) {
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

    /** A field of a settings file that is skipped; {@code file} null: the config file. */
    private static void warnField(@Nullable ResourceLocation file, String field, String problem, JsonElement value) {
        ignoredFields++;
        String shownValue = String.valueOf(value);
        if (shownValue.length() > 60) shownValue = shownValue.substring(0, 57) + "...";
        if (file == null) {
            LogText.warnOnce("Config file config/{}: \"{}\" is {}, but it {}. The field is skipped and its default ({}) is "
                + "used. Fix the file and run /reload.", CONFIG_FILE, field, shownValue, problem,
                "cleansing_per_level".equals(field) ? String.valueOf(DEFAULT_CLEANSING)
                    : "stack_same_source".equals(field) ? "false" : "true");
        } else if ("replace".equals(field)) {
            LogText.warnOnce("Effect settings file {}: \"replace\" is {}, but it {}. The field is skipped: the file is applied "
                + "on top of the copies before it, as without \"replace\". Fix the file and run /reload.", shown(file), shownValue,
                problem);
        } else {
            LogText.warnOnce("Effect settings file {}: \"{}\" is {}, but it {}. The field is skipped (the rest of the file "
                + "still applies) and {} keeps the value of the copies before it, or the vanilla behaviour. Fix the file and "
                + "run /reload.", shown(file), field, shownValue, problem, effectOf(file));
        }
    }
}
