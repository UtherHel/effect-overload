package dev.utherhel.effectoverload.network;

import dev.utherhel.effectoverload.EffectOverload;
import dev.utherhel.effectoverload.LogText;
import dev.utherhel.effectoverload.stack.EffectStack;
import dev.utherhel.effectoverload.stack.StackHolder;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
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
 *
 * <p>A message stays under {@link #MAX_BYTES} (vanilla refuses payloads over 1 MiB: up to 1.20.1 the server's tick
 * throws, later the client is kicked): the stacks of an ALL message that do not fit follow as STACK messages, and a
 * single stack that is too large is not sent at all (with a warning).
 */
public final class StackPackets {
    public static final ResourceLocation CHANNEL = EffectOverload.id("stacks");
    /** The channel's protocol version, the same on every loader that negotiates one (NeoForge, Forge). */
    public static final String PROTOCOL = "1";
    /** {@link #PROTOCOL} as the number Forge's channels take. */
    public static final int PROTOCOL_NUMBER = 1;
    static final byte STACK = 0;
    static final byte REMOVED = 1;
    static final byte ALL = 2;
    /** The largest message sent, well under vanilla's 1 MiB payload limit. */
    static final int MAX_BYTES = 900 * 1024;
    /** The most stacks one ALL message may announce. */
    static final int MAX_STACKS = 1024;
    // header of an ALL message at most: type byte, entity id and count (two var ints of up to 5 bytes)
    private static final int HEADER_BYTES = 11;
    private static final long WARN_INTERVAL_MS = 10_000L;
    private static long nextWarn;
    private static int suppressedWarnings;

    private StackPackets() {
    }

    /** A packet with one stack, or null if the stack cannot be sent (see {@link #MAX_BYTES}). */
    @Nullable
    public static Packet<?> stack(LivingEntity entity, EffectStack stack) {
        byte[] nbt = encode(entity, stack);
        if (nbt == null) return null;
        FriendlyByteBuf buf = start(STACK, entity);
        buf.writeBytes(nbt);
        return packet(buf);
    }

    public static Packet<?> removed(LivingEntity entity, UUID stackId) {
        FriendlyByteBuf buf = start(REMOVED, entity);
        buf.writeUUID(stackId);
        return packet(buf);
    }

    /**
     * Every stack of {@code entity}: one ALL message (the client replaces the entity's stacks with it) and, for the
     * stacks that do not fit into it, STACK messages after it.
     */
    public static List<Packet<?>> all(LivingEntity entity, Collection<EffectStack> stacks) {
        List<byte[]> encoded = new ArrayList<>(stacks.size());
        for (EffectStack d : stacks) {
            byte[] nbt = encode(entity, d);
            if (nbt != null) encoded.add(nbt);
        }
        int inAll = 0;
        int size = HEADER_BYTES;
        while (inAll < encoded.size() && inAll < MAX_STACKS && size + encoded.get(inAll).length <= MAX_BYTES) {
            size += encoded.get(inAll).length;
            inAll++;
        }
        List<Packet<?>> packets = new ArrayList<>(1 + encoded.size() - inAll);
        FriendlyByteBuf buf = start(ALL, entity);
        buf.writeVarInt(inAll);
        for (int i = 0; i < inAll; i++) buf.writeBytes(encoded.get(i));
        packets.add(packet(buf));
        for (int i = inAll; i < encoded.size(); i++) {
            FriendlyByteBuf more = start(STACK, entity);
            more.writeBytes(encoded.get(i));
            packets.add(packet(more));
        }
        return packets;
    }

    /**
     * Sends {@code player} every stack of {@code entity}, if the player's client has the stack channel. With
     * {@code evenIfNone} an empty ALL message goes out too (the player's own stacks on joining: the first stack message
     * tells the client that the server has the mod).
     */
    public static void sendAll(ServerPlayer player, LivingEntity entity, boolean evenIfNone) {
        if (player == null || player.connection == null) return; // a fake player without a connection
        List<EffectStack> stacks = StackHolder.of(entity).effectoverload$stacks().all();
        if (!evenIfNone && stacks.isEmpty()) return;
        if (!canReceive(player)) return;
        for (Packet<?> p : all(entity, stacks)) player.connection.send(p);
    }

