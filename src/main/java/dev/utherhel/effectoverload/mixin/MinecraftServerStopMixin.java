package dev.utherhel.effectoverload.mixin;

import dev.utherhel.effectoverload.config.EffectOverloadSettings;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A stopped server (a dedicated one, or the integrated server of a single-player world) leaves no effect settings
 * behind: the client and the next world start from the defaults. A mixin rather than the loaders' events, so it is the
 * same hook on Fabric, Forge and NeoForge in every version.
 */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerStopMixin {
    @Inject(method = "stopServer", at = @At("TAIL"))
    private void effectoverload$stopped(CallbackInfo ci) {
        EffectOverloadSettings.reset();
    }
}
