package dev.utherhel.effectoverload.stack;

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

    public List<EffectStack> all() {
        return Collections.unmodifiableList(stacks);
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
     */
    @SuppressWarnings("unchecked")
    public void load(@Nullable List<CompoundTag> saved) {
        List<MobEffectInstance> vanilla = new ArrayList<>((Collection<MobEffectInstance>) mirror.values());
        stacks.clear();
        if (saved != null) {
            for (CompoundTag t : saved) {
                EffectStack d = EffectStack.load(t);
                if (d != null) stacks.add(d);
            }
        } else {
            for (MobEffectInstance i : vanilla) stacks.add(new EffectStack(UUID.randomUUID(), null, i));
        }
        changed();
    }
}
