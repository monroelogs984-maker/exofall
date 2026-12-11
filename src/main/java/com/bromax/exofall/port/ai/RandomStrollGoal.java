package com.bromax.exofall.port.ai;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.ai.EntityAIWander;

public class RandomStrollGoal extends EntityAIWander {
    public RandomStrollGoal(EntityCreature mob, double speed) {
        super(mob, speed);
    }

    public RandomStrollGoal(EntityCreature mob, double speed, int interval) {
        super(mob, speed, interval);
    }

    // 1.20 names, so subclasses can override either set
    public boolean canUse() { return super.shouldExecute(); }
    public boolean canContinueToUse() { return super.shouldContinueExecuting(); }
    public void start() { super.startExecuting(); }
    public void stop() { super.resetTask(); }
    public void tick() { super.updateTask(); }
    @Override public boolean shouldExecute() { return canUse(); }
    @Override public boolean shouldContinueExecuting() { return canContinueToUse(); }
    @Override public void startExecuting() { start(); }
    @Override public void resetTask() { stop(); }
    @Override public void updateTask() { tick(); }
}
