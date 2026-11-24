package dev.utherhel.effectoverload.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.utherhel.effectoverload.EffectOverload;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * {@code config/effect_overload.json}, read once on first use and written with the defaults when missing. Server-side rules
 * only: clients just show what the server sends.
 */
public final class EffectOverloadConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static volatile EffectOverloadConfig current;

    /** How many doses of one effect an entity can carry at once; 1 = vanilla (every source refreshes one dose). */
    public final int maxDoses;
    /**
     * Whether the extra doses of a damaging effect (Poison, Wither, ...) hurt despite the hurt cooldown. Vanilla ignores
     * a second hit of equal damage within 10 ticks, which would make extra doses of Poison deal nothing.
     */
    public final boolean dosesBypassHurtCooldown;

    private EffectOverloadConfig(int maxDoses, boolean dosesBypassHurtCooldown) {
        this.maxDoses = Math.max(1, maxDoses);
        this.dosesBypassHurtCooldown = dosesBypassHurtCooldown;
    }

    public static EffectOverloadConfig get() {
        EffectOverloadConfig c = current;
        if (c == null) {
            synchronized (EffectOverloadConfig.class) {
                if (current == null) current = load(EffectOverload.platform().configDir().resolve(EffectOverload.MOD_ID + ".json"));
                c = current;
            }
        }
        return c;
    }

    /** For tests and reloads: drop the cached values so the next {@link #get()} reads the file again. */
    public static void reload() {
        current = null;
    }

    static EffectOverloadConfig load(Path file) {
        EffectOverloadConfig defaults = new EffectOverloadConfig(8, true);
        try {
            if (Files.isRegularFile(file)) {
                JsonObject o = new JsonParser().parse(new String(Files.readAllBytes(file), StandardCharsets.UTF_8)).getAsJsonObject();
                return new EffectOverloadConfig(
                    o.has("max_doses") ? o.get("max_doses").getAsInt() : defaults.maxDoses,
                    o.has("doses_bypass_hurt_cooldown") ? o.get("doses_bypass_hurt_cooldown").getAsBoolean()
                        : defaults.dosesBypassHurtCooldown);
            }
            Files.createDirectories(file.getParent());
            JsonObject o = new JsonObject();
            o.addProperty("max_doses", defaults.maxDoses);
            o.addProperty("doses_bypass_hurt_cooldown", defaults.dosesBypassHurtCooldown);
            Files.write(file, (GSON.toJson(o) + "\n").getBytes(StandardCharsets.UTF_8));
        } catch (IOException | RuntimeException e) {
            EffectOverload.LOGGER.warn("Could not read {}, using the defaults: {}", file, e.toString());
        }
        return defaults;
    }
}
