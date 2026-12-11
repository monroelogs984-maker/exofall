package com.bromax.exofall.block.shape;

import net.minecraft.block.BlockLeaves;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Alien leaves. Decay like vanilla leaves, but reach 6 blocks from a log (the 1.13+ distance) instead of 1.12.2's 4,
 * so the wide meteor canopies hold. Fancy/fast graphics follow the vanilla leaves setting.
 */
public class ExoLeaves extends BlockLeaves {
    private static final int REACH = 6;
    private Supplier<? extends net.minecraft.block.Block> sapling = () -> null;

    public ExoLeaves() {
        setDefaultState(blockState.getBaseState().withProperty(CHECK_DECAY, false).withProperty(DECAYABLE, true));
        setHardness(0.2F);
        setLightOpacity(1);
    }

    public ExoLeaves sapling(Supplier<? extends net.minecraft.block.Block> sapling) {
        this.sapling = sapling;
        return this;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, CHECK_DECAY, DECAYABLE);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(DECAYABLE, (meta & 4) == 0).withProperty(CHECK_DECAY, (meta & 8) > 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        int m = 0;
        if (!state.getValue(DECAYABLE)) m |= 4;
        if (state.getValue(CHECK_DECAY)) m |= 8;
        return m;
    }

    @Override
    public BlockPlanks.EnumType getWoodType(int meta) {
        return BlockPlanks.EnumType.OAK;
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random rand) {
        if (world.isRemote || !state.getValue(CHECK_DECAY) || !state.getValue(DECAYABLE)) return;
        if (!world.isAreaLoaded(pos, REACH + 1)) return;
        if (hasLog(world, pos)) {
            world.setBlockState(pos, state.withProperty(CHECK_DECAY, false), 4);
        } else {
            dropBlockAsItem(world, pos, state, 0);
            world.setBlockToAir(pos);
        }
    }

    /** Breadth-first through connected leaves, up to REACH steps, looking for a log. */
    private boolean hasLog(World world, BlockPos start) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        ArrayDeque<Integer> depth = new ArrayDeque<>();
        queue.add(start);
        depth.add(0);
        seen.add(start);
        while (!queue.isEmpty()) {
            BlockPos p = queue.poll();
            int d = depth.poll();
            for (EnumFacing f : EnumFacing.VALUES) {
                BlockPos n = p.offset(f);
                if (!seen.add(n)) continue;
                IBlockState s = world.getBlockState(n);
                if (s.getBlock().canSustainLeaves(s, world, n)) return true;
                if (d + 1 < REACH && s.getBlock().isLeaves(s, world, n)) {
                    queue.add(n);
                    depth.add(d + 1);
                }
            }
        }
        return false;
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        net.minecraft.block.Block s = sapling.get();
        return s == null ? net.minecraft.init.Items.AIR : Item.getItemFromBlock(s);
    }

    @Override
    protected int getSaplingDropChance(IBlockState state) {
        return 20;
    }

    @Override
    protected void dropApple(World world, BlockPos pos, IBlockState state, int chance) {}

    @Override
    public List<ItemStack> onSheared(ItemStack item, IBlockAccess world, BlockPos pos, int fortune) {
        NonNullList<ItemStack> out = NonNullList.create();
        out.add(new ItemStack(this));
        return out;
    }

    // ---- graphics: follow the vanilla leaves (fancy = see-through)
    private boolean fancy() {
        return !Blocks.LEAVES.isOpaqueCube(Blocks.LEAVES.getDefaultState());
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return !fancy();
    }

    @Override
    public BlockRenderLayer getBlockLayer() {
        return fancy() ? BlockRenderLayer.CUTOUT_MIPPED : BlockRenderLayer.SOLID;
    }

    @Override
    public boolean shouldSideBeRendered(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        leavesFancy = fancy();
        return super.shouldSideBeRendered(state, world, pos, side);
    }
}
