package dev.utherhel.effectoverload;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
//? if >=1.19.3 {
import net.minecraft.core.registries.BuiltInRegistries;
//?}
//? if <1.21 {
import net.minecraft.world.item.enchantment.Enchantment;
//?}
//? if >=1.20.5 {
/*import net.minecraft.core.Holder;
import net.minecraft.nbt.NbtOps;
*///?}
//? if >=1.16 {
import net.minecraft.network.chat.MutableComponent;
//?}
//? if <1.19 {
/*import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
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
    //? if >=1.19.3 {
    public static final Registry<MobEffect> EFFECTS = BuiltInRegistries.MOB_EFFECT;
    public static final Registry<Attribute> ATTRIBUTES = BuiltInRegistries.ATTRIBUTE;
    //?} else if >=1.16 {
    /*public static final Registry<MobEffect> EFFECTS = Registry.MOB_EFFECT;
    public static final Registry<Attribute> ATTRIBUTES = Registry.ATTRIBUTE;
    *///?} else {
    /*public static final Registry<MobEffect> EFFECTS = Registry.MOB_EFFECT;
    *///?}
    //? if >=1.19.3 <1.21 {
    public static final Registry<Enchantment> ENCHANTMENTS = BuiltInRegistries.ENCHANTMENT;
    //?} else if <1.19.3 {
    /*public static final Registry<Enchantment> ENCHANTMENTS = Registry.ENCHANTMENT;
    *///?}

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
        return EFFECTS.wrapAsHolder(effect);
    }

    public static Holder<Attribute> ref(Attribute attribute) {
        return ATTRIBUTES.wrapAsHolder(attribute);
    }
    *///?} else {
    public static MobEffect ref(MobEffect effect) {
        return effect;
    }

    public static Attribute ref(Attribute attribute) {
        return attribute;
    }
    //?}

    /** Up to 1.16 {@code getCategory} is client-only; the field is read through an accessor there. */
    public static net.minecraft.world.effect.MobEffectCategory category(MobEffect effect) {
        //? if >=1.17 {
        return effect.getCategory();
        //?} else {
        /*return ((dev.utherhel.effectoverload.mixin.MobEffectAccessor) effect).effectoverload$category();
        *///?}
    }

    @Nullable
    public static ResourceLocation key(MobEffect effect) {
        return EFFECTS.getKey(effect);
    }

    @Nullable
    public static MobEffect effect(ResourceLocation id) {
        //? if >=1.21.2 {
        /*return EFFECTS.getValue(id);
        *///?} else {
        return EFFECTS.get(id);
        //?}
    }

    /** One tick of a stack; false when it ran out (server side, the client waits for the server's word). */
    public static boolean tick(MobEffectInstance instance, LivingEntity entity, Runnable onUpdate) {
        //? if >=1.21.5 {
        /*if (entity.level() instanceof ServerLevel) return instance.tickServer((ServerLevel) entity.level(), entity, onUpdate);
        instance.tickClient();
        return true;
        *///?} else if >=1.15.2 {
        return instance.tick(entity, onUpdate);
        //?} else {
        /*int amplifier = instance.getAmplifier();
        boolean alive = instance.tick(entity);
        if (alive && instance.getAmplifier() != amplifier) onUpdate.run(); // a hidden weaker stack took over
        return alive;
        *///?}
    }

    /** Infinite effects came with 1.19.4. */
    public static boolean infinite(MobEffectInstance instance) {
        //? if >=1.19.4 {
        return instance.isInfiniteDuration();
        //?} else {
        /*return false;
        *///?}
    }

    /** Vanilla's {@code addEffect(instance, source)}; up to 1.16 vanilla knows no source. */
    public static boolean addEffect(LivingEntity entity, MobEffectInstance instance, @Nullable Entity source) {
        //? if >=1.17 {
        return entity.addEffect(instance, source);
        //?} else {
        /*return entity.addEffect(instance);
        *///?}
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
            tag.putInt("Id", EFFECTS.getId(effect));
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

    /** A modifier that is saved with the entity (up to 1.15 there is only one kind). */
    public static void addModifier(AttributeInstance attribute, AttributeModifier modifier) {
        //? if >=1.16 {
        attribute.addPermanentModifier(modifier);
        //?} else {
        /*attribute.addModifier(modifier);
        *///?}
    }

    /* ---------------------------------------------------------------- world */

    public static Level level(Entity entity) {
        //? if >=1.20 {
        return entity.level();
        //?} else {
        /*return entity.level;
        *///?}
    }

    public static boolean clientSide(Entity entity) {
        return level(entity).isClientSide();
    }

    /** The hurt cooldown: invulnerableTime, from 26.3 its own damageCooldownTime. */
    public static int invulnerableTime(LivingEntity entity) {
        //? if >=26.3 {
        /*return entity.damageCooldownTime;
        *///?} else {
        return entity.invulnerableTime;
        //?}
    }

    public static void setInvulnerableTime(LivingEntity entity, int ticks) {
        //? if >=26.3 {
        /*entity.damageCooldownTime = ticks;
        *///?} else {
        entity.invulnerableTime = ticks;
        //?}
    }

    /** To every player tracking {@code entity}, and to the entity itself if it is a player; nothing for a null packet. */
    @SuppressWarnings("unchecked")
    public static void broadcast(Entity entity, @Nullable Packet<?> packet) {
        if (packet == null || !(level(entity) instanceof ServerLevel)) return;
        ServerLevel level = (ServerLevel) level(entity);
        //? if >=1.21.9 {
        /*level.getChunkSource().sendToTrackingPlayersAndSelf(entity, (Packet<? super ClientGamePacketListener>) packet);
        *///?} else {
        level.getChunkSource().broadcastAndSend(entity, packet);
        //?}
    }

    /* ---------------------------------------------------------------- data packs */

    /** The server's data (the mods' data and every data pack); a new object after each reload from 1.16. */
    public static ResourceManager serverResources(MinecraftServer server) {
        //? if >=1.17 {
        return server.getResourceManager();
        //?} else if >=1.16 {
        /*return ((dev.utherhel.effectoverload.mixin.MinecraftServerAccessor) server).effectoverload$resources().getResourceManager();
        *///?} else {
        /*return server.getResources();
        *///?}
    }

    /** The text of every copy of the resource {@code id}, the lowest pack first. */
    public static List<String> readAll(ResourceManager resources, ResourceLocation id) {
        List<String> out = new ArrayList<>();
        //? if >=1.19 {
        for (Resource r : resources.getResourceStack(id)) {
            try (InputStream in = r.open()) {
                out.add(text(in));
            } catch (IOException e) {
                dev.utherhel.effectoverload.config.EffectOverloadSettings.unreadable(id, e);
            }
        }
        //?} else {
        /*List<Resource> stack;
        try {
            stack = resources.getResources(id);
        } catch (IOException e) {
            return out; // none in any pack
        }
        for (Resource r : stack) {
            try (Resource res = r; InputStream in = res.getInputStream()) {
                out.add(text(in));
            } catch (IOException e) {
                dev.utherhel.effectoverload.config.EffectOverloadSettings.unreadable(id, e);
            }
        }
        *///?}
        return out;
    }

    private static String text(InputStream in) throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        byte[] chunk = new byte[4096];
        for (int n; (n = in.read(chunk)) > 0; ) buf.write(chunk, 0, n);
        return new String(buf.toByteArray(), StandardCharsets.UTF_8);
    }

    /* ---------------------------------------------------------------- registration */

    /**
     * What Forge before 1.19.3 still has to register in its registry events ({@code [registry, id, value]}): it locks the
     * vanilla registries, while the content is created during vanilla's bootstrap (the default attributes need it).
     */
    public static final List<Object[]> PENDING = new ArrayList<>();

    public static <T, V extends T> V register(Registry<T> registry, ResourceLocation id, V value) {
        //? if forge && <1.19.3 {
        /*PENDING.add(new Object[]{registry, id, value});
        return value;
        *///?} else {
        return Registry.register(registry, id, value);
        //?}
    }

    /* ---------------------------------------------------------------- text, ids and NBT */

    //? if >=1.16 {
    public static MutableComponent text(String key, Object... args) {
    //?} else {
    /*public static Component text(String key, Object... args) {
    *///?}
        //? if >=1.19 {
        return Component.translatable(key, args);
        //?} else {
        /*return new TranslatableComponent(key, args);
        *///?}
    }

    /** {@link #text}, with {@code fallback} shown (1.19.4+) by a client that does not know the key. */
    //? if >=1.16 {
    public static MutableComponent textWithFallback(String key, String fallback, Object... args) {
    //?} else {
    /*public static Component textWithFallback(String key, String fallback, Object... args) {
    *///?}
        //? if >=1.19.4 {
        return Component.translatableWithFallback(key, fallback, args);
        //?} else {
        /*return text(key, args);
        *///?}
    }

    //? if >=1.16 {
    public static MutableComponent literal(String text) {
    //?} else {
    /*public static Component literal(String text) {
    *///?}
        //? if >=1.19 {
        return Component.literal(text);
        //?} else {
        /*return new TextComponent(text);
        *///?}
    }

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
