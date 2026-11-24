package dev.utherhel.effectoverload.mixin.client;

//? if <1.20.2 {
import dev.kikugie.fletching_table.mixin.MixinEnvironment;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * The payload's channel. Its getter is named after the class that 1.21.11 renamed, so Stonecutter's
 * ResourceLocation / Identifier swap would rename the call; the field name is lower case and stays.
 */
@MixinEnvironment(type = MixinEnvironment.Env.CLIENT)
@Mixin(ClientboundCustomPayloadPacket.class)
public interface CustomPayloadPacketAccessor {
    @Accessor("identifier")
    ResourceLocation effectoverload$channel();
}
//?}
