package dev.utherhel.effectsoverhaul.effect;

import com.google.common.collect.ImmutableList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.ConcurrentModificationException;
import java.util.function.Consumer;

/**
 * Server-side authoritative store of all {@link ParallelEffectInstance}s on a single
 * {@link LivingEntity}. Replaces the vanilla {@code Map<MobEffect, MobEffectInstance>}
 * with a list that allows multiple instances of the same effect to coexist.
 */
public class ParallelEffectsHolder {
    private final List<ParallelEffectInstance> instances = new ArrayList<>();
    private final Map<UUID, ParallelEffectInstance> byId = new HashMap<>();

    /** Lazily-rebuilt mirror that the vanilla {@code activeEffects} map points at. */
    private final Map<MobEffect, MobEffectInstance> vanillaView = new HashMap<>();
    private boolean vanillaViewDirty = true;

    public Collection<ParallelEffectInstance> getInstances() {
        return Collections.unmodifiableList(this.instances);
    }

    public boolean isEmpty() {
        return this.instances.isEmpty();
    }

    @Nullable
    public ParallelEffectInstance getById(UUID id) {
        return this.byId.get(id);
    }

    /** Returns any instance of the given effect, or {@code null}. */
    @Nullable
    public ParallelEffectInstance getAny(MobEffect effect) {
        for (ParallelEffectInstance instance : this.instances) {
            if (instance.getEffect() == effect) {
                return instance;
            }
        }
        return null;
    }

    /** Returns the instance of the given effect with the highest amplifier, or {@code null}. */
    @Nullable
    public ParallelEffectInstance getStrongest(MobEffect effect) {
        ParallelEffectInstance best = null;
        for (ParallelEffectInstance instance : this.instances) {
            if (instance.getEffect() == effect && (best == null || instance.getAmplifier() > best.getAmplifier())) {
                best = instance;
            }
        }
        return best;
    }

    public List<ParallelEffectInstance> getAllOf(MobEffect effect) {
        ImmutableList.Builder<ParallelEffectInstance> b = ImmutableList.builder();
        for (ParallelEffectInstance instance : this.instances) {
            if (instance.getEffect() == effect) {
                b.add(instance);
            }
        }
        return b.build();
    }

    public boolean hasEffect(MobEffect effect) {
        return getAny(effect) != null;
    }

    /**
     * Adds a brand-new parallel effect instance. Always succeeds (no merging with existing
     * instances) — this is the whole point of the parallel system.
     *
     * <p>The incoming instance's {@code tickAge} is set to {@code peers % interval} where
     * {@code interval} is the effect's natural tick period (derived from
     * {@code isDurationEffectTick}). This gives perfectly even spacing:
     * <ul>
     *   <li>Poison I (interval 25): stack 1 fires at tick 0, stack 2 at tick 1, ..., stack 25 at tick 24.</li>
     *   <li>Stack 26 wraps back to tick 0 (doubles up with stack 1).</li>
     * </ul>
     * Existing instances are never moved.
     */
    /**
     * Adds a brand-new parallel effect instance. The incoming instance gets a tick offset
     * based on how many peers already exist, without touching existing instances' offsets.
     * This ensures that whether effects are added all at once (command) or one per tick
     * (gameplay), each instance gets a unique slot in the interval.
     */
    public void add(ParallelEffectInstance instance) {
        int interval = instance.getTickInterval();
        if (interval > 1) {
            int peers = 0;
            for (ParallelEffectInstance existing : this.instances) {
                if (existing.getEffect() == instance.getEffect()
                        && existing.getAmplifier() == instance.getAmplifier()) {
                    peers++;
                }
            }
            instance.setTickOffset(peers % interval);
        }
        addRaw(instance);
    }

    /** Adds an instance verbatim, without recomputing its {@code tickAge}. Use this when
     *  the instance comes from an authoritative source (the server, or persistent NBT). */
    public void addRaw(ParallelEffectInstance instance) {
        this.instances.add(instance);
        this.byId.put(instance.getId(), instance);
        this.vanillaViewDirty = true;
    }

