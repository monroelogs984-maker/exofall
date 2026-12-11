package com.bromax.exofall.block;

import net.minecraft.block.BlockDirectional;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** Royal Amber: a glowing crystal cluster growing out of any face (1.12.2 has no amethyst cluster to copy). */
public class RoyalAmberBlock extends BlockDirectional {
    public RoyalAmberBlock() {
        super(Material.GLASS);
        setHardness(1.5F);
        setSoundType(SoundType.GLASS);
        setLightLevel(9 / 15.0F);
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.UP));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(FACING, EnumFacing.getFront(meta));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hx, float hy, float hz, int meta, EntityLivingBase placer) {
        return getDefaultState().withProperty(FACING, facing);
    }

    @Override
    public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side) {
        BlockPos on = pos.offset(side.getOpposite());
        return world.getBlockState(on).getBlockFaceShape(world, on, side) == BlockFaceShape.SOLID;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        double a = 3 / 16.0, b = 13 / 16.0, h = 7 / 16.0;
        switch (state.getValue(FACING)) {
            case DOWN: return new AxisAlignedBB(a, 1 - h, a, b, 1, b);
            case NORTH: return new AxisAlignedBB(a, a, 1 - h, b, b, 1);
            case SOUTH: return new AxisAlignedBB(a, a, 0, b, b, h);
            case WEST: return new AxisAlignedBB(1 - h, a, a, 1, b, b);
            case EAST: return new AxisAlignedBB(0, a, a, h, b, b);
            default: return new AxisAlignedBB(a, 0, a, b, h, b);
        }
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
}
