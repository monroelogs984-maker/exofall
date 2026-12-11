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
 * Fills a meteor's interior. Implementations must be stateless and deterministic: the same
 * (meteor, x, y, z) always gives the same block, whichever chunk asks first.
 */
public interface MeteorInterior {
    /** Per-column data computed once per (x, z), e.g. floor height. */
    static final class Column {
        final int floorTop;
        final double a;
        final double b;
        final Object extra;
        public Column(int floorTop, double a, double b, Object extra) {
            this.floorTop = floorTop;
            this.a = a;
            this.b = b;
            this.extra = extra;
        }
        public int floorTop() { return floorTop; }
        public double a() { return a; }
        public double b() { return b; }
        public Object extra() { return extra; }
}

    Column column(MeteorPiece m, int x, int z);

    /** Top floor block at (x, z), from terrain noise only (no trees), so layouts can read it without recursion. */
    int surface(MeteorPiece m, int x, int z);

    /** Block for an interior cell (never called for crust or outside cells). */
    IBlockState block(MeteorPiece m, Column col, int x, int y, int z);
}
