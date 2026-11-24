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
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import org.jetbrains.annotations.Nullable;
//? if >=1.19 {
import net.minecraftforge.event.entity.living.MobEffectEvent;
//?} else {
/^import net.minecraftforge.event.entity.living.PotionEvent;
^///?}

@Mod(EffectOverload.MOD_ID)
public final class EffectOverloadForge {
    public EffectOverloadForge() {
        EffectOverload.init(new ForgePlatform());
        //? if <1.19.3 {
        /^ForgeRegistration.register(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        ^///?}
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ForgeEffectRendering::install);
    }

    // Fires the effect events that Forge fires from the LivingEntity methods Effect Overload takes over
    // (MobEffectEvent from 1.19, PotionEvent before).
    static final class ForgePlatform implements EffectOverloadPlatform {
        @Override
        public Path configDir() {
            return FMLPaths.CONFIGDIR.get();
        }

        @Override
        public void onAdded(LivingEntity entity, @Nullable MobEffectInstance old, MobEffectInstance added, @Nullable Entity source) {
            //? if >=1.19 {
            MinecraftForge.EVENT_BUS.post(new MobEffectEvent.Added(entity, old, added, source));
            //?} else {
            /^MinecraftForge.EVENT_BUS.post(new PotionEvent.PotionAddedEvent(entity, old, added, source));
            ^///?}
        }

        @Override
        public boolean mayRemove(LivingEntity entity, MobEffect effect) {
            //? if >=1.19 {
            return !MinecraftForge.EVENT_BUS.post(new MobEffectEvent.Remove(entity, effect));
            //?} else {
            /^return !MinecraftForge.EVENT_BUS.post(new PotionEvent.PotionRemoveEvent(entity, effect));
            ^///?}
        }

        @Override
        public boolean mayRemove(LivingEntity entity, MobEffectInstance instance) {
            //? if >=1.19 {
            return !MinecraftForge.EVENT_BUS.post(new MobEffectEvent.Remove(entity, instance));
            //?} else {
            /^return !MinecraftForge.EVENT_BUS.post(new PotionEvent.PotionRemoveEvent(entity, instance));
            ^///?}
        }

        @Override
        public void onExpired(LivingEntity entity, MobEffectInstance instance) {
            //? if >=1.19 {
            MinecraftForge.EVENT_BUS.post(new MobEffectEvent.Expired(entity, instance));
            //?} else {
            /^MinecraftForge.EVENT_BUS.post(new PotionEvent.PotionExpiryEvent(entity, instance));
            ^///?}
        }
    }
}
*///?}
