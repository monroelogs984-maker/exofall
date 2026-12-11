package com.bromax.exofall.world;

import com.bromax.exofall.registry.ModBiomes;
import com.bromax.exofall.registry.ModBlocks;
import com.bromax.exofall.world.dungeon.DungeonGen;
import net.minecraft.block.BlockLog;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * One meteor: a noise-warped ellipsoid shell of crust around a hollow interior. The interior is filled
 * by the meteor's {@link MeteorStyle}. Every block is a pure function of (position, seed), so each populated
 * region carves its own slice without caring which neighbours already generated (see {@link MeteorGen}).
 *
 * <p>On 1.12.2 the interior biome is per column (1.12.2 has no 3D biomes): every column with interior gets the
 * meteor's biome, which gives it its own sky, water and grass colours and its own mob spawns.
 */
public class MeteorPiece {
    private static final double Y_SQUASH = 1.0;      // vertical radius as a fraction of horizontal (1.0 = round)
    private static final double SHELL_WARP = 0.13;   // radius varies by up to ±13%
    private static final double CRUST_THICKNESS = 5.0;
    private static final double SHELLROCK_LAYERS = 3.0;
    private static final double FLOOR_FRACTION = 0.30; // base floor sits 30% of the vertical radius below centre

    // Crater, in multiples of the radius (t = horizontal distance / radius, warped by noise).
    private static final double BOWL_DEPTH = 0.15;   // bowl floor sits this far below the centre height
    private static final double BOWL_FLAT = 1.15;    // ground fully levelled to the bowl floor inside this
    private static final double BOWL_EDGE = 1.45;    // levelling fades out by here
    private static final double RIM_PEAK = 1.45, RIM_HALF_WIDTH = 0.40, RIM_HEIGHT = 0.12;
    private static final double CRATER_END = RIM_PEAK + RIM_HALF_WIDTH; // ejecta fades out here too
    private static final double RING_WARP = 0.10;
    /** Hard cap on how far a meteor reaches from its centre (the 1.20.1 structure limit, kept for the same look). */
    static final int MAX_REACH = 132;

    public static final int OUTSIDE = 0, CRUST = 1, INTERIOR = 2;

    private final BlockPos centre;
    private final int radius;
    private final long seed;
    private final MeteorStyle style;
    private final Box box;

    private volatile PerlinNoise shellNoise, noiseA, noiseB;
    /** Per-meteor cache for styles (e.g. tree layouts). */
    public final Map<Long, Object> cache = new ConcurrentHashMap<>();
    /** The Warrens layout under this meteor, built on first use (see dungeon.Dungeon). */
    public volatile Object dungeon;

    public MeteorPiece(BlockPos centre, int radius, long seed, MeteorStyle style) {
        this.centre = centre;
        this.radius = radius;
        this.seed = seed;
        this.style = style;
        int h = craterReach(radius), v = verticalReach(radius);
        this.box = new Box(centre.getX() - h, Math.max(1, centre.getY() - v), centre.getZ() - h,
                centre.getX() + h, Math.min(255, centre.getY() + v), centre.getZ() + h);
    }

    static int horizontalReach(int radius) {
        return (int) Math.ceil(radius * (1 + SHELL_WARP)) + 1;
    }

    /** How far the crater ring reaches from the centre. */
    static int craterReach(int radius) {
        return (int) Math.ceil(radius * craterEnd(radius) * (1 + RING_WARP)) + 1;
    }

    /** Crater end in multiples of the radius: CRATER_END, or less if that would pass MAX_REACH. */
    private static double craterEnd(int radius) {
        return Math.min(CRATER_END, (MAX_REACH - 1) / (radius * (1 + RING_WARP)));
    }

    static int verticalReach(int radius) {
        return (int) Math.ceil(radius * Y_SQUASH * (1 + SHELL_WARP)) + 1;
    }

    public Box box() {
        return box;
    }

    public void initNoise() {
        if (noiseB == null) {
            synchronized (this) {
                if (noiseB == null) {
                    Random r = new Random(seed);
                    shellNoise = new PerlinNoise(r);
                    noiseA = new PerlinNoise(r);
                    noiseB = new PerlinNoise(r);
                }
            }
        }
    }

    // ---- helpers for styles ----

    public int classify(int x, int y, int z) {
        double depth = shellDepth(x, y, z);
        if (depth < 0) return OUTSIDE;
        return depth < CRUST_THICKNESS ? CRUST : INTERIOR;
    }

