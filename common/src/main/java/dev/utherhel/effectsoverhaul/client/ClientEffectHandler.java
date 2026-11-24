package dev.utherhel.effectsoverhaul.client;

import dev.utherhel.effectsoverhaul.effect.ParallelEffectsAccess;
import dev.utherhel.effectsoverhaul.effect.ParallelEffectsHolder;
import dev.utherhel.effectsoverhaul.network.EffectPackets;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Applies incoming parallel-effect custom payloads to the local {@link LivingEntity}
 * holder on the client. All hand-offs from the network thread are bounced through the
 * client thread via {@link Minecraft#execute(Runnable)} for thread safety.
 *
 * <p>The client trusts the server-supplied {@code tickAge} value and inserts instances
 * verbatim through {@link ParallelEffectsHolder#addRaw}, since recomputing the offset
 * would desync the client's tick schedule from the server.
 */
@Environment(EnvType.CLIENT)
public final class ClientEffectHandler {

    private ClientEffectHandler() {}

    public static void handleAddOrUpdate(ClientPacketListener listener, EffectPackets.AddOrUpdatePayload payload, boolean isUpdate) {
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> {
            ClientLevel level = client.level;
            if (level == null) return;
            Entity entity = level.getEntity(payload.entityId());
            if (!(entity instanceof LivingEntity living)) return;

            ParallelEffectsHolder holder = ParallelEffectsAccess.of(living).effectsoverhaul$getHolder();
            holder.removeById(payload.instanceId());
            holder.addRaw(EffectPackets.toInstance(payload));
            ParallelEffectsAccess.of(living).effectsoverhaul$setEffectsDirty(true);
        });
    }

    public static void handleRemove(ClientPacketListener listener, EffectPackets.RemovePayload payload) {
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> {
            ClientLevel level = client.level;
            if (level == null) return;
            Entity entity = level.getEntity(payload.entityId());
            if (!(entity instanceof LivingEntity living)) return;

            ParallelEffectsHolder holder = ParallelEffectsAccess.of(living).effectsoverhaul$getHolder();
            holder.removeById(payload.instanceId());
            ParallelEffectsAccess.of(living).effectsoverhaul$setEffectsDirty(true);
        });
    }

    public static void handleSyncAll(ClientPacketListener listener, EffectPackets.SyncAllPayload payload) {
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> {
            ClientLevel level = client.level;
            if (level == null) return;
            Entity entity = level.getEntity(payload.entityId);
            if (!(entity instanceof LivingEntity living)) return;

            ParallelEffectsHolder holder = ParallelEffectsAccess.of(living).effectsoverhaul$getHolder();
            holder.removeAll();
            for (EffectPackets.AddOrUpdatePayload p : payload.entries) {
                holder.addRaw(EffectPackets.toInstance(p));
            }
            ParallelEffectsAccess.of(living).effectsoverhaul$setEffectsDirty(true);
        });
    }
}
