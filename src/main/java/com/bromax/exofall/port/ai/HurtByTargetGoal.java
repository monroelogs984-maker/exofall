package com.bromax.exofall.port.ai;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.ai.EntityAIHurtByTarget;

public class HurtByTargetGoal extends EntityAIHurtByTarget {
    private boolean alert;

    public HurtByTargetGoal(EntityCreature mob) {
        super(mob, false);
    }

    public HurtByTargetGoal setAlertOthers() {
        alert = true;
        return this;
    }

    public void start() {
        super.startExecuting();
        if (alert) alertOthers();
    }

    // 1.20 names, so subclasses can override either set
    public boolean canUse() { return super.shouldExecute(); }
    public boolean canContinueToUse() { return super.shouldContinueExecuting(); }
    public void stop() { super.resetTask(); }
    public void tick() { super.updateTask(); }
    @Override public boolean shouldExecute() { return canUse(); }
    @Override public boolean shouldContinueExecuting() { return canContinueToUse(); }
    @Override public void startExecuting() { start(); }
    @Override public void resetTask() { stop(); }
    @Override public void updateTask() { tick(); }
}
