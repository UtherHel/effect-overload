package dev.utherhel.effectsoverhaul.effect;

import com.google.common.collect.ComparisonChain;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import it.unimi.dsi.fastutil.ints.Int2IntFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Independent, identifiable instance of a mob effect.
 * <p>
 * Unlike {@link MobEffectInstance}, multiple {@code ParallelEffectInstance}s of the
 * same {@link MobEffect} can coexist on a single {@link LivingEntity}. Each instance
 * has its own UUID, duration, amplifier and visibility settings, and ticks
 * independently from any other instances of the same effect.
 */
public class ParallelEffectInstance implements Comparable<ParallelEffectInstance> {
    private static final Logger LOGGER = LogUtils.getLogger();

    /** Stable identifier used to address this instance over the network and for atribute modifiers. */
    private final UUID id;
    /** Monotonically increasing tick counter. Initial value = {@code peers % interval} so
     *  stacks spread their fires evenly across the effect's natural interval. */
    private int tickAge;
    /** Tick interval derived from {@link MobEffect#isDurationEffectTick}. 0 = never ticks. */
    private final int tickInterval;
    /** Phase offset within the interval. Set by the holder at add-time. */
    private int tickOffset;
    private final MobEffect effect;

    private int duration;
    private int amplifier;
    private boolean ambient;
    private boolean visible;
    private boolean showIcon;

    private final Optional<MobEffectInstance.FactorData> factorData;

    public ParallelEffectInstance(UUID id, MobEffect effect, int duration, int amplifier,
                                  boolean ambient, boolean visible, boolean showIcon,
                                  Optional<MobEffectInstance.FactorData> factorData) {
        this(id, effect, duration, amplifier, ambient, visible, showIcon, factorData, 0);
    }

    public ParallelEffectInstance(UUID id, MobEffect effect, int duration, int amplifier,
                                  boolean ambient, boolean visible, boolean showIcon,
                                  Optional<MobEffectInstance.FactorData> factorData,
                                  int tickAge) {
        this.id = id;
        this.tickAge = tickAge;
        this.tickInterval = computeInterval(effect, amplifier);
        this.tickOffset = 0;
        this.effect = effect;
        this.duration = duration;
        this.amplifier = amplifier;
        this.ambient = ambient;
        this.visible = visible;
        this.showIcon = showIcon;
        this.factorData = factorData;
    }

    /**
     * Computes the tick interval using the same formula as vanilla
     * {@link MobEffect#isDurationEffectTick}. Falls back to probing if the effect
     * is not one of the known vanilla types.
     *
     * <p>Vanilla formulas:
     * <ul>
     *   <li>Regeneration: {@code 50 >> amplifier}</li>
     *   <li>Poison: {@code 25 >> amplifier}</li>
     *   <li>Wither: {@code 40 >> amplifier}</li>
     *   <li>Hunger: always ticks → 1</li>
     * </ul>
     * For modded effects or effects without periodic ticks, we probe
     * {@code isDurationEffectTick} empirically, skipping {@code t=0} to avoid the
     * degenerate case where {@code 0 % k == 0} for any k.
     */
    private static int computeInterval(MobEffect effect, int amplifier) {
        if (effect.isInstantenous()) return 0;

        // Probe starting from t=1 to avoid the 0%k==0 trap.
        int firstHit = -1;
        for (int t = 1; t < 1024; t++) {
            if (effect.isDurationEffectTick(t, amplifier)) {
                if (firstHit < 0) {
                    firstHit = t;
                } else {
                    return t - firstHit;
                }
            }
        }
        // If only one hit was found (at firstHit) and nothing else in 1024 ticks,
        // the effect probably doesn't tick periodically.
        if (firstHit > 0) return firstHit; // treat the single hit distance from 0 as interval
        // Effect ticks every tick (like Hunger).
        return 1;
    }

