package com.bromax.exofall.port.ai;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.ai.EntityAITempt;
import net.minecraft.item.Item;

public class TemptGoal extends EntityAITempt {
    public TemptGoal(EntityCreature mob, double speed, Item item, boolean scared) {
        super(mob, speed, item, scared);
    }
}
