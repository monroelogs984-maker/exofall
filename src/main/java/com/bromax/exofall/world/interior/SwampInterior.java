package com.bromax.exofall.world.interior;

import com.bromax.exofall.registry.*;
import com.bromax.exofall.block.*;
import com.bromax.exofall.world.*;
import net.minecraft.block.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import java.util.*;
import com.bromax.exofall.registry.ModBlocks;
import com.bromax.exofall.world.MeteorInterior;
import com.bromax.exofall.world.MeteorPiece;




/**
 * Bug swamp: mud floor with Glowmarl banks, shallow pools under Driftmoss and Bladderpads, Stiltreed trees
 * standing on arching roots, Sapcane and Snaretongue on the banks, Lanternpods and Weepvines from the ceiling.
 */
public class SwampInterior implements MeteorInterior {
    /** Stiltreed: trunk starts {@code ROOT_RISE} above the floor on 4 diagonal stilt roots; frond cap on top. */
    private static final class Tree implements TreeGrid.Placed  {
        final int x;
        final int z;
        final int floor;
        final int rootTop;
        final int top;
        public Tree(int x, int z, int floor, int rootTop, int top) {
            this.x = x;
            this.z = z;
            this.floor = floor;
            this.rootTop = rootTop;
            this.top = top;
        }
        public int x() { return x; }
        public int z() { return z; }
        public int floor() { return floor; }
        public int rootTop() { return rootTop; }
        public int top() { return top; }
}

    private static final class Extra {
        final List<Tree> trees;
        final int ceiling;
        final int vine;
        final int plant;
        public Extra(List<Tree> trees, int ceiling, int vine, int plant) {
            this.trees = trees;
            this.ceiling = ceiling;
            this.vine = vine;
            this.plant = plant;
        }
        public List<Tree> trees() { return trees; }
        public int ceiling() { return ceiling; }
        public int vine() { return vine; }
        public int plant() { return plant; }
}

    private static final int ROOT_RISE = 4;
    private static final TreeGrid<Tree> TREES = new TreeGrid<>(11, 4, 0.45, 100, SwampInterior::makeTree);

    private static int floorTop(MeteorPiece m, int x, int z) {
        return m.baseFloor() + (int) Math.floor(2.6 * m.noiseA(x * 0.07, 7.5, z * 0.07) + 0.4);
    }

    private static Tree makeTree(MeteorPiece m, int tx, int tz) {
        int ft = floorTop(m, tx, tz);
        int floor = Math.max(ft, m.baseFloor());
        int rootTop = floor + ROOT_RISE;
        int top = rootTop + 8 + (int) (m.hash(tx, 1, tz, 101) * 9);
        int ceiling = m.ceilingAbove(tx, floor, tz, Interiors.CEILING_SCAN);
        if (ceiling > 0) top = Math.min(top, ceiling - 4);
        if (top - rootTop < 6 || m.classify(tx, top + 2, tz) != MeteorPiece.INTERIOR) return null;
        return new Tree(tx, tz, ft, rootTop, top);
    }

    @Override
    public int surface(MeteorPiece m, int x, int z) {
        return floorTop(m, x, z);
    }

    @Override
    public Column column(MeteorPiece m, int x, int z) {
        int ft = floorTop(m, x, z);
        int water = m.baseFloor();
        int ceiling = m.ceilingAbove(x, Math.max(ft, water), z, Interiors.CEILING_SCAN);
        double vh = m.hash(x, 0, z, 30);
        int vine = vh < 0.03 ? 3 + (int) (vh / 0.03 * 10) : 0;
        double ph = m.hash(x, 0, z, 2);
        int plant = ph < 0.07 ? 1 : ph < 0.10 ? 2 : 0; // 1 sapcane, 2 snaretongue
        boolean bank = ft > water && m.noiseB(x * 0.05, 3.7, z * 0.05) > -0.1;
        return new Column(ft, bank ? 1 : 0, 0, new Extra(TREES.near(m, x, z), ceiling, vine, plant));
    }

    @Override
    public IBlockState block(MeteorPiece m, Column col, int x, int y, int z) {
        int ft = col.floorTop(), water = m.baseFloor();
        Extra e = (Extra) col.extra();
        boolean bank = col.a() > 0;
        if (y <= ft) {
            if (ft - y >= Interiors.SURFACE_DEPTH) return Interiors.chitinstone();
            if (y == ft && y > water) {
                if (bank) return Interiors.glowmarl();
                return (m.hash(x, y, z, 1) < 0.4 ? Palette.MOSS_BLOCK : Palette.MUD);
            }
            return Palette.MUD;
        }

        for (Tree t : e.trees()) {
            IBlockState s = tree(m, t, x, y, z);
            if (s != null) return s;
        }
        if (y <= water) return Blocks.WATER.getDefaultState();

        int ceil = e.ceiling();
        if (ceil > 0) {
            if (e.vine() > 0 && y < ceil && y >= ceil - e.vine()) return ModBlocks.WEEPVINE.get().getDefaultState();
            if (y == ceil - 1 && m.hash(x, y, z, 4) < 0.02) return ModBlocks.LANTERNPOD.get().getDefaultState();
        }

        if (ft < water && y == water + 1) {
            if (m.noiseB(x * 0.12, 8.8, z * 0.12) > 0.3) return ModBlocks.DRIFTMOSS.get().getDefaultState();
            if (m.hash(x, y, z, 3) < 0.04) return ModBlocks.BLADDERPAD.get().getDefaultState();
        }
        if (bank && e.plant() == 1) {
            if (y == ft + 1) return Interiors.lower(ModBlocks.SAPCANE.get());
            if (y == ft + 2) return Interiors.upper(ModBlocks.SAPCANE.get());
        }
        if (bank && e.plant() == 2 && y == ft + 1) return ModBlocks.SNARETONGUE.get().getDefaultState();
        return Blocks.AIR.getDefaultState();
    }

    private static IBlockState tree(MeteorPiece m, Tree t, int x, int y, int z) {
        int dx = x - t.x, dz = z - t.z;
        com.bromax.exofall.registry.WoodSet w = ModBlocks.STILTREED;
        // Trunk, ringed every 4 blocks with stripped log for a segmented look.
        if (dx == 0 && dz == 0 && y >= t.rootTop && y <= t.top) {
            return (Math.floorMod(y - t.rootTop, 4) == 3 ? w.strippedLog : w.log).get().getDefaultState();
        }
        // Stilt roots: 4 diagonal legs arching out and down to the floor 3 blocks away.
        if (Math.abs(dx) == Math.abs(dz) && dx != 0 && Math.abs(dx) <= 3) {
            int k = Math.abs(dx);
            if (k < 3 && y == t.rootTop - k) return w.wood.get().getDefaultState();
            if (k == 3 && y <= t.rootTop - 3 && y > floorTop(m, x, z)) return w.wood.get().getDefaultState();
        }
        // Frond cap: a flat top disc and a drooping ring around it.
        int dy = y - t.top, r2 = dx * dx + dz * dz;
        boolean leaf;
        switch (dy) {
            case 1: leaf = r2 <= 6; break;
            case 0: leaf = r2 > 2 && r2 <= 13; break;
            case -1: leaf = r2 > 8 && r2 <= 17 && m.hash(x, y, z, 102) < 0.65; break;
            case -2: leaf = r2 > 10 && r2 <= 17 && m.hash(x, y, z, 103) < 0.35; break;
            default: leaf = false;
        }
        return leaf ? w.leaves.get().getDefaultState().withProperty(BlockLeaves.DECAYABLE, false) : null;
    }
}
