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
 * Ant colony: hollow red-clay anthill spires with doorways at the foot and windows higher up, giant Capwood
 * fungi between them, fungus gardens on Glowmarl and Rootlace hanging from the shell.
 */
public class ColonyInterior implements MeteorInterior {
    private static final int DOOR_HEIGHT = 4;

    private static final class Spire implements TreeGrid.Placed  {
        final int x;
        final int z;
        final int base;
        final int height;
        final double radius;
        final double turn;
        final int doors;
        public Spire(int x, int z, int base, int height, double radius, double turn, int doors) {
            this.x = x;
            this.z = z;
            this.base = base;
            this.height = height;
            this.radius = radius;
            this.turn = turn;
            this.doors = doors;
        }
        public int x() { return x; }
        public int z() { return z; }
        public int base() { return base; }
        public int height() { return height; }
        public double radius() { return radius; }
        public double turn() { return turn; }
        public int doors() { return doors; }
}

    private static final class Fungus implements TreeGrid.Placed  {
        final int x;
        final int z;
        final int base;
        final int top;
        final int cap;
        public Fungus(int x, int z, int base, int top, int cap) {
            this.x = x;
            this.z = z;
            this.base = base;
            this.top = top;
            this.cap = cap;
        }
        public int x() { return x; }
        public int z() { return z; }
        public int base() { return base; }
        public int top() { return top; }
        public int cap() { return cap; }
}

    private static final class Extra {
        final List<Spire> spires;
        final List<Fungus> fungi;
        final int plant;
        final int roots;
        public Extra(List<Spire> spires, List<Fungus> fungi, int plant, int roots) {
            this.spires = spires;
            this.fungi = fungi;
            this.plant = plant;
            this.roots = roots;
        }
        public List<Spire> spires() { return spires; }
        public List<Fungus> fungi() { return fungi; }
        public int plant() { return plant; }
        public int roots() { return roots; }
}

    private static final TreeGrid<Spire> SPIRES = new TreeGrid<>(25, 12, 0.85, 300, ColonyInterior::makeSpire);
    private static final TreeGrid<Fungus> FUNGI = new TreeGrid<>(13, 6, 0.6, 320, ColonyInterior::makeFungus);

    private static int floorTop(MeteorPiece m, int x, int z) {
        return m.baseFloor() + (int) Math.floor(2.0 * m.noiseA(x * 0.06, 5.1, z * 0.06));
    }

    private static Spire makeSpire(MeteorPiece m, int tx, int tz) {
        int ft = floorTop(m, tx, tz);
        int ceiling = m.ceilingAbove(tx, ft, tz, Interiors.CEILING_SCAN);
        if (ceiling < 0 || ceiling - ft < 20) return null;
        int height = Math.min(ceiling - ft - 6, 14 + (int) (m.hash(tx, 1, tz, 301) * 18));
        double radius = 5.5 + m.hash(tx, 2, tz, 302) * 4.0;
        return new Spire(tx, tz, ft, height, radius, m.hash(tx, 3, tz, 303) * Math.PI * 2, 3 + (int) (m.hash(tx, 4, tz, 304) * 2));
    }

    private static Fungus makeFungus(MeteorPiece m, int tx, int tz) {
        int ft = floorTop(m, tx, tz);
        int ceiling = m.ceilingAbove(tx, ft, tz, Interiors.CEILING_SCAN);
        if (ceiling < 0 || ceiling - ft < 15) return null;
        int top = ft + Math.min(ceiling - ft - 6, 7 + (int) (m.hash(tx, 5, tz, 321) * 11));
        return new Fungus(tx, tz, ft + 1, top, 3 + (int) (m.hash(tx, 6, tz, 322) * 3));
    }

    @Override
    public int surface(MeteorPiece m, int x, int z) {
        return floorTop(m, x, z);
    }

    @Override
    public Column column(MeteorPiece m, int x, int z) {
        double ph = m.hash(x, 0, z, 2);
        int plant = ph < 0.11 ? 1 : ph < 0.16 ? 2 : 0; // 1 threadcap, 2 sporepuff
        int roots = m.hash(x, 0, z, 3) < 0.07 ? 2 + (int) (m.hash(x, 1, z, 3) * 7) : 0;
        return new Column(floorTop(m, x, z), 0, 0, new Extra(SPIRES.near(m, x, z), FUNGI.near(m, x, z), plant, roots));
    }

