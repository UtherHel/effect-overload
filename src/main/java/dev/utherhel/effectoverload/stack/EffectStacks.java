package dev.utherhel.effectoverload.stack;

import java.nio.charset.StandardCharsets;
import java.util.AbstractCollection;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;
import dev.utherhel.effectoverload.Compat;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import org.jetbrains.annotations.Nullable;

/**
 * Every stack on one living entity, in the order they were added. The entity's vanilla {@code activeEffects} map is
 * kept as a mirror holding the strongest stack of each effect, so vanilla and other mods that read that map (or call
 * {@code getEffect}, {@code hasEffect}, {@code getActiveEffectsMap}) see sensible values, and vanilla's own save code
 * writes the strongest stacks as plain {@code ActiveEffects} (a world stays readable without the mod).
 *
 * <p>One stack per (effect, key): the key is {@link EffectStack#source()}, null for the ambient stack. Which key an
 * application gets is decided by {@link StackRules#key} (and {@code stack_same_source}) or given explicitly by the API
 * and the command; {@link EffectStack#owner()} is only who applied a stack.
 */
public final class EffectStacks {
    public static final String TAG = "effect_overload:stacks";

    private final List<EffectStack> stacks = new ArrayList<>();
    /** Keyed by whatever {@code MobEffectInstance.getEffect()} returns in this version (the effect, or its holder). */
    @SuppressWarnings("rawtypes")
    private final Map mirror;
    /**
     * What {@code getActiveEffects()} returns: a live view of every stack's instance. Like vanilla's
     * {@code activeEffects.values()} it supports removal through its iterator (without callbacks, as in vanilla).
     */
    private final Collection<MobEffectInstance> instances = new AbstractCollection<MobEffectInstance>() {
        @Override
        public Iterator<MobEffectInstance> iterator() {
            Iterator<EffectStack> it = stacks.iterator();
            return new Iterator<MobEffectInstance>() {
                @Override
                public boolean hasNext() {
                    return it.hasNext();
                }

                @Override
                public MobEffectInstance next() {
                    return it.next().instance();
                }

                @Override
                public void remove() {
                    it.remove();
                    changed();
                }
            };
        }

        @Override
        public int size() {
            return stacks.size();
        }
    };

    public EffectStacks(Map<?, MobEffectInstance> mirror) {
        this.mirror = mirror;
    }

    /** A snapshot of every stack, in order; it does not change when stacks are added or removed later. */
    public List<EffectStack> all() {
        return Collections.unmodifiableList(new ArrayList<>(stacks));
    }

    /** Every stack's effect instance (the live objects). */
    public Collection<MobEffectInstance> instances() {
        return instances;
    }

    public boolean isEmpty() {
        return stacks.isEmpty();
    }

    public boolean has(MobEffect effect) {
        return mirror.containsKey(Compat.ref(effect));
    }

    public int count(MobEffect effect) {
        int n = 0;
        for (EffectStack d : stacks) if (d.effect() == effect) n++;
        return n;
    }

    public List<EffectStack> of(MobEffect effect) {
        List<EffectStack> out = new ArrayList<>(2);
        for (EffectStack d : stacks) if (d.effect() == effect) out.add(d);
        return out;
    }

    @Nullable
    public EffectStack find(MobEffect effect, @Nullable UUID source) {
        for (EffectStack d : stacks) if (d.effect() == effect && Objects.equals(d.source(), source)) return d;
        return null;
    }

    /**
     * The stack of {@code effect} that {@code owner} applied last (the latest in the order the stacks were added), or
     * null: the stack a {@code stack_same_source} application without a hit refreshes.
     */
    @Nullable
    public EffectStack latestBy(MobEffect effect, UUID owner) {
        for (int n = stacks.size() - 1; n >= 0; n--) {
            EffectStack d = stacks.get(n);
            if (d.effect() == effect && owner.equals(d.owner())) return d;
        }
        return null;
    }

    @Nullable
    public EffectStack byId(UUID id) {
        for (EffectStack d : stacks) if (d.id().equals(id)) return d;
        return null;
    }

    /** The stack of {@code effect} that ends first (infinite ones last): the one a full set of stacks gives way. */
    @Nullable
    public EffectStack endingFirst(MobEffect effect) {
        EffectStack best = null;
        for (EffectStack d : stacks) {
            if (d.effect() != effect) continue;
            if (best == null || endsBefore(d.instance(), best.instance())) best = d;
        }
        return best;
    }

    private static boolean endsBefore(MobEffectInstance a, MobEffectInstance b) {
        if (Compat.infinite(a) != Compat.infinite(b)) return !Compat.infinite(a);
        return a.getDuration() < b.getDuration();
    }

    public void add(EffectStack stack) {
        stacks.add(stack);
        changed();
    }