    /** Has {@code player}'s client the stack channel? True where the loader cannot tell (up to 1.20.1). */
    public static boolean canReceive(ServerPlayer player) {
        try {
            return EffectOverload.platform().canReceiveStacks(player);
        } catch (RuntimeException e) {
            return false; // e.g. a fake player's connection, which the loader does not know
        }
    }

    // The stack's NBT as written into a message, or null (with a warning) if it is too large for one. The owner stays on
    // the server (only stack_same_source reads it): the client loads the stack without one.
    @Nullable
    private static byte[] encode(LivingEntity entity, EffectStack stack) {
        try {
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            CompoundTag tag = stack.save();
            tag.remove(EffectStack.OWNER_TAG);
            buf.writeNbt(tag);
            if (buf.readableBytes() > MAX_BYTES - HEADER_BYTES) {
                warn("A stack of {} on entity {} is not sent to the players: its data ({} bytes) is too large for one "
                    + "packet. The effect still works on the server, but clients do not show this stack.",
                    dev.utherhel.effectoverload.Compat.key(stack.effect()),
                    entity.getId(), buf.readableBytes());
                return null;
            }
            byte[] bytes = new byte[buf.readableBytes()];
            buf.readBytes(bytes);
            return bytes;
        } catch (RuntimeException e) {
            warn("A stack on entity {} could not be prepared for sending and is not sent to the players: {}. The effect "
                + "still works on the server, but clients do not show this stack.", entity.getId(), LogText.reason(e));
            LogText.debug("the stack that could not be sent", e);
            return null;
        }
    }

    // A heap buffer: nothing to release, the garbage collector frees it with the packet that holds it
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

    /** Logs a warning about the stack packets, at most one every 10 seconds (a broken packet may come every tick). */
    public static synchronized void warn(String message, Object... args) {
        long now = System.currentTimeMillis();
        if (now < nextWarn) {
            suppressedWarnings++;
            return;
        }
        nextWarn = now + WARN_INTERVAL_MS;
        if (suppressedWarnings > 0) {
            EffectOverload.LOGGER.warn("({} more warnings about stack updates were not logged, at most one is logged every "
                + "10 seconds)", suppressedWarnings);
            suppressedWarnings = 0;
        }
        EffectOverload.LOGGER.warn(message, args);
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

        /** Reads a message; throws on a broken one (see {@link #tryRead}). */
        public static Message read(FriendlyByteBuf buf) {
            byte type = buf.readByte();
            int entity = buf.readVarInt();
            List<CompoundTag> stacks = new ArrayList<>();
            UUID removed = null;
            if (type == REMOVED) {
                removed = buf.readUUID();
            } else if (type == STACK) {
                stacks.add(readNbt(buf));
            } else if (type == ALL) {
                int n = buf.readVarInt();
                if (n < 0 || n > MAX_STACKS || n > buf.readableBytes()) {
                    throw new IllegalArgumentException("bad stack count " + n);
                }
                for (int i = 0; i < n; i++) stacks.add(readNbt(buf));
            } else {
                throw new IllegalArgumentException("unknown message type " + type);
            }
            return new Message(type, entity, stacks, removed);
        }

        /** Reads a message, or returns null (with a warning) if it is broken. */
        @Nullable
        public static Message tryRead(FriendlyByteBuf buf) {
            try {
                return read(buf);
            } catch (Exception e) {
                warn("A stack update from the server could not be read and was ignored: {}. This usually means that the "
                    + "client and the server have different versions of Effect Overload: install the same version on both.",
                    LogText.reason(e));
                LogText.debug("the stack update that could not be read", e);
                return null;
            }
        }

        @Nullable
        public static Message tryRead(byte[] bytes) {
            return tryRead(new FriendlyByteBuf(Unpooled.wrappedBuffer(bytes)));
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
