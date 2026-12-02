package dev.utherhel.effectoverload.mixin;

import dev.utherhel.effectoverload.Compat;
import dev.utherhel.effectoverload.EffectOverload;
import dev.utherhel.effectoverload.attribute.EffectOverloadAttributes;
import dev.utherhel.effectoverload.config.EffectOverloadSettings;
import dev.utherhel.effectoverload.stack.EffectStack;
import dev.utherhel.effectoverload.stack.StackContext;
import dev.utherhel.effectoverload.stack.StackHolder;
import dev.utherhel.effectoverload.stack.StackRules;
import dev.utherhel.effectoverload.stack.StackView;
import dev.utherhel.effectoverload.stack.EffectStacks;
import dev.utherhel.effectoverload.network.StackPackets;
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
//? if neoforge {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
*///?}
//? if >=1.20.5 {
/*import net.minecraft.core.Holder;
*///?}
//? if >=1.21.6 {
/*import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
*///?}

/**
 * Effect stacks on every living entity. {@code getActiveEffects}, {@code addEffect}, {@code forceAddEffect},
 * {@code removeEffectNoUpdate}, {@code removeEffect} and {@code removeAllEffects} are taken over by a cancelling
 * {@code @Inject} at their HEAD: in effect an {@code @Overwrite}. Vanilla's body (and every other mod's injection into
 * it: {@code @Redirect}, {@code @ModifyArg}, injections at a later point, {@code @Inject} at TAIL / RETURN) never runs.
 * What still runs is any other {@code @Inject} at the HEAD of these methods that sits before ours: the mixin's priority
 * (1100, above the default 1000) applies it after the default-priority mixins, so their HEAD callbacks (which may
 * also cancel) come first. Mods that need to see or veto an effect should use the loader's events, which fire per
 * stack, or {@code onEffectAdded / Updated / Removed}: those callbacks stay vanilla and run once per stack, inside
 * {@link StackContext} so every stack keeps its own attribute modifiers.
 */
@Mixin(value = LivingEntity.class, priority = 1100)
public abstract class LivingEntityMixin implements StackHolder {
    /** Keyed by the effect up to 1.20.4 and by its holder from 1.20.5; only {@link EffectStacks} writes it. */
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

    @Unique private EffectStacks effectoverload$stacks;

    @Override
    public EffectStacks effectoverload$stacks() {
        if (effectoverload$stacks == null) effectoverload$stacks = new EffectStacks(activeEffects);
        return effectoverload$stacks;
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
    private void effectoverload$allStacks(CallbackInfoReturnable<Collection<MobEffectInstance>> cir) {
        Collection<MobEffectInstance> all = effectoverload$stacks().instances();
        cir.setReturnValue(StackView.active() ? StackView.grouped(all) : all);
    }

    // getActiveEffectsMap / hasEffect / getEffect stay vanilla: they read the mirror (strongest stack per effect)

    /* ---------------------------------------------------------------- adding */

    //? if >=1.17 {
    @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
        at = @At("HEAD"), cancellable = true)
    private void effectoverload$addEffect(MobEffectInstance instance, @Nullable Entity source, CallbackInfoReturnable<Boolean> cir) {
    //?} else {
    /*// up to 1.16 vanilla passes no source: its own effects are ambient stacks (the API and /effect still add sourced ones)
    @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z", at = @At("HEAD"), cancellable = true)
    private void effectoverload$addEffect(MobEffectInstance instance, CallbackInfoReturnable<Boolean> cir) {
        Entity source = null;
    *///?}
        if (!canBeAffected(instance)) {
            cir.setReturnValue(false);
            return;
        }
        UUID key = StackRules.key(effectoverload$self(), Compat.effect(instance), source);
        cir.setReturnValue(effectoverload$apply(instance, key, StackRules.stackOwner(source, key), source, false));
    }

