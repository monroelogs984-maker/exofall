package com.bromax.exofall.item;

import com.bromax.exofall.Exofall;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.ForgeTier;

/**
 * Tool tiers. Meteor crust is in {@link #NEEDS_METEORIC_TOOL}; the meteoric tier is sorted above netherite in Forge's
 * TierSortingRegistry and owns that tag, so only the meteoric tier drops it.
 */
public final class ModTiers {
    public static final TagKey<Block> NEEDS_METEORIC_TOOL = TagKey.create(Registries.BLOCK, Exofall.id("needs_meteoric_tool"));

    /** One step above netherite (2031 uses, speed 9, +4 damage, enchant 15). Placeholder numbers until gear balancing. */
    public static final Tier METEORIC = net.minecraftforge.common.TierSortingRegistry.registerTier(
            new ForgeTier(5, 3000, 10.0F, 4.0F, 15, NEEDS_METEORIC_TOOL, () -> Ingredient.of(Items.ECHO_SHARD)),
            Exofall.id("meteoric"), java.util.List.of(net.minecraft.world.item.Tiers.NETHERITE), java.util.List.of());

    private ModTiers() {}
}
