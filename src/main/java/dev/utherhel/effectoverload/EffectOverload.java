package dev.utherhel.effectoverload;

import dev.utherhel.effectoverload.platform.EffectOverloadPlatform;
import net.minecraft.resources.ResourceLocation;
//? if >=1.18.2 {
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
//?} else {
/*import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
*///?}

/**
 * Effect Overload: every source of a mob effect is its own stack. Two spiders poison you twice, two allies' Strength stacks, and
 * each stack runs out on its own; the same source (a beacon, a potion you drink, a wither rose) refreshes its stack the
 * way vanilla does. On top of that: attributes for the chance to shrug off an effect and for how long effects last, five
 * effects that move them, and the Cleansing armour enchantment.
 *
 * <p>Content is registered into the vanilla registries during bootstrap ({@code BuiltInRegistriesMixin}); the loader
 * entry points only hand over their {@link EffectOverloadPlatform}.
 */
public final class EffectOverload {
    public static final String MOD_ID = "effect_overload";
    //? if >=1.18.2 {
    public static final Logger LOGGER = LogUtils.getLogger();
    //?} else {
    /*public static final Logger LOGGER = LogManager.getLogger(MOD_ID);
    *///?}

    private static EffectOverloadPlatform platform = EffectOverloadPlatform.NONE;

    private EffectOverload() {
    }

    public static ResourceLocation id(String path) {
        return Compat.id(MOD_ID, path);
    }

    public static void init(EffectOverloadPlatform loader) {
        platform = loader;
    }

    /**
     * Registers the attributes, effects and enchantment; idempotent. Called by {@code BuiltInRegistriesMixin} just
     * before vanilla freezes the registries, and on Fabric from the mod initializer, where Fabric API keeps the
     * registries open for mods (it defers vanilla's freeze and runs the bootstrap again at server start).
     */
    public static void registerContent() {
        dev.utherhel.effectoverload.attribute.EffectOverloadAttributes.register();
        dev.utherhel.effectoverload.effect.EffectOverloadEffects.register();
        dev.utherhel.effectoverload.enchantment.Cleansing.register();
    }

    public static EffectOverloadPlatform platform() {
        return platform;
    }
}
