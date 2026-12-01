package dev.utherhel.effectoverload.forge;

//? if forge {
/*import dev.utherhel.effectoverload.EffectOverload;
import dev.utherhel.effectoverload.platform.EffectOverloadPlatform;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import org.jetbrains.annotations.Nullable;
//? if >=1.19 {
import net.minecraftforge.event.entity.living.MobEffectEvent;
//?} else {
/^import net.minecraftforge.event.entity.living.PotionEvent;
^///?}
//? if <1.21.6 {
import net.minecraftforge.common.MinecraftForge;
//?}
//? if >=1.20.2 {
/^import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraftforge.fml.loading.FMLEnvironment;
^///?} else {
import net.minecraftforge.fml.DistExecutor;
//?}

@Mod(EffectOverload.MOD_ID)
public final class EffectOverloadForge {
    public EffectOverloadForge() {
        EffectOverload.init(new ForgePlatform());
        //? if <1.19.3 {
        /^ForgeRegistration.register(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        ^///?}
        //? if >=1.20.2 {
        /^ForgeNetwork.register();
        if (FMLEnvironment.dist == Dist.CLIENT) ForgeEffectRendering.install();
        ^///?} else {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ForgeEffectRendering::install);
        //?}
    }

    // Fires the effect events that Forge fires from the LivingEntity methods Effect Overload takes over
    // (MobEffectEvent from 1.19, PotionEvent before; from 1.21.6 each event has its own bus).
    static final class ForgePlatform implements EffectOverloadPlatform {
        @Override
        public java.nio.file.Path configDir() {
            return FMLPaths.CONFIGDIR.get();
        }

        @Override
        public void onAdded(LivingEntity entity, @Nullable MobEffectInstance old, MobEffectInstance added, @Nullable Entity source) {
            //? if >=1.21.6 {
            /^MobEffectEvent.Added.BUS.post(new MobEffectEvent.Added(entity, old, added, source));
            ^///?} else if >=1.19 {
            MinecraftForge.EVENT_BUS.post(new MobEffectEvent.Added(entity, old, added, source));
            //?} else {
            /^MinecraftForge.EVENT_BUS.post(new PotionEvent.PotionAddedEvent(entity, old, added, source));
            ^///?}
        }

        @Override
        public boolean mayRemove(LivingEntity entity, MobEffect effect) {
            //? if >=1.21.6 {
            /^return !MobEffectEvent.Remove.BUS.post(new MobEffectEvent.Remove(entity, effect));
            ^///?} else if >=1.19 {
            return !MinecraftForge.EVENT_BUS.post(new MobEffectEvent.Remove(entity, effect));
            //?} else {
            /^return !MinecraftForge.EVENT_BUS.post(new PotionEvent.PotionRemoveEvent(entity, effect));
            ^///?}
        }

        @Override
        public boolean mayRemove(LivingEntity entity, MobEffectInstance instance) {
            //? if >=1.21.6 {
            /^return !MobEffectEvent.Remove.BUS.post(new MobEffectEvent.Remove(entity, instance));
            ^///?} else if >=1.19 {
            return !MinecraftForge.EVENT_BUS.post(new MobEffectEvent.Remove(entity, instance));
            //?} else {
            /^return !MinecraftForge.EVENT_BUS.post(new PotionEvent.PotionRemoveEvent(entity, instance));
            ^///?}
        }

        @Override
        public void onExpired(LivingEntity entity, MobEffectInstance instance) {
            //? if >=1.21.6 {
            /^MobEffectEvent.Expired.BUS.post(new MobEffectEvent.Expired(entity, instance));
            ^///?} else if >=1.19 {
            MinecraftForge.EVENT_BUS.post(new MobEffectEvent.Expired(entity, instance));
            //?} else {
            /^MinecraftForge.EVENT_BUS.post(new PotionEvent.PotionExpiryEvent(entity, instance));
            ^///?}
        }

        //? if >=1.20.2 {
        /^// Forge carries mod payloads in its own packets: the stack messages go through ForgeNetwork's channel
        @Override
        public Packet<?> stackPacket(FriendlyByteBuf buf) {
            return ForgeNetwork.packet(buf);
        }

        @Override
        public boolean canReceiveStacks(net.minecraft.server.level.ServerPlayer player) {
            return ForgeNetwork.canSend(player);
        }
        ^///?}
    }
}
*///?}
