package dev.utherhel.effectoverload.mixin;

//? if >=1.16 <1.17 {
/*import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerResources;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// 1.16 has no getter for the server's data resources (EffectOverloadSettings reads data packs from them).
@Mixin(MinecraftServer.class)
public interface MinecraftServerAccessor {
    @Accessor("resources")
    ServerResources effectoverload$resources();
}
*///?}
