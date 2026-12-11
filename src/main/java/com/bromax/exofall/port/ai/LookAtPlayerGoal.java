package com.bromax.exofall.port.ai;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.ai.EntityAIWatchClosest;

public class LookAtPlayerGoal extends EntityAIWatchClosest {
    public LookAtPlayerGoal(EntityLiving mob, Class<? extends Entity> watched, float distance) {
        super(mob, watched, distance);
    }
}
