package dev.utherhel.effectoverload.dose;

import dev.utherhel.effectoverload.Compat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

/**
 * The doses of one effect at one level, drawn as one icon with a count: "Poison x3" next to a separate "Poison II".
 * The longest-lasting dose stands for the group (its duration, blinking and tooltip), a non-ambient one if there is
 * one, so the HUD frame matches what the group is.
 */
public final class DoseGroup {
    private final MobEffectInstance shown;
    private final int count;
    private final boolean ambient;
    private final boolean showIcon;

    DoseGroup(MobEffectInstance shown, int count, boolean ambient, boolean showIcon) {
        this.shown = shown;
        this.count = count;
        this.ambient = ambient;
        this.showIcon = showIcon;
    }

    public MobEffectInstance shown() {
        return shown;
    }

    public int count() {
        return count;
    }

    public boolean ambient() {
        return ambient;
    }

    public boolean showIcon() {
        return showIcon;
    }

    public static List<DoseGroup> of(Collection<MobEffectInstance> instances) {
        Map<Key, List<MobEffectInstance>> byKey = new LinkedHashMap<>();
        for (MobEffectInstance i : instances) {
            byKey.computeIfAbsent(new Key(Compat.effect(i), i.getAmplifier()), k -> new ArrayList<>()).add(i);
        }
        List<DoseGroup> out = new ArrayList<>(byKey.size());
        for (List<MobEffectInstance> members : byKey.values()) {
            MobEffectInstance shown = members.get(0);
            boolean ambient = true;
            boolean icon = false;
            for (MobEffectInstance m : members) {
                if (standsFor(m, shown)) shown = m;
                ambient &= m.isAmbient();
                icon |= m.showIcon();
            }
            out.add(new DoseGroup(shown, members.size(), ambient, icon));
        }
        return out;
    }

    private static boolean standsFor(MobEffectInstance a, MobEffectInstance b) {
        if (a.isAmbient() != b.isAmbient()) return !a.isAmbient();
        if (a.isInfiniteDuration() != b.isInfiniteDuration()) return a.isInfiniteDuration();
        return a.getDuration() > b.getDuration();
    }

    private static final class Key {
        private final MobEffect effect;
        private final int amplifier;

        Key(MobEffect effect, int amplifier) {
            this.effect = effect;
            this.amplifier = amplifier;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Key && ((Key) o).effect == effect && ((Key) o).amplifier == amplifier;
        }

        @Override
        public int hashCode() {
            return System.identityHashCode(effect) * 31 + amplifier;
        }
    }
}
