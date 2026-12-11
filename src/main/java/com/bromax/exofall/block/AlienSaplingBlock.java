package com.bromax.exofall.block;

import com.bromax.exofall.registry.ModBlocks;
import com.bromax.exofall.registry.ModTags;
import com.bromax.exofall.registry.WoodSet;
import net.minecraft.block.BlockBush;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.BlockRotatedPillar;
import net.minecraft.block.IGrowable;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Sapling for an alien wood. Only grows on meteor soil. Grows like a vanilla sapling (two stages, random ticks
 * or bone meal) into the same tree shape the meteor generator builds; needs the space to be clear.
 */
public class AlienSaplingBlock extends BlockBush implements IGrowable {
    public static final PropertyInteger STAGE = PropertyInteger.create("stage", 0, 1);
    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(0.125, 0, 0.125, 0.875, 0.75, 0.875);

    public enum Species { STILTREED, COMBWOOD, RIBWOOD, VEILPINE, CAPWOOD }

    private final Species species;

    public AlienSaplingBlock(Species species) {
        super(Material.PLANTS);
        this.species = species;
        setSoundType(SoundType.PLANT);
        setTickRandomly(true);
        setDefaultState(blockState.getBaseState().withProperty(STAGE, 0));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, STAGE);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(STAGE, meta & 1);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(STAGE);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
    }

    @Override
    protected boolean canSustainBush(IBlockState state) {
        return ModTags.ALIEN_SOIL.contains(state.getBlock());
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        super.updateTick(world, pos, state, random);
        if (!world.isRemote && world.getBlockState(pos).getBlock() == this && random.nextInt(7) == 0) advance(world, pos, state, random);
    }

    private void advance(World world, BlockPos pos, IBlockState state, Random random) {
        if (state.getValue(STAGE) == 0) world.setBlockState(pos, state.cycleProperty(STAGE), 4);
        else grow(world, pos, random);
    }

    @Override
    public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean client) {
        return true;
    }

    @Override
    public boolean canUseBonemeal(World world, Random random, BlockPos pos, IBlockState state) {
        return random.nextFloat() < 0.45F;
    }

    @Override
    public void grow(World world, Random random, BlockPos pos, IBlockState state) {
        advance(world, pos, state, random);
    }

    // ---------------------------------------------------------------- tree shapes

    /** Grows the tree now if there's room; returns whether it grew. */
    public boolean grow(World world, BlockPos base, Random random) {
        Map<BlockPos, IBlockState> blocks = new HashMap<>();
        switch (species) {
            case STILTREED: stiltreed(blocks, base, random); break;
            case COMBWOOD: combwood(blocks, base, random); break;
            case RIBWOOD: ribwood(blocks, base, random); break;
            case VEILPINE: veilpine(blocks, base, random); break;
            case CAPWOOD: capwood(blocks, base, random); break;
        }
        for (BlockPos p : blocks.keySet()) {
            if (p.equals(base)) continue;
            IBlockState there = world.getBlockState(p);
            if (!there.getBlock().isReplaceable(world, p) && !there.getBlock().isLeaves(there, world, p)) return false; // no room
            if (p.getY() < 0 || p.getY() >= world.getHeight()) return false;
        }
        world.setBlockState(base, Blocks.AIR.getDefaultState(), 4);
        for (Map.Entry<BlockPos, IBlockState> e : blocks.entrySet()) world.setBlockState(e.getKey(), e.getValue(), 3);
        return true;
    }

    private static IBlockState log(WoodSet w) {
        return w.log.get().getDefaultState().withProperty(BlockRotatedPillar.AXIS, EnumFacing.Axis.Y);
    }

    private static IBlockState leaves(WoodSet w) {
        return w.leaves.get().getDefaultState().withProperty(BlockLeaves.DECAYABLE, true).withProperty(BlockLeaves.CHECK_DECAY, false);
    }

    /** Trunk on 4 diagonal stilt roots, segmented, with a drooping frond cap. Mirrors SwampInterior. */
    private static void stiltreed(Map<BlockPos, IBlockState> out, BlockPos b, Random r) {
        WoodSet w = ModBlocks.STILTREED;
        int rootTop = 3, top = rootTop + 7 + r.nextInt(5);
        for (int k = 1; k <= 3; k++) {
            for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
                if (k < 3) out.put(b.add(sx * k, rootTop - k, sz * k), w.wood.get().getDefaultState());
                else for (int y = 0; y <= rootTop - 3; y++) out.put(b.add(sx * 3, y, sz * 3), w.wood.get().getDefaultState());
            }
        }
        for (int y = rootTop; y <= top; y++) {
            out.put(b.up(y), (y - rootTop) % 4 == 3 ? w.strippedLog.get().getDefaultState() : log(w));
        }
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
            int r2 = dx * dx + dz * dz;
            if (r2 <= 6) out.putIfAbsent(b.add(dx, top + 1, dz), leaves(w));
            if (r2 > 2 && r2 <= 13) out.putIfAbsent(b.add(dx, top, dz), leaves(w));
            if (r2 > 8 && r2 <= 17 && r.nextFloat() < 0.65F) out.putIfAbsent(b.add(dx, top - 1, dz), leaves(w));
            if (r2 > 10 && r2 <= 17 && r.nextFloat() < 0.35F) out.putIfAbsent(b.add(dx, top - 2, dz), leaves(w));
        }
    }

    /** 3x3 trunk with a hollow core broken by plank nodes, root flare at the base. Mirrors HiveInterior. */
    private static void combwood(Map<BlockPos, IBlockState> out, BlockPos b, Random r) {
        WoodSet w = ModBlocks.COMBWOOD;
        int h = 9 + r.nextInt(6);
        for (int y = 0; y < h; y++) {
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                boolean core = dx == 0 && dz == 0;
                if (!core) out.put(b.add(dx, y, dz), log(w));
                else if (y % 7 == 0 || y == h - 1) out.put(b.add(dx, y, dz), w.planks.get().getDefaultState());
                else out.put(b.add(dx, y, dz), Blocks.AIR.getDefaultState());
            }
        }
        for (int y = 0; y < 2; y++) {
            out.put(b.add(2, y, 0), w.wood.get().getDefaultState());
            out.put(b.add(-2, y, 0), w.wood.get().getDefaultState());
            out.put(b.add(0, y, 2), w.wood.get().getDefaultState());
            out.put(b.add(0, y, -2), w.wood.get().getDefaultState());
        }
    }

    /** Two log strands twisting round each other with a crown of 4 ribs. Mirrors DesertInterior. */
    private static void ribwood(Map<BlockPos, IBlockState> out, BlockPos b, Random r) {
        WoodSet w = ModBlocks.RIBWOOD;
        int top = 8 + r.nextInt(7);
        double phase = r.nextDouble() * Math.PI * 2;
        for (int y = 0; y < 3; y++) out.put(b.up(y), log(w));
        for (int y = 0; y <= top; y++) {
            double a = y * 0.45 + phase;
            for (int s = 0; s < 2; s++) {
                double c = a + s * Math.PI;
                out.put(b.add((int) Math.round(Math.cos(c) * 1.6), y, (int) Math.round(Math.sin(c) * 1.6)), log(w));
            }
        }
        for (int j = 0; j < 4; j++) {
            double c = phase + j * Math.PI / 2;
            for (int k = 2; k <= 5; k++) {
                int ry = top + (k <= 3 ? 1 : k == 4 ? 0 : -1);
                out.put(b.add((int) Math.round(Math.cos(c) * k), ry, (int) Math.round(Math.sin(c) * k)), log(w));
            }
        }
    }

    /** Bare fungus stalk under a wide dome cap. Mirrors ColonyInterior. */
    private static void capwood(Map<BlockPos, IBlockState> out, BlockPos b, Random r) {
        WoodSet w = ModBlocks.CAPWOOD;
        int top = 6 + r.nextInt(6), c = 3 + r.nextInt(2);
        for (int y = 0; y <= top; y++) out.put(b.up(y), log(w));
        for (int dx = -c; dx <= c; dx++) for (int dz = -c; dz <= c; dz++) {
            int r2 = dx * dx + dz * dz;
            if (r2 > 0 && r2 <= c * c + 1 && r2 > (c - 2) * (c - 2)) out.putIfAbsent(b.add(dx, top, dz), leaves(w));
            if (r2 <= c * c - 1) out.putIfAbsent(b.add(dx, top + 1, dz), leaves(w));
            if (r2 <= (c - 2) * (c - 2) + 1) out.putIfAbsent(b.add(dx, top + 2, dz), leaves(w));
        }
    }

    /** Tall tiered cone. Mirrors RainforestInterior. */
    private static void veilpine(Map<BlockPos, IBlockState> out, BlockPos b, Random r) {
        WoodSet w = ModBlocks.VEILPINE;
        int top = 10 + r.nextInt(8);
        for (int y = 0; y <= top; y++) out.put(b.up(y), log(w));
        for (int y = 3; y <= top + 1; y++) {
            int depth = top + 1 - y;
            double rad = Math.min(3.6, 0.5 + depth * 0.33);
            if (depth % 3 == 2) rad *= 0.55;
            for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
                if (dx == 0 && dz == 0) { if (y == top + 1) out.put(b.up(y), leaves(w)); continue; }
                if (dx * dx + dz * dz <= rad * rad && r.nextFloat() < 0.92F) out.putIfAbsent(b.add(dx, y, dz), leaves(w));
            }
        }
    }
}
