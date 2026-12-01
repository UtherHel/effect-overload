package dev.utherhel.effectoverload.neoforge;

//? if neoforge {
/*import dev.utherhel.effectoverload.Compat;
import dev.utherhel.effectoverload.EffectOverload;
import dev.utherhel.effectoverload.platform.EffectOverloadPlatform;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import org.jetbrains.annotations.Nullable;

@Mod(EffectOverload.MOD_ID)
public final class EffectOverloadNeoForge {
    // NeoForge hands the mod bus and the side to the constructor
    public EffectOverloadNeoForge(IEventBus modBus, Dist dist) {
        EffectOverload.init(new NeoForgePlatform());
        NeoForgeNetwork.register(modBus);
        if (dist == Dist.CLIENT) NeoForgeEffectRendering.install();
    }

    // Fires the MobEffectEvents that NeoForge fires from the LivingEntity methods Effect Overload takes over.
    static final class NeoForgePlatform implements EffectOverloadPlatform {
        @Override
        public java.nio.file.Path configDir() {
            return FMLPaths.CONFIGDIR.get();
        }

        @Override
        public void onAdded(LivingEntity entity, @Nullable MobEffectInstance old, MobEffectInstance added, @Nullable Entity source) {
            NeoForge.EVENT_BUS.post(new MobEffectEvent.Added(entity, old, added, source));
        }

        @Override
        public boolean mayRemove(LivingEntity entity, MobEffect effect) {
            return !NeoForge.EVENT_BUS.post(removeEvent(entity, effect)).isCanceled();
        }

        @Override
        public boolean mayRemove(LivingEntity entity, MobEffectInstance instance) {
            return !NeoForge.EVENT_BUS.post(removeEvent(entity, instance)).isCanceled();
        }

        // NeoForge 21.2 dropped the effect cures (vanilla's consume effects took over) and the cure argument
        private static MobEffectEvent.Remove removeEvent(LivingEntity entity, MobEffect effect) {
            //? if >=1.21.2 {
            /^return new MobEffectEvent.Remove(entity, Compat.ref(effect));
            ^///?} else {
            return new MobEffectEvent.Remove(entity, Compat.ref(effect), null);
            //?}
        }

        private static MobEffectEvent.Remove removeEvent(LivingEntity entity, MobEffectInstance instance) {
            //? if >=1.21.2 {
            /^return new MobEffectEvent.Remove(entity, instance);
            ^///?} else {
            return new MobEffectEvent.Remove(entity, instance, null);
            //?}
        }

        @Override
        public void onExpired(LivingEntity entity, MobEffectInstance instance) {
            NeoForge.EVENT_BUS.post(new MobEffectEvent.Expired(entity, instance));
        }

        @Override
        public boolean canReceiveStacks(net.minecraft.server.level.ServerPlayer player) {
            return NeoForgeNetwork.canSend(player);
        }
    }
}
*///?}
