package dev.utherhel.dosage.mixin;

import dev.utherhel.dosage.Dosage;
import dev.utherhel.dosage.attribute.DosageAttributes;
import dev.utherhel.dosage.config.DosageConfig;
import dev.utherhel.dosage.dose.Dose;
import dev.utherhel.dosage.dose.DoseContext;
import dev.utherhel.dosage.dose.DoseHolder;
import dev.utherhel.dosage.dose.DoseRules;
import dev.utherhel.dosage.dose.Doses;
import dev.utherhel.dosage.network.DosePackets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Doses on every living entity. The effect methods are taken over at their head (instead of {@code @Overwrite}, so
 * other mods' injections into them still apply); the {@code onEffectAdded / Updated / Removed} callbacks stay vanilla
 * and run once per dose, inside {@link DoseContext} so every dose keeps its own attribute modifiers.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin implements DoseHolder {
    @Shadow @Final private Map<MobEffect, MobEffectInstance> activeEffects;
    @Shadow protected boolean effectsDirty;

    @Shadow public abstract boolean canBeAffected(MobEffectInstance instance);
    @Shadow protected abstract void onEffectAdded(MobEffectInstance instance, @Nullable Entity source);
    @Shadow protected abstract void onEffectUpdated(MobEffectInstance instance, boolean reapply, @Nullable Entity source);
    @Shadow protected abstract void onEffectRemoved(MobEffectInstance instance);

    @Unique private Doses dosage$doses;

    @Override
    public Doses dosage$doses() {
        if (dosage$doses == null) dosage$doses = new Doses(activeEffects);
        return dosage$doses;
    }

    @Unique
    private LivingEntity dosage$self() {
        return (LivingEntity) (Object) this;
    }

    @Unique
    private boolean dosage$server() {
        return !dosage$self().level().isClientSide;
    }

    /* ---------------------------------------------------------------- reading */

    @Inject(method = "getActiveEffects", at = @At("HEAD"), cancellable = true)
    private void dosage$allDoses(CallbackInfoReturnable<Collection<MobEffectInstance>> cir) {
        cir.setReturnValue(dosage$doses().instances());
    }

    // getActiveEffectsMap / hasEffect / getEffect stay vanilla: they read the mirror (strongest dose per effect)

    /* ---------------------------------------------------------------- adding */

    @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
        at = @At("HEAD"), cancellable = true)
    private void dosage$addEffect(MobEffectInstance instance, @Nullable Entity source, CallbackInfoReturnable<Boolean> cir) {
        if (!canBeAffected(instance)) {
            cir.setReturnValue(false);
            return;
        }
        cir.setReturnValue(dosage$apply(instance, DoseRules.key(instance.getEffect(), source), source, false));
    }

    @Inject(method = "forceAddEffect", at = @At("HEAD"), cancellable = true)
    private void dosage$forceAddEffect(MobEffectInstance instance, @Nullable Entity source, CallbackInfo ci) {
        ci.cancel();
        if (canBeAffected(instance)) dosage$apply(instance, DoseRules.key(instance.getEffect(), source), source, true);
    }

    @Override
    public boolean dosage$apply(MobEffectInstance instance, @Nullable UUID key, @Nullable Entity source, boolean force) {
        LivingEntity self = dosage$self();
        Doses doses = dosage$doses();
        MobEffect effect = instance.getEffect();
        Dose dose = doses.find(effect, key);
        if (!force && dosage$server()) {
            if (dose == null && DosageAttributes.rollAvoid(self, effect, self.getRandom())) return false;
            instance = dosage$scaled(self, instance);
            if (instance == null) return false;
        }
        if (dose == null && doses.count(effect) >= DosageConfig.get().maxDoses) {
            dose = doses.endingFirst(effect); // a full set: the new dose refreshes the one that ends first
        }
        if (dosage$server()) Dosage.platform().onAdded(self, dose == null ? null : dose.instance(), instance, source);
        if (dose == null) {
            Dose added = new Dose(UUID.randomUUID(), key, instance);
            doses.add(added);
            MobEffectInstance i = instance;
            DoseContext.run(added, () -> onEffectAdded(i, source));
            dosage$send(added);
            return true;
        }
        Dose d = dose;
        if (force) {
            doses.replace(d, instance);
            MobEffectInstance i = instance;
            DoseContext.run(d, () -> onEffectUpdated(i, true, source));
        } else if (d.instance().update(instance)) {
            doses.changed();
            DoseContext.run(d, () -> onEffectUpdated(d.instance(), true, source));
        } else {
            return false;
        }
        dosage$send(d);
        return true;
    }

    /** The duration attributes; null when they drop the dose. */
    @Unique
    @Nullable
    private static MobEffectInstance dosage$scaled(LivingEntity self, MobEffectInstance instance) {
        if (instance.isInfiniteDuration() || instance.getEffect().isInstantenous()) return instance;
        double m = DosageAttributes.durationMultiplier(self, instance.getEffect());
        if (m <= 0.0D) return null;
        if (Math.abs(m - 1.0D) < 1.0E-6D) return instance;
        // through NBT, so everything the instance carries (hidden effect, factor data, Forge's curative items) stays
        CompoundTag tag = instance.save(new CompoundTag());
        tag.putInt("Duration", (int) Math.max(1L, Math.round(instance.getDuration() * m)));
        MobEffectInstance scaled = MobEffectInstance.load(tag);
        return scaled == null ? instance : scaled;
    }

    /* ---------------------------------------------------------------- removing */

    @Inject(method = "removeEffectNoUpdate", at = @At("HEAD"), cancellable = true)
    private void dosage$removeEffectNoUpdate(@Nullable MobEffect effect, CallbackInfoReturnable<MobEffectInstance> cir) {
        MobEffectInstance strongest = effect == null ? null : activeEffects.get(effect);
        for (Dose d : dosage$doses().removeIf(d -> d.effect() == effect)) dosage$sendRemoved(d);
        cir.setReturnValue(strongest);
    }

    @Inject(method = "removeEffect", at = @At("HEAD"), cancellable = true)
    private void dosage$removeEffect(MobEffect effect, CallbackInfoReturnable<Boolean> cir) {
        if (dosage$server() && !Dosage.platform().mayRemove(dosage$self(), effect)) {
            cir.setReturnValue(false);
            return;
        }
        List<Dose> removed = dosage$doses().removeIf(d -> d.effect() == effect);
        for (Dose d : removed) {
            DoseContext.run(d, () -> onEffectRemoved(d.instance()));
            dosage$sendRemoved(d);
        }
        cir.setReturnValue(!removed.isEmpty());
    }

    @Inject(method = "removeAllEffects", at = @At("HEAD"), cancellable = true)
    private void dosage$removeAllEffects(CallbackInfoReturnable<Boolean> cir) {
        if (!dosage$server()) {
            cir.setReturnValue(false);
            return;
        }
        boolean any = !dosage$doses().isEmpty();
        dosage$removeIf(i -> true);
        cir.setReturnValue(any);
    }

    @Override
    public boolean dosage$removeIf(Predicate<MobEffectInstance> filter) {
        LivingEntity self = dosage$self();
        List<Dose> removed = dosage$doses().removeIf(d -> filter.test(d.instance())
            && Dosage.platform().mayRemove(self, d.instance()));
        for (Dose d : removed) {
            DoseContext.run(d, () -> onEffectRemoved(d.instance()));
            dosage$sendRemoved(d);
        }
        return !removed.isEmpty();
    }

    /* ---------------------------------------------------------------- ticking */

    @Inject(method = "tickEffects", at = @At("HEAD"))
    private void dosage$tickDoses(CallbackInfo ci) {
        LivingEntity self = dosage$self();
        boolean server = dosage$server();
        Doses doses = dosage$doses();
        if (!doses.isEmpty()) {
            boolean bypass = server && DosageConfig.get().dosesBypassHurtCooldown;
            Set<MobEffect> ticked = new HashSet<>();
            boolean changed = false;
            for (Dose d : new ArrayList<>(doses.all())) {
                MobEffectInstance i = d.instance();
                int amplifier = i.getAmplifier();
                Runnable onUpdate = () -> DoseContext.run(d, () -> onEffectUpdated(i, true, null));
                boolean alive = bypass && !ticked.add(i.getEffect())
                    ? dosage$tickBypassingCooldown(self, i, onUpdate)
                    : i.tick(self, onUpdate);
                changed |= i.getAmplifier() != amplifier;
                if (!alive) {
                    if (!server) continue; // the server's remove packet ends it
                    Dosage.platform().onExpired(self, i);
                    doses.remove(d);
                    DoseContext.run(d, () -> onEffectRemoved(i));
                    dosage$sendRemoved(d);
                } else if (i.getDuration() % 600 == 0) {
                    DoseContext.run(d, () -> onEffectUpdated(i, false, null));
                    dosage$send(d);
                }
            }
            if (changed) doses.changed();
        }
    }

    /** Vanilla's own effect loop sees no effects; the rest of tickEffects (invisibility, particles) runs as usual. */
    @Redirect(method = "tickEffects", at = @At(value = "INVOKE", target = "Ljava/util/Map;keySet()Ljava/util/Set;"))
    private Set<MobEffect> dosage$skipVanillaLoop(Map<MobEffect, MobEffectInstance> map) {
        return java.util.Collections.emptySet();
    }

    /**
     * A second dose of Poison hurting in the same tick (or within the 10-tick hurt cooldown) as the first would do
     * nothing in vanilla. The extra doses tick with the cooldown lifted; the entity's own cooldown state is put back
     * afterwards, so melee hits are not affected.
     */
    @Unique
    private static boolean dosage$tickBypassingCooldown(LivingEntity self, MobEffectInstance i, Runnable onUpdate) {
        int invulnerable = self.invulnerableTime;
        float lastHurt = ((LivingEntityAccessor) self).dosage$lastHurt();
        self.invulnerableTime = 0;
        try {
            return i.tick(self, onUpdate);
        } finally {
            self.invulnerableTime = invulnerable;
            ((LivingEntityAccessor) self).dosage$setLastHurt(lastHurt);
        }
    }

    /** Particle colour and ambience from every dose, not just the strongest of each effect. */
    @Redirect(method = "updateInvisibilityStatus", at = @At(value = "INVOKE", target = "Ljava/util/Map;values()Ljava/util/Collection;"))
    private Collection<MobEffectInstance> dosage$particleDoses(Map<MobEffect, MobEffectInstance> map) {
        return dosage$doses().instances();
    }

    /* ---------------------------------------------------------------- saving */

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void dosage$save(CompoundTag tag, CallbackInfo ci) {
        dosage$doses().save(tag); // vanilla already wrote the strongest doses as ActiveEffects
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void dosage$load(CompoundTag tag, CallbackInfo ci) {
        List<Dose> legacy = dosage$doses().load(tag);
        if (!legacy.isEmpty() && dosage$server()) {
            // Effects Overhaul keyed each instance's modifiers by the instance UUID; swap them for Dosage's
            LivingEntity self = dosage$self();
            for (Dose d : legacy) {
                for (Map.Entry<net.minecraft.world.entity.ai.attributes.Attribute, AttributeModifier> e
                        : d.effect().getAttributeModifiers().entrySet()) {
                    AttributeInstance a = self.getAttributes().getInstance(e.getKey());
                    if (a != null) {
                        a.removeModifier(d.id());
                        a.removeModifier(DoseContext.modifierId(d, e.getValue().getId()));
                    }
                }
                DoseContext.run(d, () -> d.effect().addAttributeModifiers(self, self.getAttributes(), d.instance().getAmplifier()));
            }
        }
        effectsDirty = true;
    }

    /* ---------------------------------------------------------------- client side */

    @Override
    public void dosage$receive(Dose dose) {
        Doses doses = dosage$doses();
        Dose known = doses.byId(dose.id());
        if (known != null) doses.replace(known, dose.instance());
        else doses.add(dose);
        effectsDirty = true;
    }

    @Override
    public void dosage$forget(UUID doseId) {
        Dose known = dosage$doses().byId(doseId);
        if (known != null) dosage$doses().remove(known);
        effectsDirty = true;
    }

    @Override
    public void dosage$receiveAll(Iterable<Dose> all) {
        Doses doses = dosage$doses();
        doses.clear();
        for (Dose d : all) doses.add(d);
        effectsDirty = true;
    }

    /* ---------------------------------------------------------------- sync */

    @Unique
    private void dosage$send(Dose dose) {
        dosage$broadcast(DosePackets.dose(dosage$self(), dose));
    }

    @Unique
    private void dosage$sendRemoved(Dose dose) {
        dosage$broadcast(DosePackets.removed(dosage$self(), dose.id()));
    }

    /** To every player tracking the entity, and the entity itself if it is a player. */
    @Unique
    private void dosage$broadcast(Packet<?> packet) {
        if (dosage$self().level() instanceof ServerLevel level) level.getChunkSource().broadcastAndSend(dosage$self(), packet);
    }
}
