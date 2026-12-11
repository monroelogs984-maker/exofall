package com.bromax.exofall.port.ai;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.ai.EntityAIAttackMelee;

public class MeleeAttackGoal extends EntityAIAttackMelee {
    protected final EntityCreature mob;

    public MeleeAttackGoal(EntityCreature mob, double speed, boolean followEvenIfNotSeen) {
        super(mob, speed, followEvenIfNotSeen);
        this.mob = mob;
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
