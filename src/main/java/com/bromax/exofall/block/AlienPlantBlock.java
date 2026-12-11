package com.bromax.exofall.block;

import com.bromax.exofall.registry.ModTags;
import net.minecraft.block.BlockBush;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

/** A small plant that only grows on meteor soil ({@link ModTags#ALIEN_SOIL}). */
public class AlienPlantBlock extends BlockBush {
    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(0.125, 0, 0.125, 0.875, 0.8125, 0.875);

    public AlienPlantBlock(SoundType sound, int light) {
        super(Material.PLANTS);
        setSoundType(sound);
        setLightLevel(light / 15.0F);
    }

    @Override
    protected boolean canSustainBush(IBlockState state) {
        return ModTags.ALIEN_SOIL.contains(state.getBlock());
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
    }

    @Override
    public boolean isReplaceable(IBlockAccess world, BlockPos pos) {
        return false;
    }
}
