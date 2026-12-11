package com.bromax.exofall.block.shape;

import net.minecraft.block.Block;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.List;

/** A stone wall without 1.12.2's cobblestone/mossy variant property (vanilla BlockWall can't be reused for that). */
public class ExoWall extends Block {
    public static final PropertyBool UP = PropertyBool.create("up");
    public static final PropertyBool NORTH = PropertyBool.create("north");
    public static final PropertyBool EAST = PropertyBool.create("east");
    public static final PropertyBool SOUTH = PropertyBool.create("south");
    public static final PropertyBool WEST = PropertyBool.create("west");
    // index: south=1, west=2, north=4, east=8 (as BlockWall)
    private static final AxisAlignedBB[] AABB = {new AxisAlignedBB(0.25, 0, 0.25, 0.75, 1, 0.75), new AxisAlignedBB(0.25, 0, 0.25, 0.75, 1, 1),
            new AxisAlignedBB(0, 0, 0.25, 0.75, 1, 0.75), new AxisAlignedBB(0, 0, 0.25, 0.75, 1, 1), new AxisAlignedBB(0.25, 0, 0, 0.75, 1, 0.75),
            new AxisAlignedBB(0.3125, 0, 0, 0.6875, 0.875, 1), new AxisAlignedBB(0, 0, 0, 0.75, 1, 0.75), new AxisAlignedBB(0, 0, 0, 0.75, 1, 1),
            new AxisAlignedBB(0.25, 0, 0.25, 1, 1, 0.75), new AxisAlignedBB(0.25, 0, 0.25, 1, 1, 1), new AxisAlignedBB(0, 0, 0.3125, 1, 0.875, 0.6875),
            new AxisAlignedBB(0, 0, 0.25, 1, 1, 1), new AxisAlignedBB(0.25, 0, 0, 1, 1, 0.75), new AxisAlignedBB(0.25, 0, 0, 1, 1, 1),
            new AxisAlignedBB(0, 0, 0, 1, 1, 0.75), new AxisAlignedBB(0, 0, 0, 1, 1, 1)};

    public ExoWall(Block base) {
        super(base.getDefaultState().getMaterial());
        setHardness(2.0F);
        setResistance(8.0F);
        setSoundType(base.getSoundType());
        setDefaultState(blockState.getBaseState().withProperty(UP, false).withProperty(NORTH, false)
                .withProperty(EAST, false).withProperty(SOUTH, false).withProperty(WEST, false));
    }

    private static int index(IBlockState s) {
        int i = 0;
        if (s.getValue(NORTH)) i |= 4;
        if (s.getValue(EAST)) i |= 8;
        if (s.getValue(SOUTH)) i |= 1;
        if (s.getValue(WEST)) i |= 2;
        return i;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return AABB[index(getActualState(state, world, pos))];
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB box, List<AxisAlignedBB> out, Entity e, boolean actual) {
        if (!actual) state = getActualState(state, world, pos);
        AxisAlignedBB b = AABB[index(state)];
        addCollisionBoxToList(pos, box, out, new AxisAlignedBB(b.minX, 0, b.minZ, b.maxX, 1.5, b.maxZ));
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isPassable(IBlockAccess world, BlockPos pos) {
        return false;
    }

    private boolean connects(IBlockAccess world, BlockPos pos, EnumFacing f) {
        BlockPos o = pos.offset(f);
        IBlockState s = world.getBlockState(o);
        Block b = s.getBlock();
        BlockFaceShape shape = s.getBlockFaceShape(world, o, f.getOpposite());
        boolean wallLike = shape == BlockFaceShape.MIDDLE_POLE_THICK || shape == BlockFaceShape.MIDDLE_POLE && b instanceof BlockFenceGate;
        return wallLike || shape == BlockFaceShape.SOLID && !(b instanceof net.minecraft.block.BlockShulkerBox) && b != net.minecraft.init.Blocks.BARRIER
                || b instanceof ExoWall;
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        boolean n = connects(world, pos, EnumFacing.NORTH), e = connects(world, pos, EnumFacing.EAST),
                s = connects(world, pos, EnumFacing.SOUTH), w = connects(world, pos, EnumFacing.WEST);
        boolean straight = n && !e && s && !w || !n && e && !s && w;
        return state.withProperty(UP, !straight || !world.isAirBlock(pos.up())).withProperty(NORTH, n)
                .withProperty(EAST, e).withProperty(SOUTH, s).withProperty(WEST, w);
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return face != EnumFacing.UP && face != EnumFacing.DOWN ? BlockFaceShape.MIDDLE_POLE_THICK : BlockFaceShape.CENTER_BIG;
    }

    @Override
    public boolean canPlaceTorchOnTop(IBlockState state, IBlockAccess world, BlockPos pos) {
        return true;
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState();
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return 0;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, UP, NORTH, EAST, WEST, SOUTH);
    }
}
