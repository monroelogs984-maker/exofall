package com.bromax.exofall.port.ai;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.ai.EntityAIPanic;

public class PanicGoal extends EntityAIPanic {
    public PanicGoal(EntityCreature mob, double speed) {
        super(mob, speed);
    }
}
