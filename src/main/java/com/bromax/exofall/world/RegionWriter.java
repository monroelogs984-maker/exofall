package com.bromax.exofall.world;

import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.server.management.PlayerChunkMapEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Bulk block writes for meteor carving. World.setBlockState relights every block it changes, which made a
 * meteor cost ~20 s of server time; this writes straight into chunk storage instead, then relights once:
 * sky light per chunk (generateSkylightMap, plus the usual gap checks), block light only around blocks that
 * give or used to give light. Blocks with tile entities still go through World.setBlockState. No block
 * updates and no scheduled ticks, like worldgen. Chunks already sent to players are re-sent.
 */
final class RegionWriter {
    private final World world;
    private final Map<Long, Chunk> chunks = new HashMap<>();
    private final List<BlockPos> lights = new ArrayList<>();
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    RegionWriter(World world) {
        this.world = world;
    }

    private Chunk chunk(int x, int z) {
        long k = ((long) (x >> 4) << 32) ^ ((z >> 4) & 0xFFFFFFFFL);
        Chunk c = chunks.get(k);
        if (c == null) {
            c = world.getChunkFromChunkCoords(x >> 4, z >> 4);
            chunks.put(k, c);
        }
        return c;
    }

    IBlockState get(int x, int y, int z) {
        if (y < 0 || y > 255) return Blocks.AIR.getDefaultState();
        ExtendedBlockStorage s = chunk(x, z).getBlockStorageArray()[y >> 4];
        return s == Chunk.NULL_BLOCK_STORAGE ? Blocks.AIR.getDefaultState() : s.get(x & 15, y & 15, z & 15);
    }

    void set(int x, int y, int z, IBlockState state) {
        if (y < 0 || y > 255) return;
        Chunk c = chunk(x, z);
        ExtendedBlockStorage[] arr = c.getBlockStorageArray();
        ExtendedBlockStorage s = arr[y >> 4];
        IBlockState old = s == Chunk.NULL_BLOCK_STORAGE ? Blocks.AIR.getDefaultState() : s.get(x & 15, y & 15, z & 15);
        if (old == state) return;
        if (state.getBlock().hasTileEntity(state) || old.getBlock().hasTileEntity(old)) {
            world.setBlockState(pos.setPos(x, y, z), state, 2 | 16);
            return;
        }
        if (s == Chunk.NULL_BLOCK_STORAGE) {
            s = new ExtendedBlockStorage(y >> 4 << 4, world.provider.hasSkyLight());
            arr[y >> 4] = s;
        }
        s.set(x & 15, y & 15, z & 15, state);
        if (state.getLightValue() > 0 || old.getLightValue() > 0) lights.add(new BlockPos(x, y, z));
    }

    /** Relights and re-sends what changed. Call once, after the last {@link #set}. */
    void finish() {
        for (Chunk c : chunks.values()) {
            c.generateSkylightMap();
            c.resetRelightChecks();
            c.markDirty();
        }
        for (BlockPos p : lights) world.checkLightFor(EnumSkyBlock.BLOCK, p);
        if (world instanceof WorldServer) {
            for (Chunk c : chunks.values()) {
                PlayerChunkMapEntry e = ((WorldServer) world).getPlayerChunkMap().getEntry(c.x, c.z);
                if (e == null || !e.isSentToPlayers()) continue;
                // 64+ changes in a chunk re-send its sections whole; mark one cell per section to get them all
                for (int sy = 0; sy < 16; sy++) for (int k = 0; k < 64; k++) e.blockChanged(k & 15, sy << 4 | (k >> 4), 0);
            }
        }
    }
}
