package dev.utherhel.effectoverload.dose;

import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * Which dose the effect callbacks currently run for. Vanilla keys an effect's attribute modifiers by one fixed UUID per
 * effect, so two doses of Speed would overwrite each other's modifier; while a sourced dose's {@code onEffectAdded /
 * Updated / Removed} runs, {@code MobEffectMixin} swaps that UUID for one derived from the dose. The ambient dose keeps
 * the vanilla UUID. This works for every effect that calls the vanilla attribute code, including Absorption and Health
 * Boost, whose own side effects (absorption hearts, health clamp) then run once per dose too.
 */
public final class DoseContext {
    private static final ThreadLocal<Dose> CURRENT = new ThreadLocal<>();

    private DoseContext() {
    }

    public static void run(Dose dose, Runnable action) {
        Dose previous = CURRENT.get();
        CURRENT.set(dose);
        try {
            action.run();
        } finally {
            CURRENT.set(previous);
        }
    }

    /** The modifier UUID to use for {@code vanilla} in the current dose. */
    public static UUID modifierId(UUID vanilla) {
        return modifierId(CURRENT.get(), vanilla);
    }

    public static UUID modifierId(@Nullable Dose dose, UUID vanilla) {
        if (dose == null || dose.ambient()) return vanilla;
        UUID d = dose.id();
        return new UUID(vanilla.getMostSignificantBits() ^ d.getMostSignificantBits(),
            vanilla.getLeastSignificantBits() ^ d.getLeastSignificantBits());
    }
}
