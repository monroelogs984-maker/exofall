package com.bromax.exofall.block;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * Hangs from a ceiling. Chains (Weepvine, Glowmoss Curtain, Rootlace) can also hang from themselves and are
 * climbable; Lanternpods hang alone.
 */
public class HangingPlantBlock extends Block {
    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(0.1875, 0, 0.1875, 0.8125, 1, 0.8125);
    private static final AxisAlignedBB POD_SHAPE = new AxisAlignedBB(0.25, 0.25, 0.25, 0.75, 1, 0.75);
    private final boolean chain;

    public HangingPlantBlock(SoundType sound, int light, boolean chain) {
        super(Material.PLANTS);
        this.chain = chain;
        setSoundType(sound);
        setLightLevel(light / 15.0F);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return chain ? SHAPE : POD_SHAPE;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return NULL_AABB;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public BlockRenderLayer getBlockLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override
    public boolean isLadder(IBlockState state, IBlockAccess world, BlockPos pos, EntityLivingBase entity) {
        return chain;
    }

    public boolean canSurvive(World world, BlockPos pos) {
        BlockPos above = pos.up();
        IBlockState up = world.getBlockState(above);
        return chain && up.getBlock() == this || up.getBlockFaceShape(world, above, EnumFacing.DOWN) == BlockFaceShape.SOLID;
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return super.canPlaceBlockAt(world, pos) && canSurvive(world, pos);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
        if (!canSurvive(world, pos)) {
            dropBlockAsItem(world, pos, state, 0);
            world.setBlockToAir(pos);
        }
    }

    @Override
    public boolean isReplaceable(IBlockAccess world, BlockPos pos) {
        return false;
    }
}