    public ParallelEffectInstance(UUID id, MobEffectInstance source) {
        this(id, source.getEffect(), source.getDuration(), source.getAmplifier(),
                source.isAmbient(), source.isVisible(), source.showIcon(),
                source.getEffect().createFactorData());
    }

    /**
     * Wraps a vanilla {@link MobEffectInstance} into a fresh parallel instance with a new UUID.
     */
    public static ParallelEffectInstance fromVanilla(MobEffectInstance source) {
        return new ParallelEffectInstance(UUID.randomUUID(), source);
    }

    public UUID getId() {
        return id;
    }

    public MobEffect getEffect() {
        return effect;
    }

    public int getDuration() {
        return duration;
    }

    public void setDuration(int duration) {
        this.duration = duration;
    }

    public int getAmplifier() {
        return amplifier;
    }

    public boolean isAmbient() {
        return ambient;
    }

    public boolean isVisible() {
        return visible;
    }

    public boolean showIcon() {
        return showIcon;
    }

    public Optional<MobEffectInstance.FactorData> getFactorData() {
        return factorData;
    }

    public int getTickAge() {
        return tickAge;
    }

    public void setTickAge(int tickAge) {
        this.tickAge = tickAge;
    }

    public int getTickInterval() {
        return tickInterval;
    }

    public int getTickOffset() {
        return tickOffset;
    }

    public void setTickOffset(int tickOffset) {
        this.tickOffset = tickOffset;
    }

    public boolean isInfiniteDuration() {
        return this.duration == MobEffectInstance.INFINITE_DURATION;
    }

    public boolean endsWithin(int ticks) {
        return !this.isInfiniteDuration() && this.duration <= ticks;
    }

    public int mapDuration(Int2IntFunction f) {
        if (!this.isInfiniteDuration() && this.duration != 0) {
            return f.applyAsInt(this.duration);
        }
        return this.duration;
    }

    /** Fixed tick interval: every instance fires once per second (20 ticks). */
    private static final int TICK_INTERVAL = 20;

    /**
     * Ticks this instance once. Returns {@code false} when the instance has expired.
     *
     * <p>The effective interval for this instance is {@code baseInterval / totalPeers},
     * and its phase offset within that effective interval is
     * {@code tickOffset * baseInterval / totalPeers}. This means N stacks of Poison I
     * (baseInterval=25) collectively produce N fires per 25 ticks, evenly spaced.
     * <ul>
     *   <li>1 stack: fires every 25 ticks</li>
     *   <li>2 stacks: each fires every 25 ticks, but offset by 12-13 ticks from each other</li>
     *   <li>25 stacks: one fire per tick</li>
     *   <li>50 stacks: two fires per tick</li>
     * </ul>
     */
    public boolean tick(LivingEntity living) {
        if (this.hasRemainingDuration()) {
            if (this.tickInterval > 0) {
                // Each instance fires once per baseInterval ticks. The tickOffset
                // determines WHEN within that interval this particular instance fires.
                // Condition: (tickAge - tickOffset) % baseInterval == 0
                // Which is equivalent to: tickAge % baseInterval == tickOffset
                if (Math.floorMod(this.tickAge, this.tickInterval) == this.tickOffset) {
                    this.applyEffect(living);
                }
            }
            this.tickDownDuration();
            this.tickAge++;
        }
        this.factorData.ifPresent(fd -> fd.tick(this.toVanillaView()));
        return this.hasRemainingDuration();
    }

    private boolean hasRemainingDuration() {
        return this.isInfiniteDuration() || this.duration > 0;
    }

    private void tickDownDuration() {
        this.duration = this.mapDuration(d -> d - 1);
    }

    public void applyEffect(LivingEntity living) {
        if (this.hasRemainingDuration()) {
            this.effect.applyEffectTick(living, this.amplifier);
        }
    }

    /**
     * Builds a transient vanilla {@link MobEffectInstance} that mirrors this parallel instance.
     * Useful for code paths and APIs that still expect the vanilla type (rendering tooltips,
     * attribute modifiers, FactorData, ...).
     */
    public MobEffectInstance toVanillaView() {
        return new MobEffectInstance(this.effect, this.duration, this.amplifier,
                this.ambient, this.visible, this.showIcon, null, this.factorData);
    }

