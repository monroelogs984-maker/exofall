package com.bromax.exofall.block.shape;

import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;

public class ExoTrapdoor extends BlockTrapDoor {
    public ExoTrapdoor() {
        super(Material.WOOD);
        setHardness(3.0F);
        setSoundType(SoundType.WOOD);
        disableStats();
    }
}
