package com.bromax.exofall.port.ai;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.math.MathHelper;

/**
 * Stand-in for 1.20's SmoothSwimmingMoveControl: in water, turns towards the wanted point (at most {@code maxTurn}
 * degrees a tick) and swims straight at it, up and down included; on land it moves like any ground mob.
 */
public class SwimMoveHelper extends EntityMoveHelper {
    private final int maxTurn;
    private final float inWaterSpeed;

    public SwimMoveHelper(EntityLiving mob, int maxTurn, float inWaterSpeed) {
        super(mob);
        this.maxTurn = maxTurn;
        this.inWaterSpeed = inWaterSpeed;
    }

    @Override
    public void onUpdateMoveHelper() {
        if (!entity.isInWater()) {
            super.onUpdateMoveHelper();
            return;
        }
        entity.motionY += 0.005;   // slight lift: no sinking while idle
        if (action != Action.MOVE_TO || entity.getNavigator().noPath()) {
            entity.setAIMoveSpeed(0);
            entity.setMoveForward(0);
            entity.setMoveVertical(0);
            return;
        }
        double dx = posX - entity.posX, dy = posY - entity.posY, dz = posZ - entity.posZ;
        double d2 = dx * dx + dy * dy + dz * dz;
        if (d2 < 2.5E-7) {
            entity.setMoveForward(0);
            return;
        }
        float yaw = (float) (MathHelper.atan2(dz, dx) * (180 / Math.PI)) - 90;
        entity.rotationYaw = limitAngle(entity.rotationYaw, yaw, maxTurn);
        entity.renderYawOffset = entity.rotationYaw;
        float speed = (float) (this.speed * entity.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).getAttributeValue()) * inWaterSpeed;
        entity.setAIMoveSpeed(speed);
        double h = Math.sqrt(dx * dx + dz * dz);
        if (Math.abs(dy) > 1.0E-5 || Math.abs(h) > 1.0E-5) {
            float pitch = (float) -(MathHelper.atan2(dy, h) * (180 / Math.PI));
            pitch = MathHelper.clamp(MathHelper.wrapDegrees(pitch), -85, 85);
            entity.rotationPitch = limitAngle(entity.rotationPitch, pitch, 5);
        }
        float cos = MathHelper.cos(entity.rotationPitch * 0.017453292F);
        float sin = MathHelper.sin(entity.rotationPitch * 0.017453292F);
        entity.moveForward = cos * speed;
        entity.moveVertical = -sin * speed;
    }
}
