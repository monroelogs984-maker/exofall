package com.bromax.exofall.port.ai;

import net.minecraft.entity.ai.EntityAIBase;

import java.util.EnumSet;

/** 1.20's Goal method names over 1.12's EntityAIBase. */
public abstract class Goal extends EntityAIBase {
    /** Mutex bits as vanilla 1.12 uses them (target goals live in their own selector). */
    public enum Flag {
        MOVE(1), LOOK(2), JUMP(4), TARGET(1);
        final int bit;

        Flag(int bit) {
            this.bit = bit;
        }
    }

    private EnumSet<Flag> flags = EnumSet.noneOf(Flag.class);

    protected void setFlags(EnumSet<Flag> flags) {
        this.flags = EnumSet.copyOf(flags);
        int m = 0;
        for (Flag f : flags) m |= f.bit;
        setMutexBits(m);
    }

    public EnumSet<Flag> getFlags() {
        return flags.clone();
    }

    public abstract boolean canUse();

    public boolean canContinueToUse() {
        return canUse();
    }

    public void start() {}

    public void stop() {}

    public void tick() {}

    public boolean isInterruptable() {
        return true;
    }

    public boolean requiresUpdateEveryTick() {
        return true;
    }

    /** 1.20 halves goal ticks unless requiresUpdateEveryTick; 1.12 ticks every tick, so delays stay as written. */
    protected int adjustedTickDelay(int ticks) {
        return ticks;
    }

    protected static int reducedTickDelay(int ticks) {
        return ticks;
    }

    @Override
    public final boolean shouldExecute() {
        return canUse();
    }

    @Override
    public final boolean shouldContinueExecuting() {
        return canContinueToUse();
    }

    @Override
    public final void startExecuting() {
        start();
    }

    @Override
    public final void resetTask() {
        stop();
    }

    @Override
    public final void updateTask() {
        tick();
    }

    @Override
    public final boolean isInterruptible() {
        return isInterruptable();
    }
}
