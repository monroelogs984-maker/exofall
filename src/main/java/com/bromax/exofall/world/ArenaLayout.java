package com.bromax.exofall.world;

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




/**
 * Shape of the boss arena at the middle of every meteor, shared by world generation ({@link ArenaGen})
 * and the boss fight (sealing the door, keeping the boss home). All positions are relative to the arena
 * centre: the block the boss stands in, on the arena floor. The door faces {@code door} (outward).
 *
 * <pre>
 *   dome: inner radius 15 x 12 tall, outer 17 x 14; floor 5 deep under it
 *   door: 3 wide x 4 tall through the wall; the seal fills it at 17 out, the socket sits in the
 *         right-hand door post at 18 out, one block up
 * </pre>
 */
public final class ArenaLayout {
    public static final int INNER_R = 15, INNER_V = 12, OUTER_R = 17, OUTER_V = 14;
    public static final int PLAZA_R = 24, BLEND_R = 32, CLEAR_H = 16;
    /** Trees and pillars whose trunk is closer than this would hang over the cleared plaza. */
    public static final int EXCLUDE_R = 38;
    public static final int DOOR_IN = 13, SEAL_A = 17, SOCKET_A = 18, SOCKET_L = 2, SOCKET_DY = 1;
    public static final int DOOR_HALF_W = 1, DOOR_H = 4;

    public static BlockPos centreFromSocket(BlockPos socket, EnumFacing door) {
        return socket.offset(door, -SOCKET_A).offset(door.rotateY(), -SOCKET_L).down(SOCKET_DY);
    }

    public static BlockPos socket(BlockPos centre, EnumFacing door) {
        return centre.offset(door, SOCKET_A).offset(door.rotateY(), SOCKET_L).up(SOCKET_DY);
    }

    /** The door blocks the seal fills. */
    public static List<BlockPos> seal(BlockPos centre, EnumFacing door) {
        List<BlockPos> out = new ArrayList<>();
        for (int l = -DOOR_HALF_W; l <= DOOR_HALF_W; l++) {
            for (int dy = 0; dy < DOOR_H; dy++) {
                out.add(centre.offset(door, SEAL_A).offset(door.rotateY(), l).up(dy));
            }
        }
        return out;
    }

    /** Whether a point is inside the arena dome (the fighting space). */
    public static boolean inside(BlockPos centre, Vec3d p) {
        double dx = p.x - (centre.getX() + 0.5), dz = p.z - (centre.getZ() + 0.5), dy = p.y - centre.getY();
        if (dy < -2 || dy > INNER_V) return false;
        double e = (dx * dx + dz * dz) / (INNER_R * INNER_R) + Math.max(0, dy) * Math.max(0, dy) / (double) (INNER_V * INNER_V);
        return e < 1;
    }

    public static AxisAlignedBB bounds(BlockPos centre) {
        return new AxisAlignedBB(centre).grow(INNER_R, 0, INNER_R).expand(0, INNER_V, 0).offset(0, -2, 0).expand(0, 2, 0);
    }

    private ArenaLayout() {}
}
