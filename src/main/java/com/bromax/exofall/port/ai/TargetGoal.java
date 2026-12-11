package com.bromax.exofall.port.ai;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAITarget;

import javax.annotation.Nullable;
import java.util.EnumSet;

/** 1.20's TargetGoal names over 1.12's EntityAITarget. */
public abstract class TargetGoal extends EntityAITarget {
    protected final EntityLiving mob;
    @Nullable protected EntityLivingBase targetMob;

    protected TargetGoal(EntityLiving mob, boolean mustSee) {
        super((EntityCreature) mob, mustSee);
        this.mob = mob;
    }

    protected void setFlags(EnumSet<Goal.Flag> flags) {
        int m = 0;
        for (Goal.Flag f : flags) m |= f.bit;
        setMutexBits(m);
    }

    public abstract boolean canUse();

    public boolean canContinueToUse() {
        return super.shouldContinueExecuting();
    }

    public void start() {
        super.startExecuting();
    }

    public void stop() {
        super.resetTask();
    }

    public void tick() {}

    /** 1.20 canAttack(target, conditions): the conditions are folded into isSuitableTarget. */
    protected boolean canAttack(@Nullable EntityLivingBase target, @Nullable Object conditions) {
        return isSuitableTarget(target, false);
    }

    @Override public final boolean shouldExecute() { return canUse(); }
    @Override public final boolean shouldContinueExecuting() { return canContinueToUse(); }
    @Override public final void startExecuting() { start(); }
    @Override public final void resetTask() { stop(); }
    @Override public final void updateTask() { tick(); }
}
