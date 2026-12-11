package com.bromax.exofall.port.ai;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.ai.EntityAIAvoidEntity;

import java.util.function.Predicate;

public class AvoidEntityGoal<T extends Entity> extends EntityAIAvoidEntity<T> {
    public AvoidEntityGoal(EntityCreature mob, Class<T> cls, float distance, double walk, double sprint) {
        super(mob, cls, distance, walk, sprint);
    }

    /** {@code avoid} and {@code selector} both have to pass. */
    public AvoidEntityGoal(EntityCreature mob, Class<T> cls, Predicate<? super T> avoid, float distance, double walk, double sprint,
                           Predicate<? super T> selector) {
        super(mob, cls, t -> avoid.test(t) && selector.test(t), distance, walk, sprint);
    }
}
