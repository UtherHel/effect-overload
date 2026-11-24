package dev.utherhel.effectsoverhaul.mixin;

import dev.utherhel.effectsoverhaul.effect.ParallelEffectInstance;
import dev.utherhel.effectsoverhaul.effect.ParallelEffectsAccess;
import dev.utherhel.effectsoverhaul.effect.ParallelEffectsHolder;
import dev.utherhel.effectsoverhaul.network.EffectPackets;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Reroutes all vanilla mob-effect handling on {@link LivingEntity} to the parallel
 * holder. Vanilla map-based methods now operate on a synthesized view of the parallel
 * data so that any unmodified callers (advancement triggers, food, etc.) keep working.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin implements ParallelEffectsAccess {

    @Shadow protected boolean effectsDirty;

    @Shadow protected abstract void removeEffectParticles();
    @Shadow public abstract AttributeMap getAttributes();
    @Shadow public abstract boolean canBeAffected(MobEffectInstance mobEffectInstance);
    @Shadow public abstract MobType getMobType();

    @Shadow private static EntityDataAccessor<Integer> DATA_EFFECT_COLOR_ID;
    @Shadow private static EntityDataAccessor<Boolean> DATA_EFFECT_AMBIENCE_ID;

    @Unique
    private final ParallelEffectsHolder effectsoverhaul$holder = new ParallelEffectsHolder();

    @Override
    public ParallelEffectsHolder effectsoverhaul$getHolder() {
        return this.effectsoverhaul$holder;
    }

    @Override
    public void effectsoverhaul$setEffectsDirty(boolean dirty) {
        this.effectsDirty = dirty;
    }

    @Unique
    private LivingEntity effectsoverhaul$self() {
        return (LivingEntity) (Object) this;
    }

    /* --------------------------------------------------------------------- */
    /*  Save / Load                                                          */
    /* --------------------------------------------------------------------- */

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void effectsoverhaul$saveExtra(CompoundTag tag, CallbackInfo ci) {
        this.effectsoverhaul$holder.save(tag);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void effectsoverhaul$loadExtra(CompoundTag tag, CallbackInfo ci) {
        LivingEntity self = this.effectsoverhaul$self();
        this.effectsoverhaul$holder.load(tag);
        if (!self.level().isClientSide) {
            for (ParallelEffectInstance instance : this.effectsoverhaul$holder.getInstances()) {
                ParallelEffectsHolder.addAttributeModifiersFor(self, this.getAttributes(), instance);
            }
        }
        this.effectsDirty = true;
    }

    /* --------------------------------------------------------------------- */
    /*  Map-shaped accessors                                                 */
    /* --------------------------------------------------------------------- */

    /**
     * @author EffectsOverhaul
     * @reason Replace the vanilla map-based view with a synthesized one backed by the parallel holder.
     */
    @Overwrite
    public Map<MobEffect, MobEffectInstance> getActiveEffectsMap() {
        return this.effectsoverhaul$holder.asVanillaView();
    }

    /**
     * @author EffectsOverhaul
     * @reason Aggregate every parallel instance for callers that just iterate the collection.
     */
    @Overwrite
    public Collection<MobEffectInstance> getActiveEffects() {
        List<MobEffectInstance> list = new ArrayList<>(this.effectsoverhaul$holder.getInstances().size());
        for (ParallelEffectInstance pe : this.effectsoverhaul$holder.getInstances()) {
            list.add(pe.toVanillaView());
        }
        return Collections.unmodifiableCollection(list);
    }

    /**
     * @author EffectsOverhaul
     * @reason Check the parallel holder.
     */
    @Overwrite
    public boolean hasEffect(MobEffect mobEffect) {
        return this.effectsoverhaul$holder.hasEffect(mobEffect);
    }

    /**
     * @author EffectsOverhaul
     * @reason Return the strongest parallel instance of the requested effect.
     */
    @Overwrite
    @Nullable
    public MobEffectInstance getEffect(MobEffect mobEffect) {
        ParallelEffectInstance instance = this.effectsoverhaul$holder.getStrongest(mobEffect);
        return instance == null ? null : instance.toVanillaView();
    }

    /* --------------------------------------------------------------------- */
    /*  Add / remove effect                                                  */
    /* --------------------------------------------------------------------- */

    /**
     * @author EffectsOverhaul
     * @reason Always create a brand-new parallel instance instead of merging into a single map slot.
     */
    @Overwrite
    public boolean addEffect(MobEffectInstance mobEffectInstance, @Nullable Entity source) {
        if (!this.canBeAffected(mobEffectInstance)) {
            return false;
        }
        LivingEntity self = this.effectsoverhaul$self();
        if (dev.utherhel.effectsoverhaul.attribute.EffectsOverhaulAttributes
                .shouldAvoid(self, mobEffectInstance.getEffect(), self.getRandom())) {
            return false;
        }
        MobEffectInstance scaled = effectsoverhaul$scaleDuration(mobEffectInstance, self);
        if (scaled == null) {
            return false;
        }
        ParallelEffectInstance instance = ParallelEffectInstance.fromVanilla(scaled);
        this.effectsoverhaul$holder.add(instance);
        if (!self.level().isClientSide) {
            ParallelEffectsHolder.addAttributeModifiersFor(self, this.getAttributes(), instance);
            com.mojang.logging.LogUtils.getLogger().info("[EO-ADD] created instance id={} offset={} age={} holderSize={}",
                    instance.getId().toString().substring(0, 8), instance.getTickOffset(), instance.getTickAge(),
                    this.effectsoverhaul$holder.getInstances().size());
        }
        this.onEffectAdded(instance.toVanillaView(), source);
        this.effectsoverhaul$broadcastAdd(instance);
        return true;
    }

    @Unique
    @Nullable
    private MobEffectInstance effectsoverhaul$scaleDuration(MobEffectInstance source, LivingEntity self) {
        if (source.isInfiniteDuration()) {
            return source;
        }
        double multiplier = dev.utherhel.effectsoverhaul.attribute.EffectsOverhaulAttributes
                .computeDurationMultiplier(self, source.getEffect());
        if (multiplier <= 0.0D) {
            return null;
        }
        if (Math.abs(multiplier - 1.0D) < 1.0E-6D) {
            return source;
        }
        int scaledDuration = (int) Math.max(1L, Math.round(source.getDuration() * multiplier));
        return new MobEffectInstance(source.getEffect(), scaledDuration, source.getAmplifier(),
                source.isAmbient(), source.isVisible(), source.showIcon(), null, source.getFactorData());
    }

    /**
     * @author EffectsOverhaul
     * @reason Same parallel-add semantics as {@link #addEffect} but without canBeAffected gating.
     */
    @Overwrite
    public void forceAddEffect(MobEffectInstance mobEffectInstance, @Nullable Entity source) {
        LivingEntity self = this.effectsoverhaul$self();
        ParallelEffectInstance instance = ParallelEffectInstance.fromVanilla(mobEffectInstance);
        this.effectsoverhaul$holder.add(instance);
        if (!self.level().isClientSide) {
            ParallelEffectsHolder.addAttributeModifiersFor(self, this.getAttributes(), instance);
        }
        this.onEffectAdded(instance.toVanillaView(), source);
        this.effectsoverhaul$broadcastAdd(instance);
    }

    /**
     * @author EffectsOverhaul
     * @reason Remove every parallel instance of the given effect (vanilla one-call semantics).
     */
    @Overwrite
    @Nullable
    public MobEffectInstance removeEffectNoUpdate(@Nullable MobEffect mobEffect) {
        if (mobEffect == null) {
            return null;
        }
        LivingEntity self = this.effectsoverhaul$self();
        if (!self.level().isClientSide) {
            for (ParallelEffectInstance pi : this.effectsoverhaul$holder.getAllOf(mobEffect)) {
                ParallelEffectsHolder.removeAttributeModifiersFor(self, this.getAttributes(), pi);
            }
        }
        List<ParallelEffectInstance> removed = this.effectsoverhaul$holder.removeAllOf(mobEffect);
        if (removed.isEmpty()) {
            return null;
        }
        if (!self.level().isClientSide) {
            for (ParallelEffectInstance instance : removed) {
                this.effectsoverhaul$broadcastRemove(instance.getId());
            }
        }
        return removed.get(0).toVanillaView();
    }

    /**
     * @author EffectsOverhaul
     * @reason Remove every parallel instance of the given effect.
     */
    @Overwrite
    public boolean removeEffect(MobEffect mobEffect) {
        LivingEntity self = this.effectsoverhaul$self();
        if (!self.level().isClientSide) {
            for (ParallelEffectInstance pi : this.effectsoverhaul$holder.getAllOf(mobEffect)) {
                ParallelEffectsHolder.removeAttributeModifiersFor(self, this.getAttributes(), pi);
            }
        }
        List<ParallelEffectInstance> removed = this.effectsoverhaul$holder.removeAllOf(mobEffect);
        if (removed.isEmpty()) {
            return false;
        }
        for (ParallelEffectInstance instance : removed) {
            this.onEffectRemoved(instance.toVanillaView());
            if (!self.level().isClientSide) {
                this.effectsoverhaul$broadcastRemove(instance.getId());
            }
        }
        return true;
    }

    /**
     * @author EffectsOverhaul
     * @reason Wipe every parallel instance, preserving vanilla-style onEffectRemoved call order.
     */
    @Overwrite
    public boolean removeAllEffects() {
        LivingEntity self = this.effectsoverhaul$self();
        if (self.level().isClientSide) {
            return false;
        }
        for (ParallelEffectInstance pi : this.effectsoverhaul$holder.getInstances()) {
            ParallelEffectsHolder.removeAttributeModifiersFor(self, this.getAttributes(), pi);
        }
        List<ParallelEffectInstance> removed = this.effectsoverhaul$holder.removeAll();
        if (removed.isEmpty()) {
            return false;
        }
        for (ParallelEffectInstance instance : removed) {
            this.onEffectRemoved(instance.toVanillaView());
            this.effectsoverhaul$broadcastRemove(instance.getId());
        }
        return true;
    }

    /* --------------------------------------------------------------------- */
    /*  Tick                                                                 */
    /* --------------------------------------------------------------------- */

    /**
     * @author EffectsOverhaul
     * @reason Tick every parallel instance independently.
     */
    @Overwrite
    public void tickEffects() {
        LivingEntity self = this.effectsoverhaul$self();
        this.effectsoverhaul$holder.tickAll(self, expired -> {
            ParallelEffectsHolder.removeAttributeModifiersFor(self, this.getAttributes(), expired);
            this.onEffectRemoved(expired.toVanillaView());
            this.effectsoverhaul$broadcastRemove(expired.getId());
        });

        if (!self.level().isClientSide) {
            for (ParallelEffectInstance instance : this.effectsoverhaul$holder.getInstances()) {
                if (instance.getDuration() > 0 && instance.getDuration() % 600 == 0) {
                    this.effectsoverhaul$broadcastUpdate(instance);
                }
            }
        }

        if (this.effectsDirty) {
            if (!self.level().isClientSide) {
                this.updateInvisibilityStatus();
            }
            this.effectsDirty = false;
        }

        int color = self.getEntityData().get(DATA_EFFECT_COLOR_ID);
        boolean ambient = self.getEntityData().get(DATA_EFFECT_AMBIENCE_ID);
        if (color > 0) {
            boolean spawn;
            if (self.isInvisible()) {
                spawn = self.getRandom().nextInt(15) == 0;
            } else {
                spawn = self.getRandom().nextBoolean();
            }
            if (ambient) {
                spawn &= self.getRandom().nextInt(5) == 0;
            }
            if (spawn) {
                double r = (color >> 16 & 255) / 255.0D;
                double g = (color >> 8  & 255) / 255.0D;
                double b = (color       & 255) / 255.0D;
                self.level().addParticle(
                        ambient ? ParticleTypes.AMBIENT_ENTITY_EFFECT : ParticleTypes.ENTITY_EFFECT,
                        self.getRandomX(0.5D), self.getRandomY(), self.getRandomZ(0.5D),
                        r, g, b);
            }
        }
    }

    /**
     * @author EffectsOverhaul
     * @reason Aggregate particle color over all parallel instances.
     */
    @Overwrite
    public void updateInvisibilityStatus() {
        LivingEntity self = this.effectsoverhaul$self();
        if (this.effectsoverhaul$holder.isEmpty()) {
            this.removeEffectParticles();
            self.setInvisible(false);
        } else {
            self.getEntityData().set(DATA_EFFECT_AMBIENCE_ID, this.effectsoverhaul$holder.areAllAmbient());
            self.getEntityData().set(DATA_EFFECT_COLOR_ID, this.effectsoverhaul$holder.computeParticleColor());
            self.setInvisible(this.effectsoverhaul$holder.grantsInvisibility());
        }
    }

    /* --------------------------------------------------------------------- */
    /*  onEffect* notification hooks                                          */
    /* --------------------------------------------------------------------- */

    /**
     * @author EffectsOverhaul
     * @reason Notification-only hook; per-instance attribute modifiers are attached at the call sites.
     */
    @Overwrite
    public void onEffectAdded(MobEffectInstance mobEffectInstance, @Nullable Entity source) {
        this.effectsDirty = true;
    }

    /**
     * @author EffectsOverhaul
     * @reason Notification-only hook; per-instance attribute modifiers stay attached as long as
     * the underlying parallel instance is alive.
     */
    @Overwrite
    public void onEffectUpdated(MobEffectInstance mobEffectInstance, boolean reapplyAttributes, @Nullable Entity source) {
        this.effectsDirty = true;
    }

    /**
     * @author EffectsOverhaul
     * @reason Per-instance attribute modifiers are managed at the call sites; this hook just
     * flags the effects state as dirty so the next tick refreshes particles.
     */
    @Overwrite
    public void onEffectRemoved(MobEffectInstance mobEffectInstance) {
        this.effectsDirty = true;
    }

    /**
     * @author EffectsOverhaul
     * @reason Vanilla helper expects per-effect packets; replaced with a parallel sync to passengers.
     */
    @Overwrite
    public void sendEffectToPassengers(MobEffectInstance mobEffectInstance) {
        LivingEntity self = this.effectsoverhaul$self();
        for (Entity entity : self.getPassengers()) {
            if (entity instanceof ServerPlayer sp) {
                sp.connection.send(EffectPackets.syncAll(self.getId(),
                        this.effectsoverhaul$holder.getInstances()));
            }
        }
    }

    /* --------------------------------------------------------------------- */
    /*  Networking helpers                                                   */
    /* --------------------------------------------------------------------- */

    @Unique
    private void effectsoverhaul$broadcastAdd(ParallelEffectInstance instance) {
        LivingEntity self = this.effectsoverhaul$self();
        if (self.level().isClientSide) return;
        this.effectsoverhaul$broadcast(EffectPackets.addOrUpdate(self.getId(), instance, false));
    }

    @Unique
    private void effectsoverhaul$broadcastUpdate(ParallelEffectInstance instance) {
        LivingEntity self = this.effectsoverhaul$self();
        if (self.level().isClientSide) return;
        this.effectsoverhaul$broadcast(EffectPackets.addOrUpdate(self.getId(), instance, true));
    }

    @Unique
    private void effectsoverhaul$broadcastRemove(UUID instanceId) {
        LivingEntity self = this.effectsoverhaul$self();
        if (self.level().isClientSide) return;
        this.effectsoverhaul$broadcast(EffectPackets.remove(self.getId(), instanceId));
    }

    @Unique
    private void effectsoverhaul$broadcast(Packet<?> packet) {
        LivingEntity self = this.effectsoverhaul$self();
        if (!(self.level() instanceof ServerLevel level)) {
            return;
        }
        level.getChunkSource().broadcastAndSend(self, packet);
        for (Entity entity : self.getPassengers()) {
            if (entity instanceof ServerPlayer sp) {
                sp.connection.send(packet);
            }
        }
    }
}
