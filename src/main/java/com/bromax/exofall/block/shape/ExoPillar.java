package com.bromax.exofall.block.shape;

import net.minecraft.block.BlockRotatedPillar;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

/** Log, wood or pillar with an axis (same states as 1.13+: axis=x|y|z). */
public class ExoPillar extends BlockRotatedPillar {
    private final boolean wood;

    public ExoPillar(Material mat, MapColor color, SoundType sound, float hardness, float resistance, boolean wood) {
        super(mat, color);
        this.wood = wood;
        setHardness(hardness);
        setResistance(resistance);
        setSoundType(sound);
        if (wood) setHarvestLevel("axe", 0);
    }

    @Override
    public boolean canSustainLeaves(IBlockState state, IBlockAccess world, BlockPos pos) {
        return wood;
    }

    @Override
    public boolean isWood(IBlockAccess world, BlockPos pos) {
        return wood;
    }

    @Override
    public int getFlammability(IBlockAccess world, BlockPos pos, net.minecraft.util.EnumFacing face) {
        return wood ? 5 : 0;
    }

    @Override
    public int getFireSpreadSpeed(IBlockAccess world, BlockPos pos, net.minecraft.util.EnumFacing face) {
        return wood ? 5 : 0;
    }
}
