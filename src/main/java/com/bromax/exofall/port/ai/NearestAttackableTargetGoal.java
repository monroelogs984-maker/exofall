package com.bromax.exofall.port.ai;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;

import javax.annotation.Nullable;
import java.util.function.Predicate;

public class NearestAttackableTargetGoal<T extends EntityLivingBase> extends EntityAINearestAttackableTarget<T> {
    public NearestAttackableTargetGoal(EntityCreature mob, Class<T> cls, boolean mustSee) {
        super(mob, cls, mustSee);
    }

    /** {@code interval}: 1.20 rolls 1 in interval per tick, as 1.12's targetChance does. */
    public NearestAttackableTargetGoal(EntityCreature mob, Class<T> cls, int interval, boolean mustSee, boolean mustReach,
                                       @Nullable Predicate<? super T> filter) {
        super(mob, cls, interval, mustSee, mustReach, filter == null ? null : t -> filter.test(t));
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
