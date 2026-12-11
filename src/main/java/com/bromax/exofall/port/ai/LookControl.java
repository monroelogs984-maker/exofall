package com.bromax.exofall.port.ai;

import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.EntityLookHelper;
import net.minecraft.util.math.Vec3d;

/** 1.20 LookControl names over 1.12's EntityLookHelper. */
public final class LookControl {
    private final EntityLookHelper look;

    public LookControl(EntityLookHelper look) {
        this.look = look;
    }

    public void setLookAt(Entity e) {
        look.setLookPositionWithEntity(e, 10, 40);
    }

    public void setLookAt(Entity e, float yawSpeed, float pitchSpeed) {
        look.setLookPositionWithEntity(e, yawSpeed, pitchSpeed);
    }

    public void setLookAt(double x, double y, double z) {
        look.setLookPosition(x, y, z, 10, 40);
    }

    public void setLookAt(double x, double y, double z, float yawSpeed, float pitchSpeed) {
        look.setLookPosition(x, y, z, yawSpeed, pitchSpeed);
    }

    public void setLookAt(Vec3d v) {
        setLookAt(v.x, v.y, v.z);
    }
}
