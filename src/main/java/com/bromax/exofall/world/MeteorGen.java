package com.bromax.exofall.world;

import com.bromax.exofall.Exofall;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.fml.common.IWorldGenerator;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Places meteors in the Overworld (1.12.2 stand-in for the 1.20.1 structure set). One possible meteor per
 * 34x34-chunk grid cell, at a random spot at least 18 chunks from the next cell's (random spread, as the
 * structure set's spacing/separation). Whether a cell really has one (no water, not too steep, deep enough
 * for the Warrens) is decided once, from terrain-only chunks, and saved. Every populated chunk then carves
 * its 16x16 region (offset by 8, like vanilla decoration) of every meteor that reaches it.
 */
public class MeteorGen implements IWorldGenerator {
    /** Carve timing, for /exofall meteors. */
    public static long carveNanos, carves;
    public static final int SPACING = 34, SEPARATION = 18, SALT = 728163049;
    private static final int[][] RADII = {{55, 75}, {57, 77}, {55, 75}, {60, 78}, {56, 76}}; // per MeteorStyle
    /** The Warrens' lowest floor must stay this far above bedrock. */
    private static final int MIN_WARREN_Y = 6;

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator gen, IChunkProvider provider) {
        if (world.provider.getDimension() != 0 || !world.getWorldInfo().isMapFeaturesEnabled()) return;
        int x0 = (chunkX << 4) + 8, z0 = (chunkZ << 4) + 8;
        for (MeteorPiece m : near(world, x0 + 8, z0 + 8, MeteorPiece.MAX_REACH + 24)) {
            Box b = m.box();
            if (b.maxX() < x0 || b.minX() > x0 + 15 || b.maxZ() < z0 || b.minZ() > z0 + 15) continue;
            try {
                long t0 = System.nanoTime();
                m.carve(world, x0, z0, random);
                long dt = System.nanoTime() - t0;
                carveNanos += dt;
                carves++;
                if (dt > 50_000_000L) Exofall.LOGGER.warn("Slow meteor carve: {} ms, region {} {}, meteor {} r={}", dt / 1_000_000, x0, z0, m.centre(), m.radius());
            } catch (RuntimeException e) {
                Exofall.LOGGER.error("Meteor at {} failed in region {} {}", m.centre(), x0, z0, e);
            }
        }
    }

    /**
     * Vanilla lakes, lava lakes and monster rooms reach 8 blocks past their own region, so one placed by a later
     * neighbour could flood an already-carved Warren. Deny them near meteors (Forge runs these events per populate).
     */
    @net.minecraftforge.fml.common.eventhandler.SubscribeEvent
    public void onPopulate(net.minecraftforge.event.terraingen.PopulateChunkEvent.Populate event) {
        net.minecraftforge.event.terraingen.PopulateChunkEvent.Populate.EventType t = event.getType();
        if (t != net.minecraftforge.event.terraingen.PopulateChunkEvent.Populate.EventType.LAKE
                && t != net.minecraftforge.event.terraingen.PopulateChunkEvent.Populate.EventType.LAVA
                && t != net.minecraftforge.event.terraingen.PopulateChunkEvent.Populate.EventType.DUNGEON) return;
        if (nearMeteor(event.getWorld(), event.getChunkX(), event.getChunkZ(), 16)) {
            event.setResult(net.minecraftforge.fml.common.eventhandler.Event.Result.DENY);
        }
    }

    /**
     * No trees or huge mushrooms over a crater (the crater pass clears them, but neighbours' trees spill in), and
     * no water or lava springs near a meteor (they flow at once, into Warrens carved earlier).
     */
    @net.minecraftforge.fml.common.eventhandler.SubscribeEvent
    public void onDecorate(net.minecraftforge.event.terraingen.DecorateBiomeEvent.Decorate event) {
        net.minecraftforge.event.terraingen.DecorateBiomeEvent.Decorate.EventType t = event.getType();
        boolean spring = t == net.minecraftforge.event.terraingen.DecorateBiomeEvent.Decorate.EventType.LAKE_WATER
                || t == net.minecraftforge.event.terraingen.DecorateBiomeEvent.Decorate.EventType.LAKE_LAVA;
        if (!spring && t != net.minecraftforge.event.terraingen.DecorateBiomeEvent.Decorate.EventType.TREE
                && t != net.minecraftforge.event.terraingen.DecorateBiomeEvent.Decorate.EventType.BIG_SHROOM) return;
        BlockPos c = event.getChunkPos().getBlock(0, 0, 0);
        // springs flow at once (immediate tick), so keep them a region further off
        if (nearMeteor(event.getWorld(), c.getX() >> 4, c.getZ() >> 4, spring ? 24 : 8)) {
            event.setResult(net.minecraftforge.fml.common.eventhandler.Event.Result.DENY);
        }
    }

    /** Whether the populate region of chunk (cx, cz), grown by {@code margin}, touches a meteor's box. */
    private static boolean nearMeteor(World world, int cx, int cz, int margin) {
        if (world.provider.getDimension() != 0 || !world.getWorldInfo().isMapFeaturesEnabled()) return false;
        int x0 = (cx << 4) + 8 - margin, z0 = (cz << 4) + 8 - margin, x1 = x0 + 15 + 2 * margin, z1 = z0 + 15 + 2 * margin;
        for (MeteorPiece m : near(world, (x0 + x1) / 2, (z0 + z1) / 2, MeteorPiece.MAX_REACH + 24 + margin)) {
            Box b = m.box();
            if (b.maxX() >= x0 && b.minX() <= x1 && b.maxZ() >= z0 && b.minZ() <= z1) return true;
        }
        return false;
    }

    /** Meteors whose centre is within {@code reach} blocks (per axis) of (x, z), deciding cells as needed. */
    public static java.util.List<MeteorPiece> near(World world, int x, int z, int reach) {
        java.util.List<MeteorPiece> out = new java.util.ArrayList<>(2);
        int span = SPACING * 16;
        int cx0 = Math.floorDiv(x - reach, span), cx1 = Math.floorDiv(x + reach, span);
        int cz0 = Math.floorDiv(z - reach, span), cz1 = Math.floorDiv(z + reach, span);
        for (int cx = cx0; cx <= cx1; cx++) {
            for (int cz = cz0; cz <= cz1; cz++) {
                MeteorPiece m = meteorInCell(world, cx, cz);
                if (m != null && Math.abs(m.centre().getX() - x) <= reach && Math.abs(m.centre().getZ() - z) <= reach) out.add(m);
            }
        }
        return out;
    }

    /** The meteor in grid cell (cellX, cellZ), deciding it now if this world hasn't yet. */
    public static MeteorPiece meteorInCell(World world, int cellX, int cellZ) {
        MeteorStore store = MeteorStore.get(world);
        long key = MeteorStore.key(cellX, cellZ);
        if (!store.isDecided(key)) {
            long t0 = System.nanoTime();
            store.put(key, decide(world, cellX, cellZ));
            long dt = System.nanoTime() - t0;
            if (dt > 50_000_000L) Exofall.LOGGER.warn("Slow meteor decide: {} ms, cell {} {}", dt / 1_000_000, cellX, cellZ);
        }
        return store.get(key);
    }

    /** The chunk a cell's meteor would centre on (random spread). */
    public static int[] cellChunk(long worldSeed, int cellX, int cellZ) {
        Random r = new Random(cellX * 341873128712L + cellZ * 132897987541L + worldSeed + SALT);
        int ox = r.nextInt(SPACING - SEPARATION), oz = r.nextInt(SPACING - SEPARATION);
        return new int[]{cellX * SPACING + ox, cellZ * SPACING + oz};
    }

    private static MeteorPiece decide(World world, int cellX, int cellZ) {
        long worldSeed = world.getSeed();
        int[] chunk = cellChunk(worldSeed, cellX, cellZ);
        Random r = new Random(worldSeed ^ (cellX * 0x5DEECE66DL) ^ (cellZ * 0x2545F4914F6CDD1DL) ^ SALT);
        MeteorStyle style = MeteorStyle.values()[r.nextInt(MeteorStyle.values().length)];
        int[] rr = RADII[style.ordinal()];
        int radius = rr[0] + r.nextInt(rr[1] - rr[0] + 1);
        long seed = r.nextLong();
        int x = (chunk[0] << 4) + 8, z = (chunk[1] << 4) + 8;

        Probe probe = new Probe(world);
        // Reject water anywhere near: footprint (8 points at 0.8 r) plus crater ring (8 points at 1.5 r).
        // At most one wet sample is allowed (a stream or puddle); lakes, rivers and coasts fail.
        int[] h = new int[9];
        h[0] = probe.floor(x, z);
        int wet = probe.wet(x, z) ? 1 : 0;
        for (int k = 0; k < 8; k++) {
            double a = Math.PI / 4 * k;
            int px = x + (int) Math.round(Math.cos(a) * radius * 0.8);
            int pz = z + (int) Math.round(Math.sin(a) * radius * 0.8);
            h[k + 1] = probe.floor(px, pz);
            if (probe.wet(px, pz)) wet++;
            double b = a + Math.PI / 8;
            int qx = x + (int) Math.round(Math.cos(b) * radius * 1.5);
            int qz = z + (int) Math.round(Math.sin(b) * radius * 1.5);
            if (probe.wet(qx, qz)) wet++;
            if (wet > 1) return null;
        }
        Arrays.sort(h);
        if (h[8] - h[0] > radius * 1.2) return null; // too steep
        int y = h[4];
        MeteorPiece m = new MeteorPiece(new BlockPos(x, y, z), radius, seed, style);
        if (m.baseFloor() - com.bromax.exofall.world.dungeon.Dungeon.DEPTH[1] - 1 < MIN_WARREN_Y) return null;   // too low for the Warrens
        if (y + MeteorPiece.verticalReach(radius) > 250) return null;
        Exofall.LOGGER.debug("Meteor {} r={} at {}", style.getSerializedName(), radius, m.centre());
        return m;
    }

    /**
     * Terrain heights for deciding a cell. Chunks that already exist are read (loaded from disk if needed);
     * others are generated terrain-only by the chunk generator and thrown away, so deciding never adds chunks
     * to the world or runs decoration.
     */
    private static final class Probe {
        private final World world;
        private final Map<Long, Chunk> raw = new HashMap<>();

        Probe(World world) {
            this.world = world;
        }

        private Chunk chunk(int cx, int cz) {
            if (world instanceof WorldServer) {
                ChunkProviderServer p = ((WorldServer) world).getChunkProvider();
                Chunk loaded = p.getLoadedChunk(cx, cz);
                if (loaded != null) return loaded;
                if (p.isChunkGeneratedAt(cx, cz)) return p.loadChunk(cx, cz);
                long k = ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
                Chunk c = raw.get(k);
                if (c == null) {
                    c = p.chunkGenerator.generateChunk(cx, cz);
                    raw.put(k, c);
                }
                return c;
            }
            return world.getChunkFromChunkCoords(cx, cz);
        }

        /** Top solid (non-liquid, non-plant) block. */
        int floor(int x, int z) {
            Chunk c = chunk(x >> 4, z >> 4);
            for (int y = Math.min(255, c.getTopFilledSegment() + 16); y > 0; y--) {
                IBlockState s = c.getBlockState(x & 15, y, z & 15);
                Material m = s.getMaterial();
                if (m.blocksMovement() && !m.isLiquid() && m != Material.LEAVES && m != Material.WOOD) return y;
            }
            return 1;
        }

        /** More than one block of liquid over the floor. */
        boolean wet(int x, int z) {
            Chunk c = chunk(x >> 4, z >> 4);
            int f = floor(x, z);
            return c.getBlockState(x & 15, f + 1, z & 15).getMaterial().isLiquid() && c.getBlockState(x & 15, f + 2, z & 15).getMaterial().isLiquid();
        }
    }
}
