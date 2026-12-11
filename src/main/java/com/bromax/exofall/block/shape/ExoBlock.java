package com.bromax.exofall.block.shape;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;

/** A plain full block with its material, colour, sound, strength and light set up front. */
public class ExoBlock extends Block {
    public ExoBlock(Material mat, MapColor color, SoundType sound, float hardness, float resistance) {
        super(mat, color);
        setHardness(hardness);
        setResistance(resistance);
        setSoundType(sound);
    }

    public ExoBlock light(int level) {
        setLightLevel(level / 15.0F);
        return this;
    }

    public ExoBlock tool(String tool, int level) {
        setHarvestLevel(tool, level);
        return this;
    }
}
