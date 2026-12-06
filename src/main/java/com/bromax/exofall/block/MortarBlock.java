package com.bromax.exofall.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** A Mortar Mason's quick wall: soft enough to dig through, and it crumbles by itself after a minute. */
public class MortarBlock extends Block {
    private static final int LIFE = 1200;

    public MortarBlock(Properties props) {
        super(props);
    }


    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!level.isClientSide) level.scheduleTick(pos, this, LIFE + level.random.nextInt(100));
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.destroyBlock(pos, false);
    }
}