    /** How far (x, y, z) lies inside the outer shell surface; negative outside. */
    public double shellDepth(int x, int y, int z) {
        double dx = x - centre.getX();
        double dy = (y - centre.getY()) / Y_SQUASH;
        double dz = z - centre.getZ();
        double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double outer = radius * (1 + SHELL_WARP * shellNoise.noise(x * 0.045, y * 0.045, z * 0.045));
        return outer - d;
    }

    /** Base floor height; swamp pools fill to exactly this level. */
    public int baseFloor() {
        return centre.getY() - (int) (radius * Y_SQUASH * FLOOR_FRACTION);
    }

    public BlockPos centre() { return centre; }
    public int radius() { return radius; }
    public long seed() { return seed; }
    public MeteorStyle style() { return style; }

    /** Smooth 2D/3D noise in about [-1, 1]. */
    public double noiseA(double x, double y, double z) { return noiseA.noise(x, y, z); }
    public double noiseB(double x, double y, double z) { return noiseB.noise(x, y, z); }

    /** Lowest crust block above (x, y, z), scanning at most {@code max} blocks; -1 if none. */
    public int ceilingAbove(int x, int y, int z, int max) {
        for (int k = 1; k <= max; k++) {
            int c = classify(x, y + k, z);
            if (c != INTERIOR) return c == CRUST ? y + k : -1;
        }
        return -1;
    }

    /** Deterministic hash of a position to [0, 1). */
    public double hash(int x, int y, int z, int salt) {
        long h = seed + x * 0x9E3779B97F4A7C15L + y * 0xC2B2AE3D27D4EB4FL + z * 0x165667B19E3779F9L + salt * 0xD6E8FEB86659FD93L;
        h = (h ^ (h >>> 33)) * 0xFF51AFD7ED558CCDL;
        h = (h ^ (h >>> 33)) * 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
    }

