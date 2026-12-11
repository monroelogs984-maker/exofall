package com.bromax.exofall.world;

import net.minecraft.util.math.BlockPos;

/** An inclusive block box with the 1.20.1 BoundingBox methods the generators use. */
public final class Box {
    private final int minX, minY, minZ, maxX, maxY, maxZ;

    public Box(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        this.minX = Math.min(minX, maxX);
        this.minY = Math.min(minY, maxY);
        this.minZ = Math.min(minZ, maxZ);
        this.maxX = Math.max(minX, maxX);
        this.maxY = Math.max(minY, maxY);
        this.maxZ = Math.max(minZ, maxZ);
    }

    public int minX() { return minX; }
    public int minY() { return minY; }
    public int minZ() { return minZ; }
    public int maxX() { return maxX; }
    public int maxY() { return maxY; }
    public int maxZ() { return maxZ; }

    public boolean isInside(int x, int y, int z) {
        return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
    }

    public boolean isInside(BlockPos p) {
        return isInside(p.getX(), p.getY(), p.getZ());
    }

    public boolean intersects(Box o) {
        return maxX >= o.minX && minX <= o.maxX && maxY >= o.minY && minY <= o.maxY && maxZ >= o.minZ && minZ <= o.maxZ;
    }

    public Box inflatedBy(int n) {
        return new Box(minX - n, minY - n, minZ - n, maxX + n, maxY + n, maxZ + n);
    }
}
