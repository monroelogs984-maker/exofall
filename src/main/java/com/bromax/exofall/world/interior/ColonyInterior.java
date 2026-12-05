package com.bromax.exofall.world.interior;

import com.bromax.exofall.registry.ModBlocks;
import com.bromax.exofall.world.MeteorInterior;
import com.bromax.exofall.world.MeteorPiece;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Ant colony: hollow red-clay anthill spires with doorways at the foot and windows higher up, giant Capwood
 * fungi between them, fungus gardens on Glowmarl and Rootlace hanging from the shell.
 */
public class ColonyInterior implements MeteorInterior {
    private static final int DOOR_HEIGHT = 4;

    private record Spire(int x, int z, int base, int height, double radius, double turn, int doors) implements TreeGrid.Placed {}

    private record Fungus(int x, int z, int base, int top, int cap) implements TreeGrid.Placed {}

    private record Extra(List<Spire> spires, List<Fungus> fungi, int plant, int roots) {}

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

    private static BlockState clay(MeteorPiece m, int x, int y, int z) {
        if (Math.floorMod(y + (int) (2.5 * m.noiseA(x * 0.1, 2.0, z * 0.1)), 5) == 0) return Blocks.BROWN_TERRACOTTA.defaultBlockState();
        return m.hash(x, y, z, 7) < 0.6 ? Blocks.TERRACOTTA.defaultBlockState() : Blocks.PACKED_MUD.defaultBlockState();
    }

    @Override
    public BlockState block(MeteorPiece m, Column col, int x, int y, int z) {
        int ft = col.floorTop();
        Extra e = (Extra) col.extra();
        if (y <= ft) {
            if (ft - y >= Interiors.SURFACE_DEPTH) return Interiors.chitinstone();
            if (y == ft && garden(m, x, z)) return Interiors.glowmarl();
            double n = m.noiseB(x * 0.12, 6.2, z * 0.12);
            if (y == ft && n > 0.35) return Blocks.COARSE_DIRT.defaultBlockState();
            return n < -0.3 ? Blocks.TERRACOTTA.defaultBlockState() : Blocks.PACKED_MUD.defaultBlockState();
        }

        for (Spire s : e.spires()) {
            int h = y - s.base;
            if (h < 1 || h > s.height) continue;
            double dx = x - s.x, dz = z - s.z, d = Math.sqrt(dx * dx + dz * dz);
            double radius = s.radius * (1.0 - 0.68 * h / s.height) + 1.4 * m.noiseB(x * 0.17, y * 0.13, z * 0.17);
            if (d > radius) continue;
            if (d < radius - 2.1) return Blocks.AIR.defaultBlockState();   // hollow
            double angle = Math.atan2(dz, dx) - s.turn;
            double step = Math.PI * 2 / s.doors;
            double off = Math.abs(angle - step * Math.round(angle / step)) * Math.max(d, 1.0);
            if (h <= DOOR_HEIGHT && off < 1.7) return Blocks.AIR.defaultBlockState();
            if (h > DOOR_HEIGHT + 2 && h < s.height - 1 && m.noiseB(x * 0.16, y * 0.22, z * 0.16) > 0.38) return Blocks.AIR.defaultBlockState();
            if (m.hash(x, y, z, 8) < 0.012) return Blocks.SHROOMLIGHT.defaultBlockState();
            return clay(m, x, y, z);
        }

        for (Fungus f : e.fungi()) {
            int dx = x - f.x, dz = z - f.z, r2 = dx * dx + dz * dz;
            if (y >= f.base && y <= f.top && (r2 == 0 || (y < f.base + 2 && r2 == 1))) {
                return r2 == 0 ? ModBlocks.CAPWOOD.log.get().defaultBlockState() : ModBlocks.CAPWOOD.wood.get().defaultBlockState();
            }
            int dy = y - f.top, c = f.cap;
            boolean cap = (dy == 0 && r2 <= c * c + 1 && r2 > (c - 2) * (c - 2))
                    || (dy == 1 && r2 <= c * c - 1)
                    || (dy == 2 && r2 <= (c - 2) * (c - 2) + 1)
                    || (dy == -1 && r2 <= c * c + 1 && r2 >= c * c - 2);
            if (cap) return ModBlocks.CAPWOOD.leaves.get().defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        }

        if (y == ft + 1 && garden(m, x, z)) {
            if (e.plant() == 1) return ModBlocks.THREADCAP.get().defaultBlockState();
            if (e.plant() == 2) return ModBlocks.SPOREPUFF.get().defaultBlockState();
        }
        if (m.hash(x, y, z, 4) < 0.03 && m.classify(x, y + 1, z) == MeteorPiece.CRUST) return Blocks.SHROOMLIGHT.defaultBlockState();
        if (e.roots() > 0 && y > ft + 6) {
            for (int k = 1; k <= e.roots(); k++) {
                if (m.classify(x, y + k, z) == MeteorPiece.CRUST) return ModBlocks.ROOTLACE.get().defaultBlockState();
            }
        }
        return Blocks.AIR.defaultBlockState();
    }
}
