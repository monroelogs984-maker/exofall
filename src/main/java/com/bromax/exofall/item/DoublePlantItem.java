package com.bromax.exofall.item;

import com.bromax.exofall.block.AlienDoublePlantBlock;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Places a two-tall alien plant only where both halves fit. */
public class DoublePlantItem extends ItemBlock {
    public DoublePlantItem(AlienDoublePlantBlock block) {
        super(block);
    }

    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, BlockPos pos, EnumFacing side,
                                float hx, float hy, float hz, IBlockState newState) {
        if (!world.isAirBlock(pos.up()) && !world.getBlockState(pos.up()).getBlock().isReplaceable(world, pos.up())) return false;
        return super.placeBlockAt(stack, player, world, pos, side, hx, hy, hz, newState);
    }
}
