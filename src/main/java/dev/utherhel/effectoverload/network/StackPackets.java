package dev.utherhel.effectoverload.network;

import dev.utherhel.effectoverload.EffectOverload;
import dev.utherhel.effectoverload.stack.EffectStack;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
//? if <1.20.2 {
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
//?} else {
/*import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
*///?}
//? if >=1.20.5 {
/*import net.minecraft.network.codec.StreamCodec;
*///?}

/**
 * Server to client: every living entity's stacks (the client needs all of them, not just the strongest per effect, for
 * the HUD and for mods that read {@code getActiveEffects()}). One channel, {@code effect_overload:stacks}; a message is a
 * type byte, the entity id and the stack NBT (so hidden effects, factor data and Forge's curative items arrive too).
 *
 * <p>Up to 1.20.1 it is a plain vanilla custom payload the client mixin reads. From 1.20.2 it is a
 * {@code Payload} that the loader's networking API registers and hands to {@link ClientStacks}.
 */
public final class StackPackets {
    public static final ResourceLocation CHANNEL = EffectOverload.id("stacks");
    static final byte STACK = 0;
    static final byte REMOVED = 1;
    static final byte ALL = 2;

    private StackPackets() {
    }

    public static Packet<?> stack(LivingEntity entity, EffectStack stack) {
        FriendlyByteBuf buf = start(STACK, entity);
        buf.writeNbt(stack.save());
        return packet(buf);
    }

    public static Packet<?> removed(LivingEntity entity, UUID stackId) {
        FriendlyByteBuf buf = start(REMOVED, entity);
        buf.writeUUID(stackId);
        return packet(buf);
    }

    public static Packet<?> all(LivingEntity entity, Collection<EffectStack> stacks) {
        FriendlyByteBuf buf = start(ALL, entity);
        buf.writeVarInt(stacks.size());
        for (EffectStack d : stacks) buf.writeNbt(d.save());
        return packet(buf);
    }

    private static FriendlyByteBuf start(byte type, LivingEntity entity) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeByte(type);
        buf.writeVarInt(entity.getId());
        return buf;
    }

    private static Packet<?> packet(FriendlyByteBuf buf) {
        //? if <1.20.2 {
        return new ClientboundCustomPayloadPacket(CHANNEL, buf);
        //?} else {
        /*Packet<?> loader = EffectOverload.platform().stackPacket(buf);
        if (loader != null) return loader;
        byte[] bytes = new byte[buf.readableBytes()];
        buf.readBytes(bytes);
        return new ClientboundCustomPayloadPacket(new Payload(bytes));
        *///?}
    }

    /** A decoded message, read on the network thread and applied on the client thread. */
    public static final class Message {
        private final byte type;
        private final int entityId;
        private final List<CompoundTag> stacks;
        private final UUID removed;

        Message(byte type, int entityId, List<CompoundTag> stacks, UUID removed) {
            this.type = type;
            this.entityId = entityId;
            this.stacks = stacks;
            this.removed = removed;
        }

        public int entityId() {
            return entityId;
        }

        public List<CompoundTag> stacks() {
            return stacks;
        }

        public UUID removed() {
            return removed;
        }

        public boolean all() {
            return type == ALL;
        }

        public static Message read(FriendlyByteBuf buf) {
            byte type = buf.readByte();
            int entity = buf.readVarInt();
            List<CompoundTag> stacks = new ArrayList<>();
            UUID removed = null;
            if (type == REMOVED) {
                removed = buf.readUUID();
            } else if (type == STACK) {
                stacks.add(readNbt(buf));
            } else {
                int n = buf.readVarInt();
                for (int i = 0; i < n; i++) stacks.add(readNbt(buf));
            }
            return new Message(type, entity, stacks, removed);
        }

        public static Message read(byte[] bytes) {
            return read(new FriendlyByteBuf(Unpooled.wrappedBuffer(bytes)));
        }

        private static CompoundTag readNbt(FriendlyByteBuf buf) {
            return buf.readNbt();
        }
    }

    //? if >=1.20.5 {
    /*public record Payload(byte[] bytes) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Payload> TYPE = new CustomPacketPayload.Type<>(CHANNEL);
        public static final StreamCodec<FriendlyByteBuf, Payload> CODEC = StreamCodec.of(
            (buf, p) -> buf.writeBytes(p.bytes), buf -> {
                byte[] b = new byte[buf.readableBytes()];
                buf.readBytes(b);
                return new Payload(b);
            });

        @Override
        public CustomPacketPayload.Type<Payload> type() {
            return TYPE;
        }
    }
    *///?}

    //? if >=1.20.2 <1.20.5 {
    /*public record Payload(byte[] bytes) implements CustomPacketPayload {
        public Payload(FriendlyByteBuf buf) {
            this(readAll(buf));
        }

        private static byte[] readAll(FriendlyByteBuf buf) {
            byte[] b = new byte[buf.readableBytes()];
            buf.readBytes(b);
            return b;
        }

        @Override
        public void write(FriendlyByteBuf buf) {
            buf.writeBytes(bytes);
        }

        @Override
        public ResourceLocation id() {
            return CHANNEL;
        }
    }
    *///?}
}