    /**
     * Reassigns {@code tickOffset} for all instances sharing {@code (effect, amplifier)}
     * so they are evenly distributed across the base interval. For N instances with
     * interval I, instance {@code i} gets offset {@code i * I / N}.
     * Also sets each instance's {@code tickAge} to its offset so the first fire happens
     * immediately at the correct phase — critical when all instances are added in the
     * same game tick (e.g. via command).
     */
    private void redistributeOffsets(MobEffect effect, int amplifier) {
        List<ParallelEffectInstance> group = new ArrayList<>();
        for (ParallelEffectInstance existing : this.instances) {
            if (existing.getEffect() == effect && existing.getAmplifier() == amplifier) {
                group.add(existing);
            }
        }
        int n = group.size();
        if (n <= 1) return;
        int interval = group.get(0).getTickInterval();
        if (interval <= 1) return;

        for (int i = 0; i < n; i++) {
            int offset = (i * interval) / n;
            group.get(i).setTickOffset(offset);
            // tickAge stays as-is: when all added in same tick (tickAge=0 for all),
            // offset=0 fires on tick 0, offset=1 fires on tick 1, etc.
            // When added across different ticks, tickAge already differs naturally.
        }

        com.mojang.logging.LogUtils.getLogger().info(
                "[EO-REDIST] effect={} n={} interval={} offsets[0]={} offsets[last]={}",
                effect.getDescriptionId(), n, interval,
                group.get(0).getTickOffset(), group.get(n - 1).getTickOffset());
    }

    /**
     * Empirically scans up to two full intervals to find the period of
     * {@code MobEffect.isDurationEffectTick} for the given amplifier. Returns 0 if the
     * effect never fires (i.e. its {@code isDurationEffectTick} always returns false).
     */
    private static int computeTickInterval(MobEffect effect, int amplifier) {
        int firstHit = -1;
        for (int t = 0; t < 256; t++) {
            if (effect.isDurationEffectTick(t, amplifier)) {
                if (firstHit < 0) {
                    firstHit = t;
                } else {
                    return t - firstHit;
                }
            }
        }
        return 0;
    }

    @Nullable
    public ParallelEffectInstance removeById(UUID id) {
        ParallelEffectInstance removed = this.byId.remove(id);
        if (removed != null) {
            this.instances.remove(removed);
            this.vanillaViewDirty = true;
        }
        return removed;
    }

    public List<ParallelEffectInstance> removeAllOf(MobEffect effect) {
        List<ParallelEffectInstance> removed = new ArrayList<>();
        Iterator<ParallelEffectInstance> it = this.instances.iterator();
        while (it.hasNext()) {
            ParallelEffectInstance instance = it.next();
            if (instance.getEffect() == effect) {
                it.remove();
                this.byId.remove(instance.getId());
                removed.add(instance);
            }
        }
        if (!removed.isEmpty()) {
            this.vanillaViewDirty = true;
        }
        return removed;
    }

    public List<ParallelEffectInstance> removeAll() {
        List<ParallelEffectInstance> snapshot = new ArrayList<>(this.instances);
        this.instances.clear();
        this.byId.clear();
        if (!snapshot.isEmpty()) {
            this.vanillaViewDirty = true;
        }
        return snapshot;
    }

    /**
     * Iterates instances and removes those that expired. The {@code onExpired} callback
     * is invoked for each expired instance <strong>before</strong> it is removed from the holder,
     * so callers can still strip per-instance attribute modifiers.
     */
    public void tickAll(LivingEntity living, Consumer<ParallelEffectInstance> onExpired) {
        try {
            // Snapshot to avoid CME when callbacks mutate the holder indirectly.
            List<ParallelEffectInstance> snapshot = new ArrayList<>(this.instances);
            for (ParallelEffectInstance instance : snapshot) {
                if (!instance.tick(living)) {
                    if (!living.level().isClientSide) {
                        onExpired.accept(instance);
                        this.instances.remove(instance);
                        this.byId.remove(instance.getId());
                        this.vanillaViewDirty = true;
                    }
                }
            }
        } catch (ConcurrentModificationException ignored) {
            // mirrors vanilla behavior
        }
    }

