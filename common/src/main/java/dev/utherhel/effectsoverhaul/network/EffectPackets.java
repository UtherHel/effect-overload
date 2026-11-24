package dev.utherhel.effectsoverhaul.network;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import dev.utherhel.effectsoverhaul.EffectsOverhaul;
import dev.utherhel.effectsoverhaul.effect.ParallelEffectInstance;
import io.netty.buffer.Unpooled;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Serialization helpers for the parallel-effect custom payload packets.
 */
public final class EffectPackets {

    private static final Logger LOGGER = LogUtils.getLogger();

    private static final byte FLAG_AMBIENT   = 1;
    private static final byte FLAG_VISIBLE   = 2;
    private static final byte FLAG_SHOW_ICON = 4;

    private EffectPackets() {}

    public static Packet<?> addOrUpdate(int entityId, ParallelEffectInstance instance, boolean isUpdate) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(entityId);
        writeInstance(buf, instance);
        ResourceLocation id = isUpdate ? EffectsOverhaul.PACKET_UPDATE_EFFECT : EffectsOverhaul.PACKET_ADD_EFFECT;
        return new ClientboundCustomPayloadPacket(id, buf);
    }

    public static Packet<?> remove(int entityId, UUID instanceId) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(entityId);
        buf.writeUUID(instanceId);
        return new ClientboundCustomPayloadPacket(EffectsOverhaul.PACKET_REMOVE_EFFECT, buf);
    }

    public static Packet<?> syncAll(int entityId, Iterable<ParallelEffectInstance> instances) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(entityId);
        int count = 0;
        for (ParallelEffectInstance ignored : instances) count++;
        buf.writeVarInt(count);
        for (ParallelEffectInstance instance : instances) {
            writeInstance(buf, instance);
        }
        return new ClientboundCustomPayloadPacket(EffectsOverhaul.PACKET_SYNC_ALL, buf);
    }

    private static void writeInstance(FriendlyByteBuf buf, ParallelEffectInstance instance) {
        buf.writeUUID(instance.getId());
        buf.writeId(BuiltInRegistries.MOB_EFFECT, instance.getEffect());
        buf.writeByte((byte) (instance.getAmplifier() & 255));
        buf.writeVarInt(instance.getDuration());
        buf.writeVarInt(instance.getTickAge());
        byte flags = 0;
        if (instance.isAmbient())  flags |= FLAG_AMBIENT;
        if (instance.isVisible())  flags |= FLAG_VISIBLE;
        if (instance.showIcon())   flags |= FLAG_SHOW_ICON;
        buf.writeByte(flags);
        MobEffectInstance.FactorData factor = instance.getFactorData().orElse(null);
        buf.writeNullable(factor, (b, fd) ->
                b.writeWithCodec(NbtOps.INSTANCE, MobEffectInstance.FactorData.CODEC, fd));
    }

    public static AddOrUpdatePayload readAddOrUpdate(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        return readEntry(entityId, buf);
    }

    public static RemovePayload readRemove(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        UUID instanceId = buf.readUUID();
        return new RemovePayload(entityId, instanceId);
    }

    public static SyncAllPayload readSyncAll(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        int count = buf.readVarInt();
        SyncAllPayload payload = new SyncAllPayload(entityId, count);
        for (int i = 0; i < count; i++) {
            payload.entries[i] = readEntry(entityId, buf);
        }
        return payload;
    }

    private static AddOrUpdatePayload readEntry(int entityId, FriendlyByteBuf buf) {
        UUID instanceId = buf.readUUID();
        MobEffect effect = buf.readById(BuiltInRegistries.MOB_EFFECT);
        byte amplifier = buf.readByte();
        int duration = buf.readVarInt();
        int tickAge = buf.readVarInt();
        byte flags = buf.readByte();
        MobEffectInstance.FactorData factor = buf.readNullable(b ->
                b.readWithCodec(NbtOps.INSTANCE, MobEffectInstance.FactorData.CODEC));
        return new AddOrUpdatePayload(entityId, instanceId, effect, amplifier, duration, tickAge, flags, factor);
    }

    public static boolean isAmbient(byte flags)  { return (flags & FLAG_AMBIENT)   != 0; }
    public static boolean isVisible(byte flags)  { return (flags & FLAG_VISIBLE)   != 0; }
    public static boolean showsIcon(byte flags)  { return (flags & FLAG_SHOW_ICON) != 0; }

    public static ParallelEffectInstance toInstance(AddOrUpdatePayload p) {
        Optional<MobEffectInstance.FactorData> factor = p.factorData != null
                ? Optional.of(p.factorData)
                : p.effect.createFactorData();
        return new ParallelEffectInstance(
                p.instanceId, p.effect, p.duration, Math.max(p.amplifier, 0),
                isAmbient(p.flags), isVisible(p.flags), showsIcon(p.flags), factor, p.tickAge);
    }

    /** Decodes a NBT-FactorData blob if it ever needs to be parsed manually. */
    @Nullable
    public static MobEffectInstance.FactorData decodeFactor(@Nullable CompoundTag tag) {
        if (tag == null) return null;
        DataResult<MobEffectInstance.FactorData> parsed = MobEffectInstance.FactorData.CODEC
                .parse(new Dynamic<>(NbtOps.INSTANCE, tag));
        Objects.requireNonNull(LOGGER);
        return parsed.resultOrPartial(LOGGER::error).orElse(null);
    }

    public record AddOrUpdatePayload(int entityId, UUID instanceId, MobEffect effect,
                                     byte amplifier, int duration, int tickAge, byte flags,
                                     @Nullable MobEffectInstance.FactorData factorData) {}

    public record RemovePayload(int entityId, UUID instanceId) {}

    public static final class SyncAllPayload {
        public final int entityId;
        public final AddOrUpdatePayload[] entries;
        public SyncAllPayload(int entityId, int count) {
            this.entityId = entityId;
            this.entries = new AddOrUpdatePayload[count];
        }
    }
}
