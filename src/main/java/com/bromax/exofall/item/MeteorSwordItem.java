package com.bromax.exofall.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.SwordItem;

/**
 * A meteoric-tier sword that shows exactly {@code damage} attack damage and {@code speed} attack speed (1.20.1's
 * SwordItem only takes whole-number damage, so the main-hand modifiers are built here instead).
 */
public class MeteorSwordItem extends SwordItem {
    private final Multimap<Attribute, AttributeModifier> modifiers;
    private final float shownDamage;

    public MeteorSwordItem(double damage, double speed, Properties props) {
        super(ModTiers.METEORIC, 0, (float) (speed - 4.0), props);
        this.shownDamage = (float) (damage - 1.0);
        this.modifiers = ImmutableMultimap.<Attribute, AttributeModifier>builder()
                .put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", damage - 1.0, AttributeModifier.Operation.ADDITION))
                .put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", speed - 4.0, AttributeModifier.Operation.ADDITION))
                .build();
    }

    @Override
    public float getDamage() {
        return shownDamage;
    }

    @Override
    @SuppressWarnings("deprecation")
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? modifiers : super.getDefaultAttributeModifiers(slot);
    }
}
