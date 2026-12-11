package com.bromax.exofall.item;

import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** A plain item with a rarity colour (1.12.2 sets rarity by overriding). */
public class ExoItem extends Item {
    private final EnumRarity rarity;

    public ExoItem(EnumRarity rarity) {
        this.rarity = rarity;
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return rarity;
    }
}
