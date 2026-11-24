package dev.utherhel.effectoverload;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
//? if >=1.20.5 {
/*import net.minecraft.core.Holder;
import net.minecraft.nbt.NbtOps;
*///?}
//? if >=1.21.9 {
/*import net.minecraft.network.protocol.game.ClientGamePacketListener;
*///?}

/**
 * The vanilla calls that differ between the Minecraft versions Effect Overload supports, in one place (Stonecutter
 * conditions; the active version decides which branch is uncommented). The rest of the mod works with plain
 * {@link MobEffect} and {@link Attribute} values: {@code ref(...)} turns one into what that version's vanilla methods
 * take (the value itself up to 1.20.4, its registry holder from 1.20.5), so the call sites need no conditions.
 */
public final class Compat {
    private Compat() {
    }

    /* ---------------------------------------------------------------- effects */

    public static MobEffect effect(MobEffectInstance instance) {
        //? if >=1.20.5 {
        /*return instance.getEffect().value();
        *///?} else {
        return instance.getEffect();
        //?}
    }

    //? if >=1.20.5 {
    /*public static Holder<MobEffect> ref(MobEffect effect) {
        return BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect);
    }

    public static Holder<Attribute> ref(Attribute attribute) {
        return BuiltInRegistries.ATTRIBUTE.wrapAsHolder(attribute);
    }
    *///?} else {
    public static MobEffect ref(MobEffect effect) {
        return effect;
    }

    public static Attribute ref(Attribute attribute) {
        return attribute;
    }
    //?}

    @Nullable
    public static ResourceLocation key(MobEffect effect) {
        return BuiltInRegistries.MOB_EFFECT.getKey(effect);
    }

    @Nullable
    public static MobEffect effect(ResourceLocation id) {
        //? if >=1.21.2 {
        /*return BuiltInRegistries.MOB_EFFECT.getValue(id);
        *///?} else {
        return BuiltInRegistries.MOB_EFFECT.get(id);
        //?}
    }

    /** One tick of a dose; false when it ran out (server side, the client waits for the server's word). */
    public static boolean tick(MobEffectInstance instance, LivingEntity entity, Runnable onUpdate) {
        //? if >=1.21.5 {
        /*if (entity.level() instanceof ServerLevel) return instance.tickServer((ServerLevel) entity.level(), entity, onUpdate);
        instance.tickClient();
        return true;
        *///?} else {
        return instance.tick(entity, onUpdate);
        //?}
    }

    /** The instance as NBT, with everything it carries (hidden weaker effect, factor data, Forge's curative items). */
    public static CompoundTag save(MobEffectInstance instance) {
        //? if >=1.20.5 {
        /*Tag tag = MobEffectInstance.CODEC.encodeStart(NbtOps.INSTANCE, instance).result().orElse(null);
        return tag instanceof CompoundTag ? (CompoundTag) tag : new CompoundTag();
        *///?} else {
        CompoundTag tag = instance.save(new CompoundTag());
        // numeric effect ids shift between game sessions with other mods; keep the name too
        tag.putString("effect_overload:effect", String.valueOf(key(instance.getEffect())));
        return tag;
        //?}
    }

    @Nullable
    public static MobEffectInstance load(CompoundTag tag) {
        //? if >=1.20.5 {
        /*return MobEffectInstance.CODEC.parse(NbtOps.INSTANCE, tag).result().orElse(null);
        *///?} else {
        String name = string(tag, "effect_overload:effect");
        if (name != null) {
            ResourceLocation id = ResourceLocation.tryParse(name);
            MobEffect effect = id == null ? null : effect(id);
            if (effect == null) return null; // the mod that added it is gone
            tag = tag.copy();
            tag.putInt("Id", BuiltInRegistries.MOB_EFFECT.getId(effect));
        }
        return MobEffectInstance.load(tag);
        //?}
    }

    /** A copy of {@code instance} lasting {@code duration} ticks, through NBT so it keeps everything it carries. */
    public static MobEffectInstance withDuration(MobEffectInstance instance, int duration) {
        CompoundTag tag = save(instance);
        //? if >=1.20.2 {
        /*tag.putInt("duration", duration);
        *///?} else {
        tag.putInt("Duration", duration);
        //?}
        MobEffectInstance copy = load(tag);
        return copy == null ? instance : copy;
    }

    /* ---------------------------------------------------------------- world */

    public static Level level(Entity entity) {
        return entity.level();
    }

    public static boolean clientSide(Entity entity) {
        return level(entity).isClientSide();
    }

    public static int invulnerableTime(Entity entity) {
        //? if >=26.3 {
        /*return entity.getInvulnerableTime();
        *///?} else {
        return entity.invulnerableTime;
        //?}
    }

    public static void setInvulnerableTime(Entity entity, int ticks) {
        //? if >=26.3 {
        /*entity.setInvulnerableTime(ticks);
        *///?} else {
        entity.invulnerableTime = ticks;
        //?}
    }

    /** To every player tracking {@code entity}, and to the entity itself if it is a player. */
    @SuppressWarnings("unchecked")
    public static void broadcast(Entity entity, Packet<?> packet) {
        if (!(level(entity) instanceof ServerLevel)) return;
        ServerLevel level = (ServerLevel) level(entity);
        //? if >=1.21.9 {
        /*level.getChunkSource().sendToTrackingPlayersAndSelf(entity, (Packet<? super ClientGamePacketListener>) packet);
        *///?} else {
        level.getChunkSource().broadcastAndSend(entity, packet);
        //?}
    }

    /* ---------------------------------------------------------------- ids and NBT */

    public static ResourceLocation id(String namespace, String path) {
        //? if >=1.21 {
        /*return ResourceLocation.fromNamespaceAndPath(namespace, path);
        *///?} else {
        return new ResourceLocation(namespace, path);
        //?}
    }

    @Nullable
    public static String string(CompoundTag tag, String key) {
        //? if >=1.21.5 {
        /*return tag.getString(key).orElse(null);
        *///?} else {
        return tag.contains(key, 8) ? tag.getString(key) : null;
        //?}
    }

    /** UUIDs are kept as strings: the same in every version's NBT. */
    public static void putUuid(CompoundTag tag, String key, UUID id) {
        tag.putString(key, id.toString());
    }

    @Nullable
    public static UUID uuid(CompoundTag tag, String key) {
        String s = string(tag, key);
        if (s == null) return null;
        try {
            return UUID.fromString(s);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public static void putList(CompoundTag tag, String key, List<CompoundTag> list) {
        ListTag out = new ListTag();
        out.addAll(list);
        tag.put(key, out);
    }

    /** The compounds of the list {@code key}, or null when there is no such list. */
    @Nullable
    public static List<CompoundTag> list(CompoundTag tag, String key) {
        //? if >=1.21.5 {
        /*if (!tag.contains(key)) return null;
        ListTag list = tag.getListOrEmpty(key);
        *///?} else {
        if (!tag.contains(key, 9)) return null;
        ListTag list = tag.getList(key, 10);
        //?}
        List<CompoundTag> out = new ArrayList<>(list.size());
        for (Tag t : list) {
            if (t instanceof CompoundTag) out.add((CompoundTag) t);
        }
        return out;
    }
}
