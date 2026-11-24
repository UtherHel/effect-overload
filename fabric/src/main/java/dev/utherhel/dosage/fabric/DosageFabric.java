package dev.utherhel.dosage.fabric;

import dev.utherhel.dosage.Dosage;
import dev.utherhel.dosage.platform.DosagePlatform;
import java.nio.file.Path;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public final class DosageFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        Dosage.init(new DosagePlatform() {
            @Override
            public Path configDir() {
                return FabricLoader.getInstance().getConfigDir();
            }
        });
        Dosage.registerContent();
    }
}
