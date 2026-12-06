package com.bromax.exofall.item;

import com.bromax.exofall.port.Attr;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Armour for a tamed meteor bug, one per meteor armour set. Any of the eight pets can wear any of them (right-click with
 * it; shears take it off). 1.20.1 has no body slot, so pets wear it in the chest slot: the armour values come from the
 * modifiers below and the drop on death from vanilla equipment drops; the small perks live in entity/mob/pet/PetEvents
 * and PetGoals. Never wears out. A plain item, so players can't put it on themselves.
 */
public class BugArmorItem extends Item {
    private final ArmorSet set;
    private final Multimap<Attribute, AttributeModifier> modifiers;

    public BugArmorItem(ArmorSet set, Properties props) {
        super(props);
        this.set = set;
        var b = ImmutableMultimap.<Attribute, AttributeModifier>builder();
        b.put(Attributes.ARMOR, Attr.mod(com.bromax.exofall.Exofall.id("bug_armour"), set.getDefenseForType(ArmorItem.Type.CHESTPLATE), AttributeModifier.Operation.ADDITION));
        b.put(Attributes.ARMOR_TOUGHNESS, Attr.mod(com.bromax.exofall.Exofall.id("bug_armour_toughness"), set.getToughness(), AttributeModifier.Operation.ADDITION));
        if (set.getKnockbackResistance() > 0) {
            b.put(Attributes.KNOCKBACK_RESISTANCE, Attr.mod(com.bromax.exofall.Exofall.id("bug_armour_knockback"), set.getKnockbackResistance(), AttributeModifier.Operation.ADDITION));
        }
        this.modifiers = b.build();
    }

    public ArmorSet set() {
        return set;
    }

    public SoundEvent getEquipSound() {
        return set.getEquipSound();
    }

    @Override
    @SuppressWarnings("deprecation")
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.CHEST ? modifiers : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable net.minecraft.world.level.Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.exofall.bug_armour.desc").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.exofall." + set.id + "_bug_armour.perk").withStyle(ChatFormatting.GRAY));
    }
}
