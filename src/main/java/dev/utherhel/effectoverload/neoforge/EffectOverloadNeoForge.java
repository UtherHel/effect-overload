package dev.utherhel.effectoverload.neoforge;

//? if neoforge {
/*import dev.utherhel.effectoverload.Compat;
import dev.utherhel.effectoverload.EffectOverload;
import dev.utherhel.effectoverload.platform.EffectOverloadPlatform;
import java.nio.file.Path;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import org.jetbrains.annotations.Nullable;

@Mod(EffectOverload.MOD_ID)
public final class EffectOverloadNeoForge {
    public EffectOverloadNeoForge(IEventBus modBus) {
        EffectOverload.init(new NeoForgePlatform());
        NeoForgeNetwork.register(modBus);
        if (FMLEnvironment.dist == Dist.CLIENT) NeoForgeEffectRendering.install();
    }

    // Fires the MobEffectEvents that NeoForge fires from the LivingEntity methods Effect Overload takes over.
    static final class NeoForgePlatform implements EffectOverloadPlatform {
        @Override
        public Path configDir() {
            return FMLPaths.CONFIGDIR.get();
        }

        @Override
        public void onAdded(LivingEntity entity, @Nullable MobEffectInstance old, MobEffectInstance added, @Nullable Entity source) {
            NeoForge.EVENT_BUS.post(new MobEffectEvent.Added(entity, old, added, source));
        }

        @Override
        public boolean mayRemove(LivingEntity entity, MobEffect effect) {
            return !NeoForge.EVENT_BUS.post(new MobEffectEvent.Remove(entity, Compat.ref(effect), null)).isCanceled();
        }

        @Override
        public boolean mayRemove(LivingEntity entity, MobEffectInstance instance) {
            return !NeoForge.EVENT_BUS.post(new MobEffectEvent.Remove(entity, instance, null)).isCanceled();
        }

        @Override
        public void onExpired(LivingEntity entity, MobEffectInstance instance) {
            NeoForge.EVENT_BUS.post(new MobEffectEvent.Expired(entity, instance));
        }
    }
}
*///?}
