package com.bromax.exofall.item;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.translation.I18n;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * Armour for a tamed meteor bug, one per meteor armour set. Any of the eight pets can wear any of them (right-click with
 * it; shears take it off). Pets wear it in the chest slot: the armour values come from the modifiers below and the drop
 * on death from vanilla equipment drops; the small perks live in entity/mob/pet/PetEvents and PetGoals. Never wears out.
 * A plain item, so players can't put it on themselves.
 */
public class BugArmorItem extends Item {
    private static final UUID ARMOR = UUID.fromString("3c0b7a5e-2f1d-4a86-b0c4-9b6e8f1a2201");
    private static final UUID TOUGHNESS = UUID.fromString("3c0b7a5e-2f1d-4a86-b0c4-9b6e8f1a2202");
    private static final UUID KNOCKBACK = UUID.fromString("3c0b7a5e-2f1d-4a86-b0c4-9b6e8f1a2203");

    private final ArmorSet set;

    public BugArmorItem(ArmorSet set) {
        this.set = set;
        setMaxStackSize(1);
    }

    public ArmorSet set() {
        return set;
    }

    public SoundEvent getEquipSound() {
        return set.getEquipSound();
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.RARE;
    }

    @Override
    public Multimap<String, AttributeModifier> getAttributeModifiers(EntityEquipmentSlot slot, ItemStack stack) {
        Multimap<String, AttributeModifier> m = HashMultimap.create();
        if (slot != EntityEquipmentSlot.CHEST) return m;
        m.put(SharedMonsterAttributes.ARMOR.getName(), new AttributeModifier(ARMOR, "Bug armour", set.getDefenseForSlot(EntityEquipmentSlot.CHEST) * com.bromax.exofall.config.ExofallConfig.GEAR_ARMOR_MULTIPLIER, 0));
        m.put(SharedMonsterAttributes.ARMOR_TOUGHNESS.getName(), new AttributeModifier(TOUGHNESS, "Bug armour toughness", set.getToughness() * com.bromax.exofall.config.ExofallConfig.GEAR_ARMOR_MULTIPLIER, 0));
        if (set.getKnockbackResistance() > 0) {
            m.put(SharedMonsterAttributes.KNOCKBACK_RESISTANCE.getName(), new AttributeModifier(KNOCKBACK, "Bug armour knockback", set.getKnockbackResistance(), 0));
        }
        return m;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void addInformation(ItemStack stack, @Nullable World world, List<String> lines, ITooltipFlag flag) {
        lines.add(TextFormatting.GRAY + I18n.translateToLocal("item.exofall.bug_armour.desc"));
        lines.add(TextFormatting.GRAY + I18n.translateToLocal("item.exofall." + set.id + "_bug_armour.perk"));
    }
}
