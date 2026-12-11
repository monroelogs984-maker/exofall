package com.bromax.exofall.item;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;

/** A meteoric-tier sword that shows exactly {@code damage} attack damage and {@code speed} attack speed. */
public class MeteorSwordItem extends ItemSword {
    private final double damage, speed;
    private final EnumRarity rarity;

    public MeteorSwordItem(double damage, double speed, EnumRarity rarity) {
        super(ModTiers.METEORIC);
        this.damage = damage;
        this.speed = speed;
        this.rarity = rarity;
    }

    @Override
    public float getAttackDamage() {
        return (float) (damage - 1.0);
    }

    @Override
    public Multimap<String, AttributeModifier> getItemAttributeModifiers(EntityEquipmentSlot slot) {
        Multimap<String, AttributeModifier> m = HashMultimap.create();
        if (slot == EntityEquipmentSlot.MAINHAND) {
            m.put(SharedMonsterAttributes.ATTACK_DAMAGE.getName(), new AttributeModifier(ATTACK_DAMAGE_MODIFIER, "Weapon modifier",
                    damage * com.bromax.exofall.config.ExofallConfig.GEAR_DAMAGE_MULTIPLIER - 1.0, 0));   // the base 1 (fist) is part of the hit, so scale the whole hit
            m.put(SharedMonsterAttributes.ATTACK_SPEED.getName(), new AttributeModifier(ATTACK_SPEED_MODIFIER, "Weapon modifier", speed - 4.0, 0));
        }
        return m;
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return rarity;
    }
}
