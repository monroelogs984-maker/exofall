package com.bromax.exofall.block.shape;

import net.minecraft.block.BlockPressurePlate;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;

public class ExoPressurePlate extends BlockPressurePlate {
    public ExoPressurePlate() {
        super(Material.WOOD, Sensitivity.EVERYTHING);
        setHardness(0.5F);
        setSoundType(SoundType.WOOD);
    }
}
