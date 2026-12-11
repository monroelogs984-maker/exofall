package com.bromax.exofall.item;

import com.bromax.exofall.config.ExofallConfig;
import com.google.common.collect.Multimap;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.translation.I18n;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

public class ExofallArmorItem extends ItemArmor {
    /** Per-slot ids for the extra modifiers (feet, legs, chest, head). */
    private static final UUID[] KNOCKBACK = {UUID.fromString("8a1f0c55-61b4-4a3e-9c1e-0f6b2a7d1101"), UUID.fromString("8a1f0c55-61b4-4a3e-9c1e-0f6b2a7d1102"),
            UUID.fromString("8a1f0c55-61b4-4a3e-9c1e-0f6b2a7d1103"), UUID.fromString("8a1f0c55-61b4-4a3e-9c1e-0f6b2a7d1104")};
    private static final UUID[] SLOW = {UUID.fromString("8a1f0c55-61b4-4a3e-9c1e-0f6b2a7d1201"), UUID.fromString("8a1f0c55-61b4-4a3e-9c1e-0f6b2a7d1202"),
            UUID.fromString("8a1f0c55-61b4-4a3e-9c1e-0f6b2a7d1203"), UUID.fromString("8a1f0c55-61b4-4a3e-9c1e-0f6b2a7d1204")};

    private final ArmorSet set;

    public ExofallArmorItem(ArmorSet set, EntityEquipmentSlot slot) {
        super(set.material(), 0, slot);
        this.set = set;
    }

    public ArmorSet set() {
        return set;
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.EPIC;
    }

    @Override
    public Multimap<String, AttributeModifier> getAttributeModifiers(EntityEquipmentSlot slot, ItemStack stack) {
        Multimap<String, AttributeModifier> m = super.getAttributeModifiers(slot, stack);
        if (slot != armorType) return m;
        double mult = ExofallConfig.GEAR_ARMOR_MULTIPLIER;
        if (mult != 1.0) {   // config: scale armour and toughness
            for (String key : new String[]{SharedMonsterAttributes.ARMOR.getName(), SharedMonsterAttributes.ARMOR_TOUGHNESS.getName()}) {
                java.util.List<AttributeModifier> scaled = new java.util.ArrayList<>();
                for (AttributeModifier a : m.get(key)) scaled.add(new AttributeModifier(a.getID(), a.getName(), a.getAmount() * mult, a.getOperation()));
                m.removeAll(key);
                m.putAll(key, scaled);
            }
        }
        int i = slot.getIndex();
        if (set.getKnockbackResistance() > 0) {
            m.put(SharedMonsterAttributes.KNOCKBACK_RESISTANCE.getName(), new AttributeModifier(KNOCKBACK[i], "Armor knockback resistance", set.getKnockbackResistance(), 0));
        }
        if (set == ArmorSet.ANCIENTSTONE && ExofallConfig.ANCIENTSTONE_SLOW > 0) {
            m.put(SharedMonsterAttributes.MOVEMENT_SPEED.getName(), new AttributeModifier(SLOW[i], "Ancientstone weight", -ExofallConfig.ANCIENTSTONE_SLOW, 2));
        }
        return m;
    }

    /** How many pieces of {@code set} the entity wears. */
    public static int worn(EntityLivingBase e, ArmorSet set) {
        int n = 0;
        for (ItemStack s : e.getArmorInventoryList()) if (s.getItem() instanceof ExofallArmorItem && ((ExofallArmorItem) s.getItem()).set == set) n++;
        return n;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void addInformation(ItemStack stack, @Nullable World world, List<String> lines, ITooltipFlag flag) {
        lines.add(TextFormatting.GRAY + I18n.translateToLocal("item.exofall." + set.id + ".perk"));
    }
}
