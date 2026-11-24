package dev.utherhel.effectoverload.dose;

import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.effect.MobEffectInstance;
import org.jetbrains.annotations.Nullable;

/**
 * The effect lists of the HUD and the inventory are drawn by vanilla (and the loader's patches of it) in every version:
 * while one is drawn, {@code getActiveEffects()} on that thread returns one instance per {@link DoseGroup} instead of
 * every dose, and the client draws the group's dose count on top ({@code DoseHud}).
 */
public final class DoseView {
    private static volatile Thread drawing;
    @Nullable private static List<MobEffectInstance> last;
    private static final Map<MobEffectInstance, Integer> COUNTS = new IdentityHashMap<>();

    private DoseView() {
    }

    /** Vanilla starts drawing an effect list on this thread. */
    public static void begin() {
        last = null;
        drawing = Thread.currentThread();
    }

    /** Vanilla finished drawing; the instances it was given (null if it never asked). */
    @Nullable
    public static List<MobEffectInstance> end() {
        drawing = null;
        return last;
    }

    public static boolean active() {
        return drawing == Thread.currentThread();
    }

    /** One instance per group, the one that stands for it. */
    public static Collection<MobEffectInstance> grouped(Collection<MobEffectInstance> all) {
        List<DoseGroup> groups = DoseGroup.of(all);
        List<MobEffectInstance> shown = new ArrayList<>(groups.size());
        COUNTS.clear();
        for (DoseGroup g : groups) {
            shown.add(g.shown());
            COUNTS.put(g.shown(), g.count());
        }
        last = shown;
        return shown;
    }

    /** How many doses the instance vanilla drew stands for (1 for anything else). */
    public static int count(MobEffectInstance shown) {
        Integer n = COUNTS.get(shown);
        return n == null ? 1 : n;
    }
}
