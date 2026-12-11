package com.bromax.exofall.port.ai;

import net.minecraft.entity.ai.EntityMoveHelper;

/** 1.20 MoveControl names over 1.12's EntityMoveHelper. */
public final class MoveControl {
    private final EntityMoveHelper move;

    public MoveControl(EntityMoveHelper move) {
        this.move = move;
    }

    public void setWantedPosition(double x, double y, double z, double speed) {
        move.setMoveTo(x, y, z, speed);
    }

    public boolean hasWanted() {
        return move.isUpdating();
    }

    public double getWantedX() { return move.getX(); }
    public double getWantedY() { return move.getY(); }
    public double getWantedZ() { return move.getZ(); }

    public double getSpeedModifier() {
        return move.getSpeed();
    }

    public void strafe(float forward, float strafe) {
        move.strafe(forward, strafe);
    }
}