    private static boolean garden(MeteorPiece m, int x, int z) {
        return m.noiseA(x * 0.06, 21.0, z * 0.06) > 0.22;
    }

    private static IBlockState clay(MeteorPiece m, int x, int y, int z) {
        if (Math.floorMod(y + (int) (2.5 * m.noiseA(x * 0.1, 2.0, z * 0.1)), 5) == 0) return Palette.BROWN_TERRACOTTA;
        return m.hash(x, y, z, 7) < 0.6 ? Palette.TERRACOTTA : Palette.PACKED_MUD;
    }

    @Override
    public IBlockState block(MeteorPiece m, Column col, int x, int y, int z) {
        int ft = col.floorTop();
        Extra e = (Extra) col.extra();
        if (y <= ft) {
            if (ft - y >= Interiors.SURFACE_DEPTH) return Interiors.chitinstone();
            if (y == ft && garden(m, x, z)) return Interiors.glowmarl();
            double n = m.noiseB(x * 0.12, 6.2, z * 0.12);
            if (y == ft && n > 0.35) return Palette.COARSE_DIRT;
            return n < -0.3 ? Palette.TERRACOTTA : Palette.PACKED_MUD;
        }

        for (Spire s : e.spires()) {
            int h = y - s.base;
            if (h < 1 || h > s.height) continue;
            double dx = x - s.x, dz = z - s.z, d = Math.sqrt(dx * dx + dz * dz);
            double radius = s.radius * (1.0 - 0.68 * h / s.height) + 1.4 * m.noiseB(x * 0.17, y * 0.13, z * 0.17);
            if (d > radius) continue;
            if (d < radius - 2.1) return Blocks.AIR.getDefaultState();   // hollow
            double angle = Math.atan2(dz, dx) - s.turn;
            double step = Math.PI * 2 / s.doors;
            double off = Math.abs(angle - step * Math.round(angle / step)) * Math.max(d, 1.0);
            if (h <= DOOR_HEIGHT && off < 1.7) return Blocks.AIR.getDefaultState();
            if (h > DOOR_HEIGHT + 2 && h < s.height - 1 && m.noiseB(x * 0.16, y * 0.22, z * 0.16) > 0.38) return Blocks.AIR.getDefaultState();
            if (m.hash(x, y, z, 8) < 0.012) return Palette.SHROOMLIGHT;
            return clay(m, x, y, z);
        }

        for (Fungus f : e.fungi()) {
            int dx = x - f.x, dz = z - f.z, r2 = dx * dx + dz * dz;
            if (y >= f.base && y <= f.top && (r2 == 0 || (y < f.base + 2 && r2 == 1))) {
                return r2 == 0 ? ModBlocks.CAPWOOD.log.get().getDefaultState() : ModBlocks.CAPWOOD.wood.get().getDefaultState();
            }
            int dy = y - f.top, c = f.cap;
            boolean cap = (dy == 0 && r2 <= c * c + 1 && r2 > (c - 2) * (c - 2))
                    || (dy == 1 && r2 <= c * c - 1)
                    || (dy == 2 && r2 <= (c - 2) * (c - 2) + 1)
                    || (dy == -1 && r2 <= c * c + 1 && r2 >= c * c - 2);
            if (cap) return ModBlocks.CAPWOOD.leaves.get().getDefaultState().withProperty(BlockLeaves.DECAYABLE, false);
        }

        if (y == ft + 1 && garden(m, x, z)) {
            if (e.plant() == 1) return ModBlocks.THREADCAP.get().getDefaultState();
            if (e.plant() == 2) return ModBlocks.SPOREPUFF.get().getDefaultState();
        }
        if (m.hash(x, y, z, 4) < 0.03 && m.classify(x, y + 1, z) == MeteorPiece.CRUST) return Palette.SHROOMLIGHT;
        if (e.roots() > 0 && y > ft + 6) {
            for (int k = 1; k <= e.roots(); k++) {
                if (m.classify(x, y + k, z) == MeteorPiece.CRUST) return ModBlocks.ROOTLACE.get().getDefaultState();
            }
        }
        return Blocks.AIR.getDefaultState();
    }
}
