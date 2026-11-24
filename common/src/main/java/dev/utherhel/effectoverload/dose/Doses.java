package dev.utherhel.effectoverload.dose;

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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import org.jetbrains.annotations.Nullable;

/**
 * Every dose on one living entity, in the order they were added. The entity's vanilla {@code activeEffects} map is
 * kept as a mirror holding the strongest dose of each effect, so vanilla and other mods that read that map (or call
 * {@code getEffect}, {@code hasEffect}, {@code getActiveEffectsMap}) see sensible values, and vanilla's own save code
 * writes the strongest doses as plain {@code ActiveEffects} (a world stays readable without the mod).
 */
public final class Doses {
    static final String TAG = "effect_overload:doses";
    private static final String LEGACY_TAG = "ParallelEffects"; // Effects Overhaul, the mod's former name

    private final List<Dose> doses = new ArrayList<>();
    private final Map<MobEffect, MobEffectInstance> mirror;
    /**
     * What {@code getActiveEffects()} returns: a live view of every dose's instance. Like vanilla's
     * {@code activeEffects.values()} it supports removal through its iterator (without callbacks, as in vanilla).
     */
    private final Collection<MobEffectInstance> instances = new AbstractCollection<>() {
        @Override
        public Iterator<MobEffectInstance> iterator() {
            Iterator<Dose> it = doses.iterator();
            return new Iterator<>() {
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
            return doses.size();
        }
    };

    public Doses(Map<MobEffect, MobEffectInstance> mirror) {
        this.mirror = mirror;
    }

    public List<Dose> all() {
        return Collections.unmodifiableList(doses);
    }

    /** Every dose's effect instance (the live objects). */
    public Collection<MobEffectInstance> instances() {
        return instances;
    }

    public boolean isEmpty() {
        return doses.isEmpty();
    }

    public boolean has(MobEffect effect) {
        return mirror.containsKey(effect);
    }

    public int count(MobEffect effect) {
        int n = 0;
        for (Dose d : doses) if (d.effect() == effect) n++;
        return n;
    }

    public List<Dose> of(MobEffect effect) {
        List<Dose> out = new ArrayList<>(2);
        for (Dose d : doses) if (d.effect() == effect) out.add(d);
        return out;
    }

    @Nullable
    public Dose find(MobEffect effect, @Nullable UUID source) {
        for (Dose d : doses) if (d.effect() == effect && Objects.equals(d.source(), source)) return d;
        return null;
    }

    @Nullable
    public Dose byId(UUID id) {
        for (Dose d : doses) if (d.id().equals(id)) return d;
        return null;
    }

    /** The dose of {@code effect} that ends first (infinite ones last): the one a full set of doses gives way. */
    @Nullable
    public Dose endingFirst(MobEffect effect) {
        Dose best = null;
        for (Dose d : doses) {
            if (d.effect() != effect) continue;
            if (best == null || endsBefore(d.instance(), best.instance())) best = d;
        }
        return best;
    }

    private static boolean endsBefore(MobEffectInstance a, MobEffectInstance b) {
        if (a.isInfiniteDuration() != b.isInfiniteDuration()) return !a.isInfiniteDuration();
        return a.getDuration() < b.getDuration();
    }

    public void add(Dose dose) {
        doses.add(dose);
        changed();
    }

    public void replace(Dose dose, MobEffectInstance with) {
        dose.replace(with);
        changed();
    }

    public boolean remove(Dose dose) {
        boolean removed = doses.remove(dose);
        if (removed) changed();
        return removed;
    }

    public List<Dose> removeIf(Predicate<Dose> filter) {
        List<Dose> removed = new ArrayList<>();
        doses.removeIf(d -> {
            if (!filter.test(d)) return false;
            removed.add(d);
            return true;
        });
        if (!removed.isEmpty()) changed();
        return removed;
    }

    public void clear() {
        doses.clear();
        changed();
    }

    /** Rebuilds the mirror; call after a dose changed in place (amplifier, duration). */
    public void changed() {
        mirror.clear();
        for (Dose d : doses) {
            MobEffectInstance i = d.instance();
            MobEffectInstance current = mirror.get(i.getEffect());
            if (current == null || Dose.compareStrength(i, current) > 0) mirror.put(i.getEffect(), i);
        }
    }

    public void save(CompoundTag tag) {
        if (doses.isEmpty()) return;
        ListTag list = new ListTag();
        for (Dose d : doses) list.add(d.save());
        tag.put(TAG, list);
    }

    /**
     * Reads the doses after vanilla filled the mirror from {@code ActiveEffects}. A world saved without EffectOverload (or by
     * Effects Overhaul) gets its effects imported: vanilla ones as ambient doses, Effects Overhaul's parallel instances
     * as separate doses.
     *
     * @return the doses imported from Effects Overhaul: their attribute modifiers were keyed by the old instance UUID
     *     and have to be swapped for Effect Overload's (the caller does that, it needs the entity)
     */
    public List<Dose> load(CompoundTag tag) {
        List<MobEffectInstance> vanilla = new ArrayList<>(mirror.values());
        List<Dose> legacy = new ArrayList<>();
        doses.clear();
        if (tag.contains(TAG, Tag.TAG_LIST)) {
            for (Tag t : tag.getList(TAG, Tag.TAG_COMPOUND)) {
                Dose d = Dose.load((CompoundTag) t);
                if (d != null) doses.add(d);
            }
        } else if (tag.contains(LEGACY_TAG, Tag.TAG_LIST)) {
            for (Tag t : tag.getList(LEGACY_TAG, Tag.TAG_COMPOUND)) {
                CompoundTag c = (CompoundTag) t;
                MobEffectInstance i = MobEffectInstance.load(c);
                if (i == null) continue;
                UUID id = c.hasUUID("InstanceId") ? c.getUUID("InstanceId") : UUID.randomUUID();
                Dose d = new Dose(id, find(i.getEffect(), null) == null ? null : id, i);
                doses.add(d);
                legacy.add(d);
            }
        } else {
            for (MobEffectInstance i : vanilla) doses.add(new Dose(UUID.randomUUID(), null, i));
        }
        changed();
        return legacy;
    }
}
