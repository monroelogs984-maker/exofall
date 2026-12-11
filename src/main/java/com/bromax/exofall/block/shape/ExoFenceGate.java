package com.bromax.exofall.block.shape;

import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.SoundType;

public class ExoFenceGate extends BlockFenceGate {
    public ExoFenceGate() {
        super(BlockPlanks.EnumType.OAK);
        setHardness(2.0F);
        setResistance(5.0F);
        setSoundType(SoundType.WOOD);
    }
}