    /** Returns a vanilla-shaped view of the active effects. The strongest instance per
     *  effect type wins, just to keep legacy systems (advancement triggers, etc.) sane. */
    public Map<MobEffect, MobEffectInstance> asVanillaView() {
        if (this.vanillaViewDirty) {
            this.vanillaView.clear();
            for (ParallelEffectInstance instance : this.instances) {
                ParallelEffectInstance current = this.vanillaView.containsKey(instance.getEffect())
                        ? this.findInstanceForViewEntry(instance.getEffect()) : null;
                if (current == null || instance.getAmplifier() >= current.getAmplifier()) {
                    this.vanillaView.put(instance.getEffect(), instance.toVanillaView());
                }
            }
            this.vanillaViewDirty = false;
        }
        return this.vanillaView;
    }

    public void markVanillaViewDirty() {
        this.vanillaViewDirty = true;
    }

    @Nullable
    private ParallelEffectInstance findInstanceForViewEntry(MobEffect effect) {
        return getStrongest(effect);
    }

    public CompoundTag save(CompoundTag tag) {
        if (this.instances.isEmpty()) {
            return tag;
        }
        ListTag list = new ListTag();
        for (ParallelEffectInstance instance : this.instances) {
            list.add(instance.save(new CompoundTag()));
        }
        tag.put("ParallelEffects", list);
        return tag;
    }

    public void load(CompoundTag tag) {
        this.instances.clear();
        this.byId.clear();
        this.vanillaViewDirty = true;
        if (!tag.contains("ParallelEffects", 9)) {
            return;
        }
        ListTag list = tag.getList("ParallelEffects", 10);
        for (int i = 0; i < list.size(); i++) {
            ParallelEffectInstance instance = ParallelEffectInstance.load(list.getCompound(i));
            if (instance != null) {
                this.instances.add(instance);
                this.byId.put(instance.getId(), instance);
            }
        }
    }

    /**
     * Adds attribute modifiers for the given effect instance. The modifier UUID is derived
     * from the per-instance UUID so that multiple parallel instances stack additively.
     */
    public static void addAttributeModifiersFor(LivingEntity living, AttributeMap attributes, ParallelEffectInstance instance) {
        for (Map.Entry<Attribute, AttributeModifier> entry : instance.getEffect().getAttributeModifiers().entrySet()) {
            AttributeInstance attr = attributes.getInstance(entry.getKey());
            if (attr == null) {
                continue;
            }
            AttributeModifier template = entry.getValue();
            UUID derived = instance.getId();
            attr.removeModifier(derived);
            attr.addPermanentModifier(new AttributeModifier(
                    derived,
                    instance.getEffect().getDescriptionId() + " " + instance.getAmplifier() + " #" + derived,
                    instance.getEffect().getAttributeModifierValue(instance.getAmplifier(), template),
                    template.getOperation()));
        }
    }

    public static void removeAttributeModifiersFor(LivingEntity living, AttributeMap attributes, ParallelEffectInstance instance) {
        for (Map.Entry<Attribute, AttributeModifier> entry : instance.getEffect().getAttributeModifiers().entrySet()) {
            AttributeInstance attr = attributes.getInstance(entry.getKey());
            if (attr != null) {
                attr.removeModifier(instance.getId());
            }
        }
    }

    /** Combined color of all visible non-ambient instances, used for particle tints. */
    public int computeParticleColor() {
        int red = 0, green = 0, blue = 0, weight = 0;
        for (ParallelEffectInstance instance : this.instances) {
            if (!instance.isVisible()) continue;
            int color = instance.getEffect().getColor();
            int amp = instance.getAmplifier() + 1;
            red   += amp * (color >> 16 & 255);
            green += amp * (color >> 8  & 255);
            blue  += amp * (color       & 255);
            weight += amp;
        }
        if (weight == 0) {
            return 0;
        }
        red   = red   / weight & 255;
        green = green / weight & 255;
        blue  = blue  / weight & 255;
        return red << 16 | green << 8 | blue;
    }

    public boolean areAllAmbient() {
        for (ParallelEffectInstance instance : this.instances) {
            if (instance.isVisible() && !instance.isAmbient()) {
                return false;
            }
        }
        return true;
    }

    /** Mirrors {@code MobEffects.INVISIBILITY} check — invisible if at least one instance is invisibility. */
    public boolean grantsInvisibility() {
        return hasEffect(MobEffects.INVISIBILITY);
    }
}
