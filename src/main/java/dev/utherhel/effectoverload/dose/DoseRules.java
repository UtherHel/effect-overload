package dev.utherhel.effectoverload.dose;

import java.util.UUID;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;
//? if >=1.18.2 {
import net.minecraft.tags.TagKey;
//?}
//? if >=1.20 {
import dev.utherhel.effectoverload.EffectOverload;
//?} else {
/*import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.utherhel.effectoverload.Compat;
import dev.utherhel.effectoverload.EffectOverload;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
*///?}
//? if >=1.19.3 {
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
//?} else {
/*import net.minecraft.core.Registry;
*///?}

/** Which dose an application of an effect belongs to. */
public final class DoseRules {
    /*
     * Effects that never take more than one dose: every source refreshes the same dose, as in vanilla. For effects whose
     * level is all that matters (Night Vision, Invisibility, Water Breathing, ...) and the raid/village markers. A tag
     * from 1.18.2; before that the game has no effect tags and the list in the mod's tag file is used as is.
     */
    //? if >=1.19.3 {
    public static final TagKey<MobEffect> SINGLE_DOSE = TagKey.create(Registries.MOB_EFFECT, EffectOverload.id("single_dose"));
    //?} else if >=1.18.2 {
    /*public static final TagKey<MobEffect> SINGLE_DOSE = TagKey.create(Registry.MOB_EFFECT_REGISTRY, EffectOverload.id("single_dose"));
    *///?}
    //? if <1.20 {
    /*private static Set<String> singleDose;
    *///?}

    private DoseRules() {
    }

    /** The dose key for {@code effect} applied by {@code source}: the source's UUID, or null for the ambient dose. */
    @Nullable
    public static UUID key(MobEffect effect, @Nullable Entity source) {
        if (source == null || singleDose(effect)) return null;
        return source.getUUID();
    }

    public static boolean singleDose(MobEffect effect) {
        //? if >=1.20 {
        return BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect).is(SINGLE_DOSE);
        //?} else if >=1.19.3 {
        /*// Forge 1.19.3 does not see effect tags through wrapAsHolder: the mod's own list counts too
        return singleDoseList().contains(String.valueOf(Compat.key(effect))) || BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect).is(SINGLE_DOSE);
        *///?} else if >=1.18.2 {
        /*// Forge 1.18.2 does not load effect tags from data packs: the mod's own list counts too
        return singleDoseList().contains(String.valueOf(Compat.key(effect)))
            || Registry.MOB_EFFECT.getResourceKey(effect).map(k -> Registry.MOB_EFFECT.getHolderOrThrow(k).is(SINGLE_DOSE)).orElse(false);
        *///?} else {
        /*return singleDoseList().contains(String.valueOf(Compat.key(effect)));
        *///?}
    }

    //? if <1.20 {
    /*private static synchronized Set<String> singleDoseList() {
        if (singleDose != null) return singleDose;
        Set<String> ids = new HashSet<>();
        try (InputStream in = DoseRules.class.getResourceAsStream("/data/effect_overload/tags/mob_effect/single_dose.json")) {
            if (in != null) {
                JsonObject o = new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                for (JsonElement e : o.getAsJsonArray("values")) {
                    // "minecraft:x" or {"id": "minecraft:x", "required": false} (Darkness came with 1.19)
                    ids.add(e.isJsonObject() ? e.getAsJsonObject().get("id").getAsString() : e.getAsString());
                }
            }
        } catch (Exception e) {
            EffectOverload.LOGGER.warn("Could not read the single dose list: {}", e.toString());
        }
        singleDose = ids;
        return ids;
    }
    *///?}
}
