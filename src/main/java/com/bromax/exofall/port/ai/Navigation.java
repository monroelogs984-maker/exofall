package com.bromax.exofall.port.ai;

import net.minecraft.entity.Entity;
import net.minecraft.pathfinding.Path;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.util.math.BlockPos;

import javax.annotation.Nullable;

/** 1.20 PathNavigation names over 1.12's PathNavigate. */
public final class Navigation {
    private final PathNavigate nav;

    public Navigation(PathNavigate nav) {
        this.nav = nav;
    }

    public PathNavigate unwrap() {
        return nav;
    }

    public boolean moveTo(double x, double y, double z, double speed) {
        return nav.tryMoveToXYZ(x, y, z, speed);
    }

    public boolean moveTo(Entity target, double speed) {
        return nav.tryMoveToEntityLiving(target, speed);
    }

    public boolean moveTo(@Nullable Path path, double speed) {
        return nav.setPath(path, speed);
    }

    @Nullable
    public Path createPath(BlockPos pos, int accuracy) {
        return nav.getPathToPos(pos);
    }

    @Nullable
    public Path createPath(Entity e, int accuracy) {
        return nav.getPathToEntityLiving(e);
    }

    @Nullable
    public Path createPath(double x, double y, double z, int accuracy) {
        return nav.getPathToXYZ(x, y, z);
    }

    public void stop() {
        nav.clearPath();
    }

    public boolean isDone() {
        return nav.noPath();
    }

    public boolean isInProgress() {
        return !nav.noPath();
    }

    @Nullable
    public Path getPath() {
        return nav.getPath();
    }

    public void setSpeedModifier(double speed) {
        nav.setSpeed(speed);
    }

    public boolean isStableDestination(BlockPos pos) {
        return nav.canEntityStandOnPos(pos);
    }

    @Nullable
    public BlockPos getTargetPos() {
        Path p = nav.getPath();
        if (p == null) return null;
        net.minecraft.pathfinding.PathPoint end = p.getFinalPathPoint();
        return end == null ? null : new BlockPos(end.x, end.y, end.z);
    }
}
