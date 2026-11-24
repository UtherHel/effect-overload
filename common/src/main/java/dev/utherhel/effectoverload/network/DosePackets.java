package dev.utherhel.effectoverload.network;

import dev.utherhel.effectoverload.EffectOverload;
import dev.utherhel.effectoverload.dose.Dose;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/**
 * Server to client: every living entity's doses (the client needs all of them, not just the strongest per effect, for
 * the HUD and for mods that read {@code getActiveEffects()}). A dose travels as its NBT, so hidden effects, factor
 * data and Forge's curative items arrive as well. Vanilla's own effect packets are dropped on both sides.
 */
public final class DosePackets {
    public static final ResourceLocation DOSE = EffectOverload.id("dose");
    public static final ResourceLocation REMOVED = EffectOverload.id("dose_removed");
    public static final ResourceLocation ALL = EffectOverload.id("doses");

    private DosePackets() {
    }

    public static Packet<?> dose(LivingEntity entity, Dose dose) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(entity.getId());
        buf.writeNbt(dose.save());
        return new ClientboundCustomPayloadPacket(DOSE, buf);
    }

    public static Packet<?> removed(LivingEntity entity, UUID doseId) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(entity.getId());
        buf.writeUUID(doseId);
        return new ClientboundCustomPayloadPacket(REMOVED, buf);
    }

    public static Packet<?> all(LivingEntity entity, Collection<Dose> doses) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(entity.getId());
        buf.writeVarInt(doses.size());
        for (Dose d : doses) buf.writeNbt(d.save());
        return new ClientboundCustomPayloadPacket(ALL, buf);
    }

    /** A decoded packet, read on the network thread and applied on the client thread. */
    public record Message(ResourceLocation type, int entityId, List<CompoundTag> doses, UUID removed) {
        public static Message read(ResourceLocation type, FriendlyByteBuf buf) {
            int entity = buf.readVarInt();
            List<CompoundTag> doses = new ArrayList<>();
            UUID removed = null;
            if (type.equals(REMOVED)) {
                removed = buf.readUUID();
            } else if (type.equals(DOSE)) {
                doses.add(buf.readNbt());
            } else {
                int n = buf.readVarInt();
                for (int i = 0; i < n; i++) doses.add(buf.readNbt());
            }
            return new Message(type, entity, doses, removed);
        }
    }
}
