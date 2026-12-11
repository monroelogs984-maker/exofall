package com.bromax.exofall.block.shape;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.Random;

/**
 * A slab with the 1.13+ states (type=bottom|top|double) in one block, so it doesn't need 1.12.2's separate
 * double-slab block. Placing a slab on a matching half makes it double (see {@link ExoSlabItem}).
 */
public class ExoSlab extends Block {
    public enum Type implements IStringSerializable {
        BOTTOM, TOP, DOUBLE;

        @Override
        public String getName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final PropertyEnum<Type> TYPE = PropertyEnum.create("type", Type.class);
    private static final AxisAlignedBB BOTTOM = new AxisAlignedBB(0, 0, 0, 1, 0.5, 1);
    private static final AxisAlignedBB TOP = new AxisAlignedBB(0, 0.5, 0, 1, 1, 1);

    public ExoSlab(Material mat, MapColor color, SoundType sound, float hardness, float resistance) {
        super(mat, color);
        setHardness(hardness);
        setResistance(resistance);
        setSoundType(sound);
        useNeighborBrightness = true;
        setDefaultState(blockState.getBaseState().withProperty(TYPE, Type.BOTTOM));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, TYPE);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(TYPE, Type.values()[Math.min(2, meta)]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(TYPE).ordinal();
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        switch (state.getValue(TYPE)) {
            case BOTTOM: return BOTTOM;
            case TOP: return TOP;
            default: return FULL_BLOCK_AABB;
        }
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return state.getValue(TYPE) == Type.DOUBLE;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return state.getValue(TYPE) == Type.DOUBLE;
    }

    @Override
    public boolean isTopSolid(IBlockState state) {
        return state.getValue(TYPE) != Type.BOTTOM;
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        Type t = state.getValue(TYPE);
        if (t == Type.DOUBLE) return BlockFaceShape.SOLID;
        if (face == EnumFacing.UP && t == Type.TOP || face == EnumFacing.DOWN && t == Type.BOTTOM) return BlockFaceShape.SOLID;
        return BlockFaceShape.UNDEFINED;
    }

    @Override
    public boolean doesSideBlockRendering(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing face) {
        Type t = state.getValue(TYPE);
        return t == Type.DOUBLE || face == EnumFacing.UP && t == Type.TOP || face == EnumFacing.DOWN && t == Type.BOTTOM;
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta, EntityLivingBase placer) {
        if (facing == EnumFacing.DOWN || facing != EnumFacing.UP && hitY > 0.5F) return getDefaultState().withProperty(TYPE, Type.TOP);
        return getDefaultState();
    }

    @Override
    public int quantityDropped(IBlockState state, int fortune, Random random) {
        return state.getValue(TYPE) == Type.DOUBLE ? 2 : 1;
    }

    @Override
    public int damageDropped(IBlockState state) {
        return 0;
    }
}
