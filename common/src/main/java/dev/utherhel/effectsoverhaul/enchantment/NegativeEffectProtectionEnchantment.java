package dev.utherhel.effectsoverhaul.enchantment;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;

/**
 * Armor enchantment that grants a chance to avoid HARMFUL mob effects.
 * <p>
 * Per-armor-piece contribution scales linearly with level and slot count so that a
 * full set of {@code IV} sums to ~50%. With 4 armor pieces and {@link #getMaxLevel()
 * max level 4} the total enchantment "weight" caps at 16 units — see
 * {@link NegativeEffectProtectionContribution#PER_LEVEL_PER_SLOT}.
 */
public class NegativeEffectProtectionEnchantment extends Enchantment {

    public NegativeEffectProtectionEnchantment(Rarity rarity) {
        super(rarity, EnchantmentCategory.ARMOR,
                new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET});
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
        return this.getMinCost(level) + 12;
    }

    @Override
    protected boolean checkCompatibility(Enchantment other) {
        return super.checkCompatibility(other);
    }
}
