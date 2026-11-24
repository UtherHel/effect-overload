package dev.utherhel.effectoverload.forge;

//? if forge {
/*import dev.utherhel.effectoverload.EffectOverload;
import dev.utherhel.effectoverload.platform.EffectOverloadPlatform;
import java.nio.file.Path;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import org.jetbrains.annotations.Nullable;

@Mod(EffectOverload.MOD_ID)
public final class EffectOverloadForge {
    public EffectOverloadForge() {
        EffectOverload.init(new ForgePlatform());
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ForgeEffectRendering::install);
    }

    // Fires the {@code MobEffectEvent}s that Forge fires from the LivingEntity methods Effect Overload takes over.
    static final class ForgePlatform implements EffectOverloadPlatform {
        @Override
        public Path configDir() {
            return FMLPaths.CONFIGDIR.get();
        }

        @Override
        public void onAdded(LivingEntity entity, @Nullable MobEffectInstance old, MobEffectInstance added, @Nullable Entity source) {
            MinecraftForge.EVENT_BUS.post(new MobEffectEvent.Added(entity, old, added, source));
        }

        @Override
        public boolean mayRemove(LivingEntity entity, MobEffect effect) {
            return !MinecraftForge.EVENT_BUS.post(new MobEffectEvent.Remove(entity, effect));
        }

        @Override
        public boolean mayRemove(LivingEntity entity, MobEffectInstance instance) {
            return !MinecraftForge.EVENT_BUS.post(new MobEffectEvent.Remove(entity, instance));
        }

        @Override
        public void onExpired(LivingEntity entity, MobEffectInstance instance) {
            MinecraftForge.EVENT_BUS.post(new MobEffectEvent.Expired(entity, instance));
        }
    }
}
*///?}
