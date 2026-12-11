package com.bromax.exofall.block.shape;

import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.IBlockState;

public class ExoStairs extends BlockStairs {
    public ExoStairs(IBlockState base) {
        super(base);
        useNeighborBrightness = true;
    }
}
