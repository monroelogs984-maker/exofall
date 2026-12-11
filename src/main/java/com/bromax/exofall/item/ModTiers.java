package com.bromax.exofall.item;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.EnumHelper;

/**
 * Tool tiers. Meteor crust (Shellrock) needs pickaxe harvest level 5; the meteoric tier is the only one at 5
 * (diamond is 3), so only it drops the crust. 1.12.2 has no echo shards: the tier repairs with nether stars.
 */
public final class ModTiers {
    public static final Item.ToolMaterial METEORIC = EnumHelper.addToolMaterial("EXOFALL_METEORIC", 5, 3000, 10.0F, 4.0F, 15);

    static {
        METEORIC.setRepairItem(new ItemStack(Items.NETHER_STAR));
    }

    private ModTiers() {}
}
