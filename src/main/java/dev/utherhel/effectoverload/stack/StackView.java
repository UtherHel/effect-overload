package dev.utherhel.effectoverload.stack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.effect.MobEffectInstance;
import org.jetbrains.annotations.Nullable;

/**
 * The effect lists of the HUD and the inventory are drawn by vanilla (and the loader's patches of it) in every version:
 * while one is drawn, {@code getActiveEffects()} on that thread returns one instance per {@link StackGroup} instead of
 * every stack, and the client draws the group's stack count on top ({@code StackHud}).
 * <p>
 * A list another mod cancels, or that throws, never reaches {@link #end()}: {@link #reset()} runs at the start of every
 * client frame, so the grouped view never outlives the frame it was started in.
 */
public final class StackView {
    private static volatile Thread drawing;
    @Nullable private static List<MobEffectInstance> last;
    // read on the client thread only (the lists and their tooltips); cleared every frame, so no instance is held longer
    private static final Map<MobEffectInstance, Integer> COUNTS = new IdentityHashMap<>();

    private StackView() {
    }

    /** Vanilla starts drawing an effect list on this thread. Starting again (a list that never ended) starts over. */
    public static void begin() {
        last = null;
        drawing = Thread.currentThread();
    }

    /**
     * Vanilla finished drawing; the instances it was given (null if it never asked). The counts stay readable until the
     * next {@link #reset()}: a tooltip drawn later in the same frame (1.21.6+) still names them.
     */
    @Nullable
    public static List<MobEffectInstance> end() {
        drawing = null;
        List<MobEffectInstance> shown = last;
        last = null;
        return shown;
    }

    /** Start of a client frame, on the client thread: drops whatever the last frame's lists left behind. */
    public static void reset() {
        drawing = null;
        last = null;
        COUNTS.clear();
    }

    public static boolean active() {
        return drawing == Thread.currentThread();
    }

    /** One instance per group, the one that stands for it. */
    public static Collection<MobEffectInstance> grouped(Collection<MobEffectInstance> all) {
        List<StackGroup> groups = StackGroup.of(all);
        List<MobEffectInstance> shown = new ArrayList<>(groups.size());
        COUNTS.clear();
        for (StackGroup g : groups) {
            shown.add(g.shown());
            COUNTS.put(g.shown(), g.count());
        }
        last = shown;
        return shown;
    }

    /** How many stacks the instance vanilla drew stands for (1 for anything else). */
    public static int count(MobEffectInstance shown) {
        Integer n = COUNTS.get(shown);
        return n == null ? 1 : n;
    }
}
