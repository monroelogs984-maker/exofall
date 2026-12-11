package com.bromax.exofall.item;

import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemPickaxe;
import net.minecraft.item.ItemStack;

/** The Crustbreaker: the only tool that mines Shellrock (meteor crust). */
public class CrustbreakerItem extends ItemPickaxe {
    public CrustbreakerItem() {
        super(ModTiers.METEORIC);
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.EPIC;
    }
}