    /**
     * Builds this meteor's part of the 16x16 region whose north-west corner is (x0, z0), at every height.
     * {@code random} rolls chest loot.
     */
    public void carve(World world, int x0, int z0, Random random) {
        initNoise();
        int minX = Math.max(box.minX(), x0), maxX = Math.min(box.maxX(), x0 + 15);
        int minZ = Math.max(box.minZ(), z0), maxZ = Math.min(box.maxZ(), z0 + 15);
        int minY = box.minY(), maxY = box.maxY();
        if (minX > maxX || minZ > maxZ) return;

        RegionWriter w = new RegionWriter(world);
        // Crater first, so the shell pass overwrites anything the levelling touched.
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                craterColumn(world, w, x, z);
            }
        }

        // Shell: 3 blast-proof Shellrock layers outside, a Chitinstone lining inside.
        IBlockState crust = ModBlocks.SHELLROCK.get().getDefaultState();
        IBlockState lining = ModBlocks.CHITINSTONE.get().getDefaultState();
        MeteorInterior interior = style.interior();
        DungeonGen.Local dungeon = DungeonGen.forChunk(this, x0, z0);
        List<BlockPos> containers = new ArrayList<>();
        Biome biome = ModBiomes.forStyle(style);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                MeteorInterior.Column col = null;
                for (int y = minY; y <= maxY; y++) {
                    int c = classify(x, y, z);
                    if (c == OUTSIDE) continue;
                    IBlockState b;
                    if (c == CRUST) {
                        b = shellDepth(x, y, z) < SHELLROCK_LAYERS ? crust : lining;
                    } else {
                        if (col == null) col = interior.column(this, x, z);
                        b = ArenaGen.apply(this, style, col.floorTop(), x, y, z, interior.block(this, col, x, y, z));
                        b = dungeon.apply(x, y, z, b);
                    }
                    w.set(x, y, z, b);
                    if (b.getBlock() == Blocks.CHEST) containers.add(new BlockPos(x, y, z));
                }
                if (col != null && biome != null) setBiome(world, x, z, biome);
            }
        }

        w.finish();
        for (BlockPos c : containers) {
            TileEntity te = world.getTileEntity(c);
            if (te instanceof TileEntityChest) {
                ((TileEntityChest) te).setLootTable(DungeonGen.lootFor(this, c, world.getBlockState(c)), random.nextLong());
            }
        }
    }

    private static void setBiome(World world, int x, int z, Biome biome) {
        Chunk chunk = world.getChunkFromBlockCoords(new BlockPos(x, 0, z));
        chunk.getBiomeArray()[(z & 15) << 4 | (x & 15)] = (byte) Biome.getIdForBiome(biome);
        chunk.markDirty();
    }

    private static double smooth(double e0, double e1, double v) {
        double t = MathHelper.clamp((v - e0) / (e1 - e0), 0.0, 1.0);
        return t * t * (3 - 2 * t);
    }

    /** Trees, plants and snow: cleared off the crater, skipped when looking for the ground. */
    private static boolean cover(IBlockState s) {
        Material m = s.getMaterial();
        return m == Material.AIR || m == Material.LEAVES || m == Material.PLANTS || m == Material.VINE || m == Material.SNOW
                || m == Material.CACTUS || m == Material.GOURD || s.getBlock() instanceof BlockLog || s.getBlock() == Blocks.REEDS
                || s.getBlock() == Blocks.BROWN_MUSHROOM_BLOCK || s.getBlock() == Blocks.RED_MUSHROOM_BLOCK;
    }

    /**
     * Impact crater around the meteor: ground near the shell is levelled to a bowl floor a little below the
     * centre (cutting uphill terrain away, filling downhill terrain in), then a raised rim, then natural
     * ground. Works on each column's own terrain. Columns under water are left alone. 1.12.2 places trees
     * before mods carve, so the bowl's trees and plants are cleared too.
     */
    private void craterColumn(World world, RegionWriter w, int x, int z) {
        double dx = x - centre.getX(), dz = z - centre.getZ();
        double warp = 1 + RING_WARP * noiseB.noise(x * 0.025, 91.7, z * 0.025);
        double t = Math.sqrt(dx * dx + dz * dz) / (radius * warp);
        double end = craterEnd(radius);
        if (t >= end) return;
        // Squeeze the part of the profile outside the shell into [1, end] (no-op when end == CRATER_END).
        if (t > 1) t = 1 + (t - 1) * (CRATER_END - 1) / (end - 1);

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, 0, z);
        int top = world.getHeight(x, z);
        int floorTop = top;
        while (floorTop > 1 && cover(w.get(x, floorTop, z))) floorTop--;
        IBlockState ground = w.get(x, floorTop, z);
        if (ground.getMaterial().isLiquid()) return; // water or lava cover
        int minY = 1, maxY = 255;

        double bowlFloor = centre.getY() - radius * Y_SQUASH * BOWL_DEPTH;
        double level01 = 1 - smooth(BOWL_FLAT, BOWL_EDGE, t);
        double rim = RIM_HEIGHT * radius * Math.max(0, Math.cos(Math.PI / 2 * (t - RIM_PEAK) / RIM_HALF_WIDTH));
        if (Math.abs(t - RIM_PEAK) >= RIM_HALF_WIDTH) rim = 0;
        double bump = 1.5 * noiseA.noise(x * 0.09, 13.3, z * 0.09) * Math.max(level01, rim > 0 ? 1 : 0);
        int target = (int) Math.round(floorTop + (bowlFloor - floorTop) * level01 + rim + bump);
        target = MathHelper.clamp(target, minY, maxY);

        // clear vegetation standing on the bowl
        for (int y = floorTop + 1; y <= top; y++) {
            if (classify(x, y, z) == OUTSIDE) w.set(x, y, z, Blocks.AIR.getDefaultState());
        }

        IBlockState below = w.get(x, floorTop - 1, z);
        IBlockState filler = below.getMaterial().isSolid() ? below : Blocks.DIRT.getDefaultState();

        if (target < floorTop) {
            for (int y = target + 1; y <= floorTop; y++) {
                if (classify(x, y, z) == OUTSIDE) w.set(x, y, z, Blocks.AIR.getDefaultState());
            }
        } else if (target > floorTop) {
            for (int y = floorTop; y < target; y++) {
                if (classify(x, y, z) == OUTSIDE) w.set(x, y, z, filler);
            }
        }
        if (classify(x, target, z) != OUTSIDE) return;

        // Ejecta: scorched ground, thickest in the bowl, thinning out past the rim.
        double ejecta = 0.75 * (1 - smooth(1.0, CRATER_END, t));
        double roll = hash(x, 0, z, 7);
        IBlockState surface = ground;
        if (roll < ejecta) {
            double pick = roll / ejecta;
            surface = pick < 0.40 ? Palette.COARSE_DIRT : pick < 0.70 ? Blocks.GRAVEL.getDefaultState()
                    : pick < 0.92 ? Palette.TUFF : Palette.COBBLED_DEEPSLATE;
        }
        w.set(x, target, z, surface);
    }
}
