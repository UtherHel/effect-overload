package dev.utherhel.effectoverload.mixin;

import dev.utherhel.effectoverload.stack.StackHolder;
import dev.utherhel.effectoverload.network.StackPackets;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A player starting to track a living entity gets all of its stacks (vanilla sends only its effect packets). */
@Mixin(ServerEntity.class)
public abstract class ServerEntityMixin {
    @Shadow @Final private Entity entity;

    @Inject(method = "addPairing", at = @At("RETURN"))
    private void effectoverload$paired(ServerPlayer player, CallbackInfo ci) {
        if (entity instanceof LivingEntity) {
            LivingEntity living = (LivingEntity) entity;
            player.connection.send(StackPackets.all(living, StackHolder.of(living).effectoverload$stacks().all()));
        }
    }
}
