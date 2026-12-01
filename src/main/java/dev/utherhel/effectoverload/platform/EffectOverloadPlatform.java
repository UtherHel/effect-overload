package dev.utherhel.effectoverload.platform;

import java.nio.file.Path;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * What differs between the loaders. Forge fires its mob effect events from the {@code LivingEntity} methods Effect Overload
 * takes over, so Effect Overload has to fire them itself; Fabric has no such events.
 */
public interface EffectOverloadPlatform {
    EffectOverloadPlatform NONE = new EffectOverloadPlatform() {
    };

    /** Where config/effect_overload.json lives. */
    default Path configDir() {
        return java.nio.file.Paths.get("config");
    }

    /** A stack is about to be added or to refresh {@code old} (Forge: {@code MobEffectEvent.Added}). */
    default void onAdded(LivingEntity entity, @Nullable MobEffectInstance old, MobEffectInstance added, @Nullable Entity source) {
    }

    /** May every stack of {@code effect} be removed (Forge: cancelable {@code MobEffectEvent.Remove})? */
    default boolean mayRemove(LivingEntity entity, MobEffect effect) {
        return true;
    }

    /** May this stack be removed (Forge: cancelable {@code MobEffectEvent.Remove})? */
    default boolean mayRemove(LivingEntity entity, MobEffectInstance instance) {
        return true;
    }

    /** A stack ran out (Forge: {@code MobEffectEvent.Expired}). */
    default void onExpired(LivingEntity entity, MobEffectInstance instance) {
    }

    /**
     * From 1.20.2: the packet that carries a stack message ({@code buf}, unread), or null for the vanilla custom payload
     * packet (Forge sends it through its own network channel instead).
     */
    @Nullable
    default Packet<?> stackPacket(FriendlyByteBuf buf) {
        return null;
    }

    /**
     * Has the player's client the stack channel? From 1.20.2 the loaders know which channels the client registered; up
     * to 1.20.1 the packets are plain vanilla payloads and every player gets them.
     */
    default boolean canReceiveStacks(ServerPlayer player) {
        return true;
    }
}
