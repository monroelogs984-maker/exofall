package com.bromax.exofall.block;

import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Dry grass that rattles when something moves through it. Sneaking is silent. */
public class RattlegrassBlock extends AlienPlantBlock {
    public RattlegrassBlock() {
        super(SoundType.PLANT, 0);
    }

    @Override
    public void onEntityCollidedWithBlock(World world, BlockPos pos, IBlockState state, Entity entity) {
        if (world.isRemote || entity.isSneaking() || !BlockUtil.moved(entity, 0.0)) return;
        if (world.getTotalWorldTime() % 10 != (pos.toLong() & 7)) return;
        world.playSound(null, pos, SoundEvents.BLOCK_GRASS_HIT, SoundCategory.BLOCKS, 0.9F, 1.6F + world.rand.nextFloat() * 0.3F);
    }
}
