package dev.utherhel.effectsoverhaul.mixin;

import net.minecraft.server.level.ServerEntity;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Accessor mixin for the private {@code entity} field of {@link ServerEntity}. */
@Mixin(ServerEntity.class)
public interface ServerEntityAccessor {
    @Accessor("entity")
    Entity effectsoverhaul$entity();
}
