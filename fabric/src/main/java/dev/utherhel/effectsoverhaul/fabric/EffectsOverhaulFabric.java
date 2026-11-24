package dev.utherhel.effectsoverhaul.fabric;

import dev.utherhel.effectsoverhaul.EffectsOverhaul;
import net.fabricmc.api.ModInitializer;

public final class EffectsOverhaulFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        EffectsOverhaul.init();
    }
}
