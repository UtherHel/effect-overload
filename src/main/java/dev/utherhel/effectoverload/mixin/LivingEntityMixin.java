package dev.utherhel.effectoverload.mixin;

import dev.utherhel.effectoverload.Compat;
import dev.utherhel.effectoverload.EffectOverload;
import dev.utherhel.effectoverload.attribute.EffectOverloadAttributes;
import dev.utherhel.effectoverload.config.EffectOverloadSettings;
import dev.utherhel.effectoverload.dose.Dose;
import dev.utherhel.effectoverload.dose.DoseContext;
import dev.utherhel.effectoverload.dose.DoseHolder;
import dev.utherhel.effectoverload.dose.DoseRules;
import dev.utherhel.effectoverload.dose.DoseView;
import dev.utherhel.effectoverload.dose.Doses;
import dev.utherhel.effectoverload.network.DosePackets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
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
//? if >=1.20.5 {
/*import net.minecraft.core.Holder;
*///?}
//? if >=1.21.6 {
/*import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
*///?}

/**
 * Doses on every living entity. The effect methods are taken over at their head (instead of {@code @Overwrite}, so
 * other mods' injections into them still apply); the {@code onEffectAdded / Updated / Removed} callbacks stay vanilla
 * and run once per dose, inside {@link DoseContext} so every dose keeps its own attribute modifiers.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin implements DoseHolder {
    /** Keyed by the effect up to 1.20.4 and by its holder from 1.20.5; only {@link Doses} writes it. */
    @Shadow @Final private Map<?, MobEffectInstance> activeEffects;
    @Shadow protected boolean effectsDirty;

    @Shadow public abstract boolean canBeAffected(MobEffectInstance instance);
    //? if >=1.17 {
    @Shadow protected abstract void onEffectAdded(MobEffectInstance instance, @Nullable Entity source);
    @Shadow protected abstract void onEffectUpdated(MobEffectInstance instance, boolean reapply, @Nullable Entity source);
    //?} else {
    /*@Shadow protected abstract void onEffectAdded(MobEffectInstance instance);
    @Shadow protected abstract void onEffectUpdated(MobEffectInstance instance, boolean reapply);
    *///?}
    //? if >=1.21.2 {
    /*@Shadow protected abstract void onEffectsRemoved(Collection<MobEffectInstance> instances);
    *///?} else {
    @Shadow protected abstract void onEffectRemoved(MobEffectInstance instance);
    //?}

    @Unique private Doses effectoverload$doses;

    @Override
    public Doses effectoverload$doses() {
        if (effectoverload$doses == null) effectoverload$doses = new Doses(activeEffects);
        return effectoverload$doses;
    }

    @Unique
    private LivingEntity effectoverload$self() {
        return (LivingEntity) (Object) this;
    }

    @Unique
    private boolean effectoverload$server() {
        return !Compat.clientSide(effectoverload$self());
    }

    /** Vanilla's callbacks; up to 1.16 they know no source. */
    @Unique
    private void effectoverload$onAdded(MobEffectInstance instance, @Nullable Entity source) {
        //? if >=1.17 {
        onEffectAdded(instance, source);
        //?} else {
        /*onEffectAdded(instance);
        *///?}
    }

    @Unique
    private void effectoverload$onUpdated(MobEffectInstance instance, boolean reapply, @Nullable Entity source) {
        //? if >=1.17 {
        onEffectUpdated(instance, reapply, source);
        //?} else {
        /*onEffectUpdated(instance, reapply);
        *///?}
    }

    @Unique
    private void effectoverload$onRemoved(MobEffectInstance instance) {
        //? if >=1.21.2 {
        /*onEffectsRemoved(Collections.singletonList(instance));
        *///?} else {
        onEffectRemoved(instance);
        //?}
    }

    /* ---------------------------------------------------------------- reading */

    @Inject(method = "getActiveEffects", at = @At("HEAD"), cancellable = true)
    private void effectoverload$allDoses(CallbackInfoReturnable<Collection<MobEffectInstance>> cir) {
        Collection<MobEffectInstance> all = effectoverload$doses().instances();
        cir.setReturnValue(DoseView.active() ? DoseView.grouped(all) : all);
    }

    // getActiveEffectsMap / hasEffect / getEffect stay vanilla: they read the mirror (strongest dose per effect)

    /* ---------------------------------------------------------------- adding */

    //? if >=1.17 {
    @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
        at = @At("HEAD"), cancellable = true)
    private void effectoverload$addEffect(MobEffectInstance instance, @Nullable Entity source, CallbackInfoReturnable<Boolean> cir) {
    //?} else {
    /*// up to 1.16 vanilla passes no source: its own effects are ambient doses (the API and /effect still add sourced ones)
    @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z", at = @At("HEAD"), cancellable = true)
    private void effectoverload$addEffect(MobEffectInstance instance, CallbackInfoReturnable<Boolean> cir) {
        Entity source = null;
    *///?}
        if (!canBeAffected(instance)) {
            cir.setReturnValue(false);
            return;
        }
        cir.setReturnValue(effectoverload$apply(instance, DoseRules.key(effectoverload$self(), Compat.effect(instance), source), source, false));
    }

    //? if >=1.17 {
    @Inject(method = "forceAddEffect", at = @At("HEAD"), cancellable = true)
    private void effectoverload$forceAddEffect(MobEffectInstance instance, @Nullable Entity source, CallbackInfo ci) {
        ci.cancel();
        if (canBeAffected(instance)) effectoverload$apply(instance, DoseRules.key(effectoverload$self(), Compat.effect(instance), source), source, true);
    }
    //?} else if >=1.16 {
    /*// client-only in 1.16 (the effect packets): absent from the dedicated server
    @Inject(method = "forceAddEffect", at = @At("HEAD"), cancellable = true, require = 0)
    private void effectoverload$forceAddEffect(MobEffectInstance instance, CallbackInfo ci) {
        ci.cancel();
        if (canBeAffected(instance)) effectoverload$apply(instance, null, null, true);
    }
    *///?}

    @Override
    public boolean effectoverload$apply(MobEffectInstance instance, @Nullable UUID key, @Nullable Entity source, boolean force) {
        LivingEntity self = effectoverload$self();
        Doses doses = effectoverload$doses();
        MobEffect effect = Compat.effect(instance);
        Dose dose = doses.find(effect, key);
        if (!force && effectoverload$server()) {
            if (dose == null && EffectOverloadAttributes.rollAvoid(self, effect)) return false;
            instance = effectoverload$scaled(self, instance);
            if (instance == null) return false;
        }
        if (dose == null && doses.count(effect) >= EffectOverloadSettings.of(self).maxDoses(effect)) {
            dose = doses.endingFirst(effect); // a full set: the new dose refreshes the one that ends first
        }
        if (effectoverload$server()) EffectOverload.platform().onAdded(self, dose == null ? null : dose.instance(), instance, source);
        if (dose == null) {
            Dose added = new Dose(UUID.randomUUID(), key, instance);
            doses.add(added);
            MobEffectInstance i = instance;
            DoseContext.run(added, () -> effectoverload$onAdded(i, source));
            effectoverload$send(added);
            if (!force) effectoverload$started(i);
            return true;
        }
        Dose d = dose;
        if (force) {
            doses.replace(d, instance);
            MobEffectInstance i = instance;
            DoseContext.run(d, () -> effectoverload$onUpdated(i, true, source));
        } else if (d.instance().update(instance)) {
            doses.changed();
            DoseContext.run(d, () -> effectoverload$onUpdated(d.instance(), true, source));
        } else {
            effectoverload$started(instance);
            return false;
        }
        effectoverload$send(d);
        if (!force) effectoverload$started(instance);
        return true;
    }

    /** From 1.20.2 vanilla's addEffect ends with the incoming instance's onEffectStarted (Absorption fills up there). */
    @Unique
    private void effectoverload$started(MobEffectInstance instance) {
        //? if >=1.20.2 {
        /*if (effectoverload$server()) instance.onEffectStarted(effectoverload$self());
        *///?}
    }

    /** The duration attributes; null when they drop the dose. */
    @Unique
    @Nullable
    private static MobEffectInstance effectoverload$scaled(LivingEntity self, MobEffectInstance instance) {
        MobEffect effect = Compat.effect(instance);
        if (Compat.infinite(instance) || effect.isInstantenous()) return instance;
        double m = EffectOverloadAttributes.durationMultiplier(self, effect);
        if (m <= 0.0D) return null;
        if (Math.abs(m - 1.0D) < 1.0E-6D) return instance;
        return Compat.withDuration(instance, (int) Math.max(1L, Math.round(instance.getDuration() * m)));
    }

    /* ---------------------------------------------------------------- removing */

    @Inject(method = "removeEffectNoUpdate", at = @At("HEAD"), cancellable = true)
    //? if >=1.20.5 {
    /*private void effectoverload$removeEffectNoUpdate(@Nullable Holder<MobEffect> effect, CallbackInfoReturnable<MobEffectInstance> cir) {
        cir.setReturnValue(effectoverload$removeNoUpdate(effect == null ? null : effect.value()));
    }
    *///?} else {
    private void effectoverload$removeEffectNoUpdate(@Nullable MobEffect effect, CallbackInfoReturnable<MobEffectInstance> cir) {
        cir.setReturnValue(effectoverload$removeNoUpdate(effect));
    }
    //?}

    @Unique
    @Nullable
    private MobEffectInstance effectoverload$removeNoUpdate(@Nullable MobEffect effect) {
        MobEffectInstance strongest = effect == null ? null : activeEffects.get(Compat.ref(effect));
        for (Dose d : effectoverload$doses().removeIf(d -> d.effect() == effect)) effectoverload$sendRemoved(d);
        return strongest;
    }

    @Inject(method = "removeEffect", at = @At("HEAD"), cancellable = true)
    //? if >=1.20.5 {
    /*private void effectoverload$removeEffect(Holder<MobEffect> effect, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(effectoverload$remove(effect.value()));
    }
    *///?} else {
    private void effectoverload$removeEffect(MobEffect effect, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(effectoverload$remove(effect));
    }
    //?}

    @Unique
    private boolean effectoverload$remove(MobEffect effect) {
        if (effectoverload$server() && !EffectOverload.platform().mayRemove(effectoverload$self(), effect)) return false;
        List<Dose> removed = effectoverload$doses().removeIf(d -> d.effect() == effect);
        for (Dose d : removed) {
            DoseContext.run(d, () -> effectoverload$onRemoved(d.instance()));
            effectoverload$sendRemoved(d);
        }
        return !removed.isEmpty();
    }

    @Inject(method = "removeAllEffects", at = @At("HEAD"), cancellable = true)
    private void effectoverload$removeAllEffects(CallbackInfoReturnable<Boolean> cir) {
        if (!effectoverload$server()) {
            cir.setReturnValue(false);
            return;
        }
        boolean any = !effectoverload$doses().isEmpty();
        effectoverload$removeIf(i -> true);
        cir.setReturnValue(any);
    }

    @Override
    public boolean effectoverload$removeIf(Predicate<MobEffectInstance> filter) {
        LivingEntity self = effectoverload$self();
        return effectoverload$removeMatching(i -> filter.test(i) && EffectOverload.platform().mayRemove(self, i));
    }

    @Override
    public boolean effectoverload$removeMatching(Predicate<MobEffectInstance> filter) {
        List<Dose> removed = effectoverload$doses().removeIf(d -> filter.test(d.instance()));
        for (Dose d : removed) {
            DoseContext.run(d, () -> effectoverload$onRemoved(d.instance()));
            effectoverload$sendRemoved(d);
        }
        return !removed.isEmpty();
    }

    /* ---------------------------------------------------------------- ticking */

    @Inject(method = "tickEffects", at = @At("HEAD"))
    private void effectoverload$tickDoses(CallbackInfo ci) {
        LivingEntity self = effectoverload$self();
        boolean server = effectoverload$server();
        Doses doses = effectoverload$doses();
        if (!doses.isEmpty()) {
            EffectOverloadSettings settings = server ? EffectOverloadSettings.of(self) : null;
            Set<MobEffect> ticked = new HashSet<>();
            boolean changed = false;
            for (Dose d : new ArrayList<>(doses.all())) {
                MobEffectInstance i = d.instance();
                int amplifier = i.getAmplifier();
                Runnable onUpdate = () -> DoseContext.run(d, () -> effectoverload$onUpdated(i, true, null));
                boolean alive = settings != null && settings.bypassHurtCooldown(d.effect()) && !ticked.add(d.effect())
                    ? effectoverload$tickBypassingCooldown(self, i, onUpdate)
                    : Compat.tick(i, self, onUpdate);
                changed |= i.getAmplifier() != amplifier;
                if (!alive) {
                    if (!server) continue; // the server's remove packet ends it
                    EffectOverload.platform().onExpired(self, i);
                    doses.remove(d);
                    DoseContext.run(d, () -> effectoverload$onRemoved(i));
                    effectoverload$sendRemoved(d);
                } else if (i.getDuration() % 600 == 0) {
                    DoseContext.run(d, () -> effectoverload$onUpdated(i, false, null));
                    effectoverload$send(d);
                }
            }
            if (changed) doses.changed();
        }
    }

    /** Vanilla's own effect loop sees no effects; the rest of tickEffects (invisibility, particles) runs as usual. */
    @Redirect(method = "tickEffects", at = @At(value = "INVOKE", target = "Ljava/util/Map;keySet()Ljava/util/Set;"))
    private Set<?> effectoverload$skipVanillaLoop(Map<?, MobEffectInstance> map) {
        return Collections.emptySet();
    }

    //? if >=1.21.5 {
    /*// from 1.21.5 the client ticks its effects in a second loop; the doses tick above
    @Redirect(method = "tickEffects", at = @At(value = "INVOKE", target = "Ljava/util/Map;values()Ljava/util/Collection;"))
    private Collection<MobEffectInstance> effectoverload$skipVanillaClientLoop(Map<?, MobEffectInstance> map) {
        return Collections.emptyList();
    }
    *///?}

    /**
     * A second dose of Poison hurting in the same tick (or within the 10-tick hurt cooldown) as the first would do
     * nothing in vanilla. The extra doses tick with the cooldown lifted; the entity's own cooldown state is put back
     * afterwards, so melee hits are not affected.
     */
    @Unique
    private static boolean effectoverload$tickBypassingCooldown(LivingEntity self, MobEffectInstance i, Runnable onUpdate) {
        int invulnerable = Compat.invulnerableTime(self);
        float lastHurt = ((LivingEntityAccessor) self).effectoverload$lastHurt();
        Compat.setInvulnerableTime(self, 0);
        try {
            return Compat.tick(i, self, onUpdate);
        } finally {
            Compat.setInvulnerableTime(self, invulnerable);
            ((LivingEntityAccessor) self).effectoverload$setLastHurt(lastHurt);
        }
    }

    /** Particle colour and ambience from every dose, not just the strongest of each effect. */
    //? if >=1.20.5 {
    /*@Redirect(method = "updateSynchronizedMobEffectParticles", at = @At(value = "INVOKE", target = "Ljava/util/Map;values()Ljava/util/Collection;"))
    *///?} else {
    @Redirect(method = "updateInvisibilityStatus", at = @At(value = "INVOKE", target = "Ljava/util/Map;values()Ljava/util/Collection;"))
    //?}
    private Collection<MobEffectInstance> effectoverload$particleDoses(Map<?, MobEffectInstance> map) {
        return effectoverload$doses().instances();
    }

    /* ---------------------------------------------------------------- saving */

    // vanilla already wrote the strongest doses as its own effect list
    //? if >=1.21.6 {
    /*@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void effectoverload$save(ValueOutput out, CallbackInfo ci) {
        List<CompoundTag> list = effectoverload$doses().save();
        if (!list.isEmpty()) out.store(Doses.TAG, CompoundTag.CODEC.listOf(), list);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void effectoverload$load(ValueInput in, CallbackInfo ci) {
        effectoverload$doses().load(in.read(Doses.TAG, CompoundTag.CODEC.listOf()).orElse(null));
        effectsDirty = true;
    }
    *///?} else {
    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void effectoverload$save(CompoundTag tag, CallbackInfo ci) {
        List<CompoundTag> list = effectoverload$doses().save();
        if (!list.isEmpty()) Compat.putList(tag, Doses.TAG, list);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void effectoverload$load(CompoundTag tag, CallbackInfo ci) {
        effectoverload$doses().load(Compat.list(tag, Doses.TAG));
        effectsDirty = true;
    }
    //?}

    /* ---------------------------------------------------------------- client side */

    @Override
    public void effectoverload$receive(Dose dose) {
        Doses doses = effectoverload$doses();
        Dose known = doses.byId(dose.id());
        if (known != null) doses.replace(known, dose.instance());
        else doses.add(dose);
        effectsDirty = true;
    }

    @Override
    public void effectoverload$forget(UUID doseId) {
        Dose known = effectoverload$doses().byId(doseId);
        if (known != null) effectoverload$doses().remove(known);
        effectsDirty = true;
    }

    @Override
    public void effectoverload$receiveAll(Iterable<Dose> all) {
        Doses doses = effectoverload$doses();
        doses.clear();
        for (Dose d : all) doses.add(d);
        effectsDirty = true;
    }

    /* ---------------------------------------------------------------- sync */

    @Unique
    private void effectoverload$send(Dose dose) {
        Compat.broadcast(effectoverload$self(), DosePackets.dose(effectoverload$self(), dose));
    }

    @Unique
    private void effectoverload$sendRemoved(Dose dose) {
        Compat.broadcast(effectoverload$self(), DosePackets.removed(effectoverload$self(), dose.id()));
    }
}