    public CompoundTag save(CompoundTag tag) {
        tag.putUUID("InstanceId", this.id);
        tag.putInt("Id", MobEffect.getId(this.effect));
        tag.putByte("Amplifier", (byte) this.amplifier);
        tag.putInt("Duration", this.duration);
        tag.putInt("TickAge", this.tickAge);
        tag.putBoolean("Ambient", this.ambient);
        tag.putBoolean("ShowParticles", this.visible);
        tag.putBoolean("ShowIcon", this.showIcon);
        this.factorData.ifPresent(fd -> {
            DataResult<net.minecraft.nbt.Tag> encoded = MobEffectInstance.FactorData.CODEC.encodeStart(NbtOps.INSTANCE, fd);
            Objects.requireNonNull(LOGGER);
            encoded.resultOrPartial(LOGGER::error).ifPresent(t -> tag.put("FactorCalculationData", t));
        });
        return tag;
    }

    @Nullable
    public static ParallelEffectInstance load(CompoundTag tag) {
        int rawId = tag.getInt("Id");
        MobEffect effect = MobEffect.byId(rawId);
        if (effect == null) {
            return null;
        }
        UUID instanceId = tag.hasUUID("InstanceId") ? tag.getUUID("InstanceId") : UUID.randomUUID();
        int amplifier = Math.max(tag.getByte("Amplifier"), 0);
        int duration = tag.getInt("Duration");
        int tickAge = tag.contains("TickAge", 3) ? tag.getInt("TickAge") : 0;
        boolean ambient = tag.getBoolean("Ambient");
        boolean visible = tag.contains("ShowParticles", 1) ? tag.getBoolean("ShowParticles") : true;
        boolean showIcon = tag.contains("ShowIcon", 1) ? tag.getBoolean("ShowIcon") : visible;

        Optional<MobEffectInstance.FactorData> factor;
        if (tag.contains("FactorCalculationData", 10)) {
            DataResult<MobEffectInstance.FactorData> parsed = MobEffectInstance.FactorData.CODEC
                    .parse(new Dynamic<>(NbtOps.INSTANCE, tag.getCompound("FactorCalculationData")));
            Objects.requireNonNull(LOGGER);
            factor = parsed.resultOrPartial(LOGGER::error);
        } else {
            factor = effect.createFactorData();
        }

        return new ParallelEffectInstance(instanceId, effect, duration, amplifier, ambient, visible, showIcon, factor, tickAge);
    }

    @Override
    public int compareTo(ParallelEffectInstance other) {
        int threshold = 32147;
        if ((this.getDuration() <= threshold || other.getDuration() <= threshold)
                && (!this.isAmbient() || !other.isAmbient())) {
            return ComparisonChain.start()
                    .compareFalseFirst(this.isAmbient(), other.isAmbient())
                    .compareFalseFirst(this.isInfiniteDuration(), other.isInfiniteDuration())
                    .compare(this.getDuration(), other.getDuration())
                    .compare(this.getEffect().getColor(), other.getEffect().getColor())
                    .compare(this.id, other.id)
                    .result();
        }
        return ComparisonChain.start()
                .compare(this.isAmbient(), other.isAmbient())
                .compare(this.getEffect().getColor(), other.getEffect().getColor())
                .compare(this.id, other.id)
                .result();
    }

    @Override
    public String toString() {
        String base = this.effect.getDescriptionId();
        String suffix = this.amplifier > 0
                ? " x " + (this.amplifier + 1) + ", Duration: " + describeDuration()
                : ", Duration: " + describeDuration();
        return base + suffix + " [" + this.id + "]";
    }

    private String describeDuration() {
        return this.isInfiniteDuration() ? "infinite" : Integer.toString(this.duration);
    }
}
