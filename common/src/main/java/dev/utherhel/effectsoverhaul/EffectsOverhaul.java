package dev.utherhel.effectsoverhaul;

import net.minecraft.resources.ResourceLocation;

/**
 * Main entry point for the Effects Overhaul mod.
 *
 * <p>The mod replaces vanilla mob effect handling with a parallel system that allows
 * multiple independent instances of the same effect to be applied to a living entity
 * simultaneously (e.g. {@code Poison I} and {@code Poison II} side by side, or two
 * separate {@code Poison I} instances each with their own duration).
 */
public final class EffectsOverhaul {
    public static final String MOD_ID = "effects_overhaul";

    public static final ResourceLocation PACKET_ADD_EFFECT     = id("add_effect");
    public static final ResourceLocation PACKET_UPDATE_EFFECT  = id("update_effect");
    public static final ResourceLocation PACKET_REMOVE_EFFECT  = id("remove_effect");
    public static final ResourceLocation PACKET_SYNC_ALL       = id("sync_all");

    private EffectsOverhaul() {}

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }

    public static void init() {
        // Attributes are registered through BuiltInRegistriesMixin during vanilla bootstrap.
        // All other behavior is wired through mixins; nothing else is needed here.
    }
}
