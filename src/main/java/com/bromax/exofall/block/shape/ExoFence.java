package com.bromax.exofall.block.shape;

import net.minecraft.block.BlockFence;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;

public class ExoFence extends BlockFence {
    public ExoFence(MapColor color) {
        super(Material.WOOD, color);
        setHardness(2.0F);
        setResistance(5.0F);
        setSoundType(SoundType.WOOD);
    }
}
