package dev.utherhel.effectsoverhaul.enchantment;

import dev.utherhel.effectsoverhaul.attribute.EffectsOverhaulAttributes;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.UUID;

/**
 * Synchronises {@code effects_duration.harmful} attribute modifiers contributed by the
 * {@code negative_effect_protection} enchantment.
 *
 * <p>Per-slot contribution caps at level IV with a value of {@code -0.125} per slot,
 * so a full set of IV totals {@code -0.5}. Combined with the attribute's default
 * {@code 1.0} this gives a final harmful-duration multiplier of {@code 0.5}.
 *
 * <p>This is reconciled every entity tick from the {@code LivingEntityMixin} so the
 * modifiers always reflect the currently-equipped armor without spawning per-effect
 * fix-up code paths.
 */
public final class NegativeEffectProtectionContribution {

    /** {@code -0.5 / 4 slots} per slot at max level (IV). */
    public static final double PER_LEVEL_PER_SLOT = -0.5D / 16.0D;

    /** Stable per-slot UUIDs for the attribute modifiers we manage. */
    private static final UUID UUID_HEAD  = UUID.fromString("3b1d8a7c-1d2c-4f0a-9c0e-5e0d2a3b4c50");
    private static final UUID UUID_CHEST = UUID.fromString("3b1d8a7c-1d2c-4f0a-9c0e-5e0d2a3b4c51");
    private static final UUID UUID_LEGS  = UUID.fromString("3b1d8a7c-1d2c-4f0a-9c0e-5e0d2a3b4c52");
    private static final UUID UUID_FEET  = UUID.fromString("3b1d8a7c-1d2c-4f0a-9c0e-5e0d2a3b4c53");

    private NegativeEffectProtectionContribution() {}

    /** Reconcile attribute modifiers for all four armor slots on the given entity. */
    public static void sync(LivingEntity entity) {
        if (!EffectsOverhaulEnchantments.isRegistered()) {
            return;
        }
        AttributeMap attributes = entity.getAttributes();
        AttributeInstance instance = attributes.getInstance(
                EffectsOverhaulAttributes.effectsDuration(MobEffectCategory.HARMFUL));
        if (instance == null) {
            return;
        }
        applyForSlot(entity, instance, EquipmentSlot.HEAD,  UUID_HEAD);
        applyForSlot(entity, instance, EquipmentSlot.CHEST, UUID_CHEST);
        applyForSlot(entity, instance, EquipmentSlot.LEGS,  UUID_LEGS);
        applyForSlot(entity, instance, EquipmentSlot.FEET,  UUID_FEET);
    }

    private static void applyForSlot(LivingEntity entity, AttributeInstance instance, EquipmentSlot slot, UUID modifierId) {
        ItemStack stack = entity.getItemBySlot(slot);
        int level = 0;
        if (!stack.isEmpty() && stack.getItem() instanceof ArmorItem) {
            level = EnchantmentHelper.getItemEnchantmentLevel(
                    EffectsOverhaulEnchantments.negativeEffectProtection(), stack);
        }
        AttributeModifier existing = instance.getModifier(modifierId);
        if (level <= 0) {
            if (existing != null) {
                instance.removeModifier(modifierId);
            }
            return;
        }
        double desired = PER_LEVEL_PER_SLOT * level;
        if (existing != null && Math.abs(existing.getAmount() - desired) < 1.0E-6D) {
            return;
        }
        if (existing != null) {
            instance.removeModifier(modifierId);
        }
        instance.addPermanentModifier(new AttributeModifier(
                modifierId,
                "effects_overhaul.negative_effect_protection." + slot.getName(),
                desired,
                AttributeModifier.Operation.ADDITION));
    }
}
