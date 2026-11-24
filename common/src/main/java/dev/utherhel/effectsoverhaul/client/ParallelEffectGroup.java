package dev.utherhel.effectsoverhaul.client;

import com.google.common.collect.Lists;
import dev.utherhel.effectsoverhaul.effect.ParallelEffectInstance;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.effect.MobEffect;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * UI grouping of {@link ParallelEffectInstance}s that share the same {@link MobEffect}
 * <em>and</em> the same {@code amplifier}. Different amplifiers stay in separate groups,
 * matching the behaviour the user expects ("Poison I x2" rolls into one icon, but
 * "Poison I" and "Poison II" stay split).
 *
 * <p>The group exposes:
 * <ul>
 *   <li>{@link #count()} – how many parallel instances are folded into this group;</li>
 *   <li>{@link #maxDuration()} – the longest remaining duration in the group;</li>
 *   <li>{@link #representative()} – an instance suitable for icon / tooltip lookups.</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class ParallelEffectGroup {

    private final MobEffect effect;
    private final int amplifier;
    private final List<ParallelEffectInstance> members = new ArrayList<>(2);

    private ParallelEffectGroup(MobEffect effect, int amplifier) {
        this.effect = effect;
        this.amplifier = amplifier;
    }

    public MobEffect effect() {
        return effect;
    }

    public int amplifier() {
        return amplifier;
    }

    public int count() {
        return members.size();
    }

    public List<ParallelEffectInstance> members() {
        return members;
    }

    /** Instance whose duration is the largest in the group. Used for HUD blink animation. */
    public ParallelEffectInstance representative() {
        ParallelEffectInstance best = members.get(0);
        for (ParallelEffectInstance candidate : members) {
            if (compareDuration(candidate, best) > 0) {
                best = candidate;
            }
        }
        return best;
    }

    public int maxDuration() {
        return representative().getDuration();
    }

    public boolean isAmbient() {
        for (ParallelEffectInstance member : members) {
            if (!member.isAmbient()) {
                return false;
            }
        }
        return true;
    }

    public boolean showsIcon() {
        for (ParallelEffectInstance member : members) {
            if (member.showIcon()) {
                return true;
            }
        }
        return false;
    }

    public boolean endsWithin(int ticks) {
        // Group is "ending" only when even the longest-living member is within the window.
        return representative().endsWithin(ticks);
    }

    /** -1 / 0 / +1, with infinite duration treated as "longest". */
    private static int compareDuration(ParallelEffectInstance a, ParallelEffectInstance b) {
        if (a.isInfiniteDuration() && b.isInfiniteDuration()) return 0;
        if (a.isInfiniteDuration()) return 1;
        if (b.isInfiniteDuration()) return -1;
        return Integer.compare(a.getDuration(), b.getDuration());
    }

    /**
     * Folds parallel instances into UI groups keyed by {@code (effect, amplifier)}.
     * Iteration order of the returned list is not guaranteed; callers should sort
     * the result however they want before rendering.
     */
    public static List<ParallelEffectGroup> from(Collection<ParallelEffectInstance> instances) {
        Map<GroupKey, ParallelEffectGroup> byKey = new HashMap<>();
        List<ParallelEffectGroup> ordered = Lists.newArrayListWithExpectedSize(instances.size());
        for (ParallelEffectInstance instance : instances) {
            GroupKey key = new GroupKey(instance.getEffect(), instance.getAmplifier());
            ParallelEffectGroup group = byKey.get(key);
            if (group == null) {
                group = new ParallelEffectGroup(instance.getEffect(), instance.getAmplifier());
                byKey.put(key, group);
                ordered.add(group);
            }
            group.members.add(instance);
        }
        return ordered;
    }

    private record GroupKey(MobEffect effect, int amplifier) {}
}