    //? if >=1.17 {
    // stack_same_source is not applied here, not even on the server: the key is always the owner's (StackRules.ownerKey)
    @Inject(method = "forceAddEffect", at = @At("HEAD"), cancellable = true)
    private void effectoverload$forceAddEffect(MobEffectInstance instance, @Nullable Entity source, CallbackInfo ci) {
        ci.cancel();
        if (!canBeAffected(instance)) return;
        UUID key = StackRules.ownerKey(effectoverload$self(), Compat.effect(instance), source);
        effectoverload$apply(instance, key, StackRules.stackOwner(source, key), source, true);
    }
    //?} else if >=1.16 {
    /*// client-only in 1.16 (the effect packets): absent from the dedicated server
    @Inject(method = "forceAddEffect", at = @At("HEAD"), cancellable = true, require = 0)
    private void effectoverload$forceAddEffect(MobEffectInstance instance, CallbackInfo ci) {
        ci.cancel();
        if (canBeAffected(instance)) effectoverload$apply(instance, null, null, null, true);
    }
    *///?}

    @Override
    public boolean effectoverload$apply(MobEffectInstance instance, @Nullable UUID key, @Nullable UUID owner, @Nullable Entity source,
                                        boolean force) {
        LivingEntity self = effectoverload$self();
        EffectStacks stacks = effectoverload$stacks();
        MobEffect effect = Compat.effect(instance);
        EffectStack stack = stacks.find(effect, key);
        if (!force && effectoverload$server()) {
            if (stack == null && EffectOverloadAttributes.rollAvoid(self, effect)) return false;
            instance = effectoverload$scaled(self, instance);
            if (instance == null) return false;
        }
        if (stack == null && stacks.count(effect) >= EffectOverloadSettings.of(self).maxStacks(effect)) {
            stack = stacks.endingFirst(effect); // a full set: the new stack refreshes the one that ends first
        }
        // vanilla's forceAddEffect (the client's effect packets) posts no Added event on Forge / NeoForge either
        if (!force && effectoverload$server()) EffectOverload.platform().onAdded(self, stack == null ? null : stack.instance(), instance, source);
        if (stack == null) {
            EffectStack added = new EffectStack(UUID.randomUUID(), key, owner, instance);
            stacks.add(added);
            MobEffectInstance i = instance;
            StackContext.run(added, () -> effectoverload$onAdded(i, source));
            effectoverload$send(added);
            if (!force) effectoverload$started(i);
            return true;
        }
        EffectStack d = stack;
        if (force) {
            stacks.replace(d, instance);
            MobEffectInstance i = instance;
            StackContext.run(d, () -> effectoverload$onUpdated(i, true, source));
        } else if (d.instance().update(instance)) {
            stacks.changed();
            StackContext.run(d, () -> effectoverload$onUpdated(d.instance(), true, source));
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

    /** The duration attributes; null when they drop the stack. */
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
        for (EffectStack d : effectoverload$stacks().removeIf(d -> d.effect() == effect)) effectoverload$sendRemoved(d);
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
        List<EffectStack> removed = effectoverload$stacks().removeIf(d -> d.effect() == effect);
        for (EffectStack d : removed) {
            StackContext.run(d, () -> effectoverload$onRemoved(d.instance()));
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
        boolean any = !effectoverload$stacks().isEmpty();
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
        List<EffectStack> removed = effectoverload$stacks().removeIf(d -> filter.test(d.instance()));
        for (EffectStack d : removed) {
            StackContext.run(d, () -> effectoverload$onRemoved(d.instance()));
            effectoverload$sendRemoved(d);
        }
        return !removed.isEmpty();
    }

    /* ---------------------------------------------------------------- ticking */

    @Inject(method = "tickEffects", at = @At("HEAD"))
    private void effectoverload$tickStacks(CallbackInfo ci) {
        LivingEntity self = effectoverload$self();
        boolean server = effectoverload$server();
        EffectStacks stacks = effectoverload$stacks();
        if (!stacks.isEmpty()) {
            EffectOverloadSettings settings = server ? EffectOverloadSettings.of(self) : null;
            Set<MobEffect> ticked = null; // effects that already ticked a stack with the cooldown on; only for bypassing ones
            boolean changed = false;
            for (EffectStack d : new ArrayList<>(stacks.all())) {
                MobEffectInstance i = d.instance();
                int amplifier = i.getAmplifier();
                Runnable onUpdate = () -> StackContext.run(d, () -> effectoverload$onUpdated(i, true, null));
                boolean bypass = false;
                if (settings != null && settings.bypassHurtCooldown(d.effect())) {
                    if (ticked == null) ticked = new HashSet<>();
                    bypass = !ticked.add(d.effect());
                }
                boolean alive = bypass ? effectoverload$tickBypassingCooldown(self, i, onUpdate) : Compat.tick(i, self, onUpdate);
                changed |= i.getAmplifier() != amplifier;
                if (!alive) {
                    if (!server) continue; // the server's remove packet ends it
                    EffectOverload.platform().onExpired(self, i);
                    stacks.remove(d);
                    StackContext.run(d, () -> effectoverload$onRemoved(i));
                    effectoverload$sendRemoved(d);
                } else if (i.getDuration() % 600 == 0) {
                    StackContext.run(d, () -> effectoverload$onUpdated(i, false, null));
                    effectoverload$send(d);
                }
            }
            if (changed) stacks.changed();
        }
    }

    /*
     * The map calls below: NeoForge ships MixinExtras in every version built here (20.4 - 26.x), so there they are
     * @WrapOperation, which chains with other mods' wrappers of the same call. Fabric (the mod accepts Fabric Loader
     * 0.12+, MixinExtras comes with 0.15+) and Forge (no MixinExtras guaranteed) keep @Redirect, limited by ordinal to
     * the one call vanilla and the loaders make there (checked against the patched sources of Forge 1.20.6 - 26.3 and
     * NeoForge 20.4 - 26.3). The particle redirect has no ordinal: from 1.20.5 vanilla reads values() twice there
     * (ambience and colours), and both are meant to see every stack.
     */

    /** Vanilla's own effect loop sees no effects; the rest of tickEffects (invisibility, particles) runs as usual. */
    //? if neoforge {
    /*@WrapOperation(method = "tickEffects", at = @At(value = "INVOKE", target = "Ljava/util/Map;keySet()Ljava/util/Set;"))
    private Set<?> effectoverload$skipVanillaLoop(Map<?, MobEffectInstance> map, Operation<Set<?>> original) {
        return Collections.emptySet();
    }
    *///?} else {
    @Redirect(method = "tickEffects", at = @At(value = "INVOKE", target = "Ljava/util/Map;keySet()Ljava/util/Set;", ordinal = 0))
    private Set<?> effectoverload$skipVanillaLoop(Map<?, MobEffectInstance> map) {
        return Collections.emptySet();
    }
    //?}

    // from 1.21.5 the client ticks its effects in a second loop; the stacks tick above
    //? if >=1.21.5 && neoforge {
    /*@WrapOperation(method = "tickEffects", at = @At(value = "INVOKE", target = "Ljava/util/Map;values()Ljava/util/Collection;"))
    private Collection<MobEffectInstance> effectoverload$skipVanillaClientLoop(Map<?, MobEffectInstance> map,
                                                                               Operation<Collection<MobEffectInstance>> original) {
        return Collections.emptyList();
    }
    *///?}
    //? if >=1.21.5 && !neoforge {
    /*@Redirect(method = "tickEffects", at = @At(value = "INVOKE", target = "Ljava/util/Map;values()Ljava/util/Collection;", ordinal = 0))
    private Collection<MobEffectInstance> effectoverload$skipVanillaClientLoop(Map<?, MobEffectInstance> map) {
        return Collections.emptyList();
    }
    *///?}

    /**
     * A second stack of Poison hurting in the same tick (or within the 10-tick hurt cooldown) as the first would do
     * nothing in vanilla. The extra stacks tick with the cooldown lifted; the entity's own cooldown state is put back
     * afterwards, so melee hits are not affected. The last damage source and the last attacker are not put back: the
     * effect damage has no attacker (vanilla's magic / wither sources), so the attacker fields do not change, and the
     * damage the extra stack did is the entity's real last damage (its death message when it kills).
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

    /** Particle colour and ambience from every stack, not just the strongest of each effect. */
    //? if neoforge && >=1.20.5 {
    /*@WrapOperation(method = "updateSynchronizedMobEffectParticles", at = @At(value = "INVOKE", target = "Ljava/util/Map;values()Ljava/util/Collection;"))
    *///?}
    //? if neoforge && <1.20.5 {
    /*@WrapOperation(method = "updateInvisibilityStatus", at = @At(value = "INVOKE", target = "Ljava/util/Map;values()Ljava/util/Collection;"))
    *///?}
    //? if neoforge {
    /*private Collection<MobEffectInstance> effectoverload$particleStacks(Map<?, MobEffectInstance> map,
                                                                        Operation<Collection<MobEffectInstance>> original) {
        return effectoverload$stacks().instances();
    }
    *///?}
    //? if !neoforge && >=1.20.5 {
    /*@Redirect(method = "updateSynchronizedMobEffectParticles", at = @At(value = "INVOKE", target = "Ljava/util/Map;values()Ljava/util/Collection;"))
    *///?}
    //? if !neoforge && <1.20.5 {
    @Redirect(method = "updateInvisibilityStatus", at = @At(value = "INVOKE", target = "Ljava/util/Map;values()Ljava/util/Collection;"))
    //?}
    //? if !neoforge {
    private Collection<MobEffectInstance> effectoverload$particleStacks(Map<?, MobEffectInstance> map) {
        return effectoverload$stacks().instances();
    }
    //?}

    /* ---------------------------------------------------------------- saving */

    // vanilla already wrote the strongest stacks as its own effect list
    //? if >=1.21.6 {
    /*@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void effectoverload$save(ValueOutput out, CallbackInfo ci) {
        List<CompoundTag> list = effectoverload$stacks().save();
        if (!list.isEmpty()) out.store(EffectStacks.TAG, CompoundTag.CODEC.listOf(), list);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void effectoverload$load(ValueInput in, CallbackInfo ci) {
        effectoverload$dropModifiers(effectoverload$stacks().load(in.read(EffectStacks.TAG, CompoundTag.CODEC.listOf()).orElse(null)));
        effectsDirty = true;
    }
    *///?} else {
    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void effectoverload$save(CompoundTag tag, CallbackInfo ci) {
        List<CompoundTag> list = effectoverload$stacks().save();
        if (!list.isEmpty()) Compat.putList(tag, EffectStacks.TAG, list);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void effectoverload$load(CompoundTag tag, CallbackInfo ci) {
        effectoverload$dropModifiers(effectoverload$stacks().load(Compat.list(tag, EffectStacks.TAG)));
        effectsDirty = true;
    }
    //?}

    /**
     * The duplicate stacks {@link EffectStacks#load} dropped: their attribute modifiers (saved with the entity's
     * attributes, read before the effects) go, each under its own stack's ids. Only the modifiers: the stack never
     * became active in this session, so no removal callback or event runs for it.
     */
    @Unique
    private void effectoverload$dropModifiers(List<EffectStack> dropped) {
        LivingEntity self = effectoverload$self();
        for (EffectStack d : dropped) {
            MobEffectInstance i = d.instance();
            //? if >=1.20.2 {
            /*StackContext.run(d, () -> Compat.effect(i).removeAttributeModifiers(self.getAttributes()));
            *///?} else {
            StackContext.run(d, () -> Compat.effect(i).removeAttributeModifiers(self, self.getAttributes(), i.getAmplifier()));
            //?}
        }
    }

    /* ---------------------------------------------------------------- client side */

    @Override
    public void effectoverload$receive(EffectStack stack) {
        EffectStacks stacks = effectoverload$stacks();
        EffectStack known = stacks.byId(stack.id());
        if (known != null) stacks.replace(known, stack.instance());
        else stacks.add(stack);
        effectsDirty = true;
    }

    @Override
    public void effectoverload$forget(UUID stackId) {
        EffectStack known = effectoverload$stacks().byId(stackId);
        if (known != null) effectoverload$stacks().remove(known);
        effectsDirty = true;
    }

    @Override
    public void effectoverload$receiveAll(Iterable<EffectStack> all) {
        EffectStacks stacks = effectoverload$stacks();
        stacks.clear();
        for (EffectStack d : all) stacks.add(d);
        effectsDirty = true;
    }

    /* ---------------------------------------------------------------- sync */

    @Unique
    private void effectoverload$send(EffectStack stack) {
        Compat.broadcast(effectoverload$self(), StackPackets.stack(effectoverload$self(), stack));
    }

    @Unique
    private void effectoverload$sendRemoved(EffectStack stack) {
        Compat.broadcast(effectoverload$self(), StackPackets.removed(effectoverload$self(), stack.id()));
    }
}
