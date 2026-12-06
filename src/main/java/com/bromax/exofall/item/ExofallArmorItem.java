package com.bromax.exofall.item;

import com.bromax.exofall.Exofall;
import com.google.common.base.Suppliers;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.function.Supplier;

/** A piece of a meteor {@link ArmorSet}. Set perks live in {@link ArmorEvents}; Ancientstone's slowdown is per piece here. */
public class ExofallArmorItem extends ArmorItem {
    /** Default per-piece slowdown; the live value is config gear.armour.ancientstoneSlowPerPiece (applied in GearScaling). */
    public static final double ANCIENTSTONE_SLOW = -0.025;
    private final ArmorSet set;
    private final Supplier<Multimap<Attribute, AttributeModifier>> modifiers;

    public ExofallArmorItem(ArmorSet set, Type type, Properties props) {
        super(set.material(), type, props);
        this.set = set;
        this.modifiers = Suppliers.memoize(() -> {
            Multimap<Attribute, AttributeModifier> base = super.getDefaultAttributeModifiers(type.getSlot());
            if (set != ArmorSet.ANCIENTSTONE) return base;
            return ImmutableMultimap.<Attribute, AttributeModifier>builder().putAll(base)
                    .put(Attributes.MOVEMENT_SPEED, com.bromax.exofall.port.Attr.mod(Exofall.id("ancientstone_" + type.getName()),
                            ANCIENTSTONE_SLOW, AttributeModifier.Operation.MULTIPLY_TOTAL))
                    .build();
        });
    }

    public ArmorSet set() {
        return set;
    }

    @Override
    @SuppressWarnings("deprecation")
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == type.getSlot() ? modifiers.get() : super.getDefaultAttributeModifiers(slot);
    }

    /** How many pieces of {@code set} the entity wears. */
    public static int worn(LivingEntity e, ArmorSet set) {
        int n = 0;
        for (ItemStack s : e.getArmorSlots()) if (s.getItem() instanceof ExofallArmorItem a && a.set == set) n++;
        return n;
    }

    @Override
    public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable net.minecraft.world.level.Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.exofall." + set.id + ".perk").withStyle(ChatFormatting.GRAY));
    }
}
