package dev.utherhel.effectoverload.client;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

/**
 * The doses of one effect at one level, drawn as one icon with a count: "Poison x3" next to a separate "Poison II".
 * The longest-lasting dose stands for the group (its duration, blinking and tooltip).
 */
@Environment(EnvType.CLIENT)
record DoseGroup(MobEffectInstance shown, int count, boolean ambient, boolean showIcon) {

    static List<DoseGroup> of(Collection<MobEffectInstance> instances) {
        Map<Key, List<MobEffectInstance>> byKey = new LinkedHashMap<>();
        for (MobEffectInstance i : instances) {
            byKey.computeIfAbsent(new Key(i.getEffect(), i.getAmplifier()), k -> new ArrayList<>()).add(i);
        }
        List<DoseGroup> out = new ArrayList<>(byKey.size());
        for (List<MobEffectInstance> members : byKey.values()) {
            MobEffectInstance shown = members.get(0);
            boolean ambient = true;
            boolean icon = false;
            for (MobEffectInstance m : members) {
                if (lastsLonger(m, shown)) shown = m;
                ambient &= m.isAmbient();
                icon |= m.showIcon();
            }
            out.add(new DoseGroup(shown, members.size(), ambient, icon));
        }
        return out;
    }

    private static boolean lastsLonger(MobEffectInstance a, MobEffectInstance b) {
        if (a.isInfiniteDuration() != b.isInfiniteDuration()) return a.isInfiniteDuration();
        return a.getDuration() > b.getDuration();
    }

    private record Key(MobEffect effect, int amplifier) {
    }
}
