package dev.utherhel.effectoverload.enchantment;

//? if >=1.21 {
/*import dev.utherhel.effectoverload.EffectOverload;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantment;

// Cleansing (armour, I-IV): harmful effects last 3.125% shorter per level per piece, a full set of IV halves them. From
// 1.21 enchantments are data (data/effect_overload/enchantment/cleansing.json): an attribute effect on
// effect_overload:harmful_effect_duration that vanilla applies for the armour being worn.
public final class Cleansing {
    public static final ResourceKey<Enchantment> KEY = ResourceKey.create(Registries.ENCHANTMENT, EffectOverload.id("cleansing"));

    private Cleansing() {
    }

    public static void register() {
    }

    public static void update(LivingEntity entity) {
    }
}
*///?} else {
import dev.utherhel.effectoverload.Compat;
import dev.utherhel.effectoverload.EffectOverload;
import dev.utherhel.effectoverload.attribute.EffectOverloadAttributes;
import dev.utherhel.effectoverload.config.EffectOverloadSettings;
import java.util.UUID;
import net.minecraft.core.Registry;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
//? if >=1.20.5 {
/*import net.minecraft.tags.ItemTags;
*///?} else {
import net.minecraft.world.item.enchantment.EnchantmentCategory;
//?}

/**
 * Cleansing (armour, I-IV): harmful effects last 3.125% shorter per level per piece, a full set of IV halves them
 * ({@code cleansing_per_level} in the settings). Kept as one modifier per armour slot on
 * {@code effect_overload:harmful_effect_duration}, updated when the equipment changes.
 */
public final class Cleansing extends Enchantment {
    public static Cleansing instance;

    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final UUID[] MODIFIERS = {
        UUID.fromString("3b1d8a7c-1d2c-4f0a-9c0e-5e0d2a3b4c50"), UUID.fromString("3b1d8a7c-1d2c-4f0a-9c0e-5e0d2a3b4c51"),
        UUID.fromString("3b1d8a7c-1d2c-4f0a-9c0e-5e0d2a3b4c52"), UUID.fromString("3b1d8a7c-1d2c-4f0a-9c0e-5e0d2a3b4c53")};

    private Cleansing() {
        //? if >=1.20.5 {
        /*super(Enchantment.definition(ItemTags.ARMOR_ENCHANTABLE, 5, 4, Enchantment.dynamicCost(1, 11),
            Enchantment.dynamicCost(13, 11), 2, SLOTS));
        *///?} else {
        super(Rarity.UNCOMMON, EnchantmentCategory.ARMOR, SLOTS);
        //?}
    }

    public static synchronized void register() {
        if (instance != null) return;
        instance = Compat.register(Compat.ENCHANTMENTS, EffectOverload.id("cleansing"), new Cleansing());
    }

    //? if <1.20.5 {
    @Override
    public int getMaxLevel() {
        return 4;
    }

    @Override
    public int getMinCost(int level) {
        return 1 + (level - 1) * 11;
    }

    @Override
    public int getMaxCost(int level) {
        return getMinCost(level) + 12;
    }
    //?}

    /** Brings the per-slot modifiers in line with the worn armour. */
    public static void update(LivingEntity entity) {
        AttributeInstance attr = entity.getAttribute(Compat.ref(EffectOverloadAttributes.duration(MobEffectCategory.HARMFUL)));
        if (attr == null || instance == null) return;
        double perLevel = EffectOverloadSettings.of(entity).cleansingPerLevel;
        for (int i = 0; i < SLOTS.length; i++) {
            ItemStack stack = entity.getItemBySlot(SLOTS[i]);
            int level = stack.getItem() instanceof ArmorItem ? EnchantmentHelper.getItemEnchantmentLevel(instance, stack) : 0;
            double amount = perLevel * level;
            AttributeModifier current = attr.getModifier(MODIFIERS[i]);
            //? if >=1.20.5 {
            /*if (current != null && current.amount() == amount) continue;
            *///?} else {
            if (current != null && current.getAmount() == amount) continue;
            //?}
            if (current != null) attr.removeModifier(MODIFIERS[i]);
            if (level > 0) {
                Compat.addModifier(attr, new AttributeModifier(MODIFIERS[i], "effect_overload:cleansing/" + SLOTS[i].getName(),
                    amount, AttributeModifier.Operation.ADDITION));
            }
        }
    }
}
//?}
