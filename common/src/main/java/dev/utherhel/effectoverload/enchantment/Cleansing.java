package dev.utherhel.effectoverload.enchantment;

import dev.utherhel.effectoverload.EffectOverload;
import dev.utherhel.effectoverload.attribute.EffectOverloadAttributes;
import java.util.UUID;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * Cleansing (armour, I-IV): harmful effects last 3.125% shorter per level per piece, a full set of IV halves them. Kept
 * as one modifier per armour slot on {@code effect_overload:harmful_effect_duration}, updated when the equipment changes.
 */
public final class Cleansing extends Enchantment {
    public static final double PER_LEVEL = -0.5D / 16.0D;
    public static Cleansing instance;

    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final UUID[] MODIFIERS = {
        UUID.fromString("3b1d8a7c-1d2c-4f0a-9c0e-5e0d2a3b4c50"), UUID.fromString("3b1d8a7c-1d2c-4f0a-9c0e-5e0d2a3b4c51"),
        UUID.fromString("3b1d8a7c-1d2c-4f0a-9c0e-5e0d2a3b4c52"), UUID.fromString("3b1d8a7c-1d2c-4f0a-9c0e-5e0d2a3b4c53")};

    private Cleansing() {
        super(Rarity.UNCOMMON, EnchantmentCategory.ARMOR, SLOTS);
    }

    public static synchronized void register() {
        if (instance != null) return;
        instance = Registry.register(BuiltInRegistries.ENCHANTMENT, EffectOverload.id("cleansing"), new Cleansing());
    }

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

    /** Brings the per-slot modifiers in line with the worn armour. */
    public static void update(LivingEntity entity) {
        AttributeInstance attr = entity.getAttribute(EffectOverloadAttributes.duration(MobEffectCategory.HARMFUL));
        if (attr == null || instance == null) return;
        for (int i = 0; i < SLOTS.length; i++) {
            ItemStack stack = entity.getItemBySlot(SLOTS[i]);
            int level = stack.getItem() instanceof ArmorItem ? EnchantmentHelper.getItemEnchantmentLevel(instance, stack) : 0;
            double amount = PER_LEVEL * level;
            AttributeModifier current = attr.getModifier(MODIFIERS[i]);
            if (current != null && current.getAmount() == amount) continue;
            if (current != null) attr.removeModifier(MODIFIERS[i]);
            if (level > 0) {
                attr.addPermanentModifier(new AttributeModifier(MODIFIERS[i], "effect_overload:cleansing/" + SLOTS[i].getName(),
                    amount, AttributeModifier.Operation.ADDITION));
            }
        }
    }
}