    public void replace(EffectStack stack, MobEffectInstance with) {
        stack.replace(with);
        changed();
    }

    public boolean remove(EffectStack stack) {
        boolean removed = stacks.remove(stack);
        if (removed) changed();
        return removed;
    }

    public List<EffectStack> removeIf(Predicate<EffectStack> filter) {
        List<EffectStack> removed = new ArrayList<>();
        stacks.removeIf(d -> {
            if (!filter.test(d)) return false;
            removed.add(d);
            return true;
        });
        if (!removed.isEmpty()) changed();
        return removed;
    }

    public void clear() {
        stacks.clear();
        changed();
    }

    /** Rebuilds the mirror; call after a stack changed in place (amplifier, duration). */
    @SuppressWarnings("unchecked")
    public void changed() {
        mirror.clear();
        for (EffectStack d : stacks) {
            MobEffectInstance i = d.instance();
            MobEffectInstance current = (MobEffectInstance) mirror.get(i.getEffect());
            if (current == null || EffectStack.compareStrength(i, current) > 0) mirror.put(i.getEffect(), i);
        }
    }

    /** Every stack as NBT, for {@link #TAG} (vanilla saves the mirror as its own effect list). */
    public List<CompoundTag> save() {
        List<CompoundTag> out = new ArrayList<>(stacks.size());
        for (EffectStack d : stacks) out.add(d.save());
        return out;
    }

    /**
     * Reads the stacks after vanilla filled the mirror from its own effect list. A world saved without Effect Overload
     * ({@code saved} null) keeps its effects: each becomes an ambient stack.
     *
     * <p>With saved stacks the vanilla list is still checked: an effect there that no stack matches (same effect, level
     * and duration) was added or changed outside the mod ({@code /data merge entity}, NBT editors) and becomes the
     * ambient stack of its effect (replacing the saved one). Duplicate stacks (the same id, or the same effect and
     * source) keep only the stronger one; a stack whose id another effect's stack already has gets a new one.
     *
     * @return the stacks with a source dropped as duplicates whose own id is not kept: their attribute modifiers are
     *     still on the entity and should be removed by the caller (inside {@link StackContext#run}); a dropped ambient
     *     stack is not returned, all ambient stacks use vanilla's modifier ids
     */
    @SuppressWarnings("unchecked")
    public List<EffectStack> load(@Nullable List<CompoundTag> saved) {
        List<MobEffectInstance> vanilla = new ArrayList<>((Collection<MobEffectInstance>) mirror.values());
        stacks.clear();
        List<EffectStack> dropped = new ArrayList<>();
        if (saved != null) {
            for (CompoundTag t : saved) {
                EffectStack d = EffectStack.load(t);
                if (d != null) keep(d, dropped);
            }
        }
        for (MobEffectInstance i : vanilla) {
            if (matched(i)) continue;
            MobEffect effect = Compat.effect(i);
            EffectStack ambient = find(effect, null);
            if (ambient != null) ambient.replace(i);
            else stacks.add(new EffectStack(EffectStack.fallbackId(effect, null), null, null, i));
        }
        changed();
        return dropped;
    }

    /** Adds a loaded stack unless a stronger duplicate is already there. */
    private void keep(EffectStack d, List<EffectStack> dropped) {
        for (int n = 0; n < stacks.size(); n++) {
            EffectStack o = stacks.get(n);
            if (o.effect() != d.effect() || !(o.id().equals(d.id()) || Objects.equals(o.source(), d.source()))) continue;
            boolean stronger = EffectStack.compareStrength(d.instance(), o.instance()) > 0;
            EffectStack loser = stronger ? o : d;
            if (stronger) stacks.set(n, d);
            // a shared id shares its modifiers; ambient stacks (no source) all use vanilla's modifier ids, so dropping the
            // losing one would take the kept stack's modifiers off too
            if (loser.source() != null && !loser.id().equals((stronger ? d : o).id())) dropped.add(loser);
            return;
        }
        if (byId(d.id()) != null) {
            d = new EffectStack(UUID.nameUUIDFromBytes(("effect_overload:stack|" + d.id() + "|" + Compat.key(d.effect()))
                .getBytes(StandardCharsets.UTF_8)), d.source(), d.owner(), d.instance());
        }
        stacks.add(d);
    }

    /** Whether a stack holds what vanilla read: the strongest stack it saved for that effect. */
    private boolean matched(MobEffectInstance vanilla) {
        MobEffect effect = Compat.effect(vanilla);
        for (EffectStack d : stacks) {
            MobEffectInstance i = d.instance();
            if (d.effect() != effect || i.getAmplifier() != vanilla.getAmplifier()) continue;
            if (Compat.infinite(i) ? Compat.infinite(vanilla) : !Compat.infinite(vanilla) && i.getDuration() == vanilla.getDuration()) {
                return true;
            }
        }
        return false;
    }
}
