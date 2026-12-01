package dev.utherhel.effectoverload.stack;

import dev.utherhel.effectoverload.Compat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

/**
 * The stacks of one effect at one level, drawn as one icon with a count: "Poison x3" next to a separate "Poison II".
 * The longest-lasting stack stands for the group (its duration, blinking and tooltip), a non-ambient one if there is
 * one, so the HUD frame matches what the group is. Stacks without an icon ({@code showIcon} false) form a group of their
 * own, so a hidden stack is neither counted in the visible icon's "xN" nor shown in its place; within a group a stack
 * with particles stands for it before one without.
 */
public final class StackGroup {
    private final MobEffectInstance shown;
    private final int count;
    private final boolean ambient;
    private final boolean showIcon;

    StackGroup(MobEffectInstance shown, int count, boolean ambient, boolean showIcon) {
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

    public static List<StackGroup> of(Collection<MobEffectInstance> instances) {
        Map<Key, List<MobEffectInstance>> byKey = new LinkedHashMap<>();
        for (MobEffectInstance i : instances) {
            byKey.computeIfAbsent(new Key(Compat.effect(i), i.getAmplifier(), i.showIcon()), k -> new ArrayList<>()).add(i);
        }
        List<StackGroup> out = new ArrayList<>(byKey.size());
        for (List<MobEffectInstance> members : byKey.values()) {
            MobEffectInstance shown = members.get(0);
            boolean ambient = true;
            boolean icon = false;
            for (MobEffectInstance m : members) {
                if (standsFor(m, shown)) shown = m;
                ambient &= m.isAmbient();
                icon |= m.showIcon();
            }
            out.add(new StackGroup(shown, members.size(), ambient, icon));
        }
        return out;
    }

    private static boolean standsFor(MobEffectInstance a, MobEffectInstance b) {
        if (a.showIcon() != b.showIcon()) return a.showIcon();
        if (a.isVisible() != b.isVisible()) return a.isVisible();
        if (a.isAmbient() != b.isAmbient()) return !a.isAmbient();
        if (Compat.infinite(a) != Compat.infinite(b)) return Compat.infinite(a);
        return a.getDuration() > b.getDuration();
    }

    private static final class Key {
        private final MobEffect effect;
        private final int amplifier;
        private final boolean icon;

        Key(MobEffect effect, int amplifier, boolean icon) {
            this.effect = effect;
            this.amplifier = amplifier;
            this.icon = icon;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Key)) return false;
            Key k = (Key) o;
            return k.effect == effect && k.amplifier == amplifier && k.icon == icon;
        }

        @Override
        public int hashCode() {
            return (System.identityHashCode(effect) * 31 + amplifier) * 2 + (icon ? 1 : 0);
        }
    }
}
