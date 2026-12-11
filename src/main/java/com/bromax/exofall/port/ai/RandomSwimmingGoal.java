package com.bromax.exofall.port.ai;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.ai.EntityAIWander;

/** 1.12 has no swim-wander; water mobs wander with the plain goal (their navigator keeps them in water). */
public class RandomSwimmingGoal extends EntityAIWander {
    public RandomSwimmingGoal(EntityCreature mob, double speed, int interval) {
        super(mob, speed, interval);
    }
}
