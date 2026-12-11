package com.bromax.exofall.port.ai;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.ai.EntityAILookIdle;

public class RandomLookAroundGoal extends EntityAILookIdle {
    public RandomLookAroundGoal(EntityLiving mob) {
        super(mob);
    }
}
