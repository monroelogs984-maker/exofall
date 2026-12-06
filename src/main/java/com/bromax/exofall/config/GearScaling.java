package com.bromax.exofall.config;

import com.bromax.exofall.Exofall;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.ItemAttributeModifierEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Applies the config's gear multipliers: Exofall weapons' attack damage (the whole hit, fist included) and Exofall
 * armour's armour and toughness, and the Ancientstone per-piece slowdown. Done when stacks build their attributes, so a config change applies at once.
 */
@EventBusSubscriber(modid = Exofall.MOD_ID)
public final class GearScaling {
    @SubscribeEvent
    public static void scale(ItemAttributeModifierEvent event) {
        Item item = event.getItemStack().getItem();
        if (!BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(Exofall.MOD_ID)) return;
        boolean weapon = item instanceof SwordItem, armour = item instanceof ArmorItem;
        if (!weapon && !armour) return;
        double dmg = ExofallConfig.GEAR_DAMAGE_MULTIPLIER.get(), arm = ExofallConfig.GEAR_ARMOR_MULTIPLIER.get();
        double slow = -ExofallConfig.ANCIENTSTONE_SLOW.get();
        if (dmg == 1.0 && arm == 1.0 && slow == com.bromax.exofall.item.ExofallArmorItem.ANCIENTSTONE_SLOW) return;
        List<Runnable> changes = new ArrayList<>();
        for (var e : event.getModifiers().entries()) {
            AttributeModifier m = e.getValue();
            var attr = e.getKey();
            double v = m.getAmount();
            if (weapon && attr == Attributes.ATTACK_DAMAGE && m.getOperation() == AttributeModifier.Operation.ADDITION) {
                v = (v + 1) * dmg - 1;   // the base 1 (fist) is part of the hit, so scale the whole hit
            } else if (armour && (attr == Attributes.ARMOR || attr == Attributes.ARMOR_TOUGHNESS)) {
                v = v * arm;
            } else if (armour && attr == Attributes.MOVEMENT_SPEED && m.getName().startsWith("exofall:ancientstone_")) {
                v = slow;
            } else continue;
            AttributeModifier scaled = new AttributeModifier(m.getId(), m.getName(), v, m.getOperation());
            changes.add(() -> {
                event.removeModifier(attr, m);
                event.addModifier(attr, scaled);
            });
        }
        changes.forEach(Runnable::run);
    }

    private GearScaling() {}
}
