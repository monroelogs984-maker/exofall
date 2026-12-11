package com.bromax.exofall.port;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** 1.20 Vec3 helpers missing from 1.12's Vec3d. */
public final class V {
    public static Vec3d atBottomCenterOf(BlockPos p) { return new Vec3d(p.getX() + 0.5, p.getY(), p.getZ() + 0.5); }
    public static Vec3d atCenterOf(BlockPos p) { return new Vec3d(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5); }
    public static Vec3d multiply(Vec3d v, double x, double y, double z) { return new Vec3d(v.x * x, v.y * y, v.z * z); }
    public static Vec3d multiply(Vec3d v, Vec3d m) { return new Vec3d(v.x * m.x, v.y * m.y, v.z * m.z); }
    public static double horizontalDistance(Vec3d v) { return Math.sqrt(v.x * v.x + v.z * v.z); }
    public static double horizontalDistanceSqr(Vec3d v) { return v.x * v.x + v.z * v.z; }
    public static Vec3d with(Vec3d v, char axis, double value) {
        return axis == 'x' ? new Vec3d(value, v.y, v.z) : axis == 'y' ? new Vec3d(v.x, value, v.z) : new Vec3d(v.x, v.y, value);
    }
    public static Vec3d directionFromRotation(float pitch, float yaw) {
        float f = (float) Math.cos(-yaw * 0.017453292F - (float) Math.PI), f1 = (float) Math.sin(-yaw * 0.017453292F - (float) Math.PI);
        float f2 = (float) -Math.cos(-pitch * 0.017453292F), f3 = (float) Math.sin(-pitch * 0.017453292F);
        return new Vec3d(f1 * f2, f3, f * f2);
    }

    private V() {}
}
