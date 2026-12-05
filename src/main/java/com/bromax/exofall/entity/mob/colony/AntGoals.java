package com.bromax.exofall.entity.mob.colony;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;

/** Targeting shared by the fighting ants: notice players up close, follow a scented one from much further. */
final class AntGoals {
    static final double NEAR = 14;

    static void targets(Mob mob, GoalSelector targets) {
        targets.addGoal(1, new HurtByTargetGoal((net.minecraft.world.entity.PathfinderMob) mob));
        // the scent trail: no line of sight needed, searched over the whole follow range
        targets.addGoal(2, new NearestAttackableTargetGoal<>(mob, Player.class, 10, false, false, p -> Scent.marked(p)));
        targets.addGoal(3, new NearestAttackableTargetGoal<>(mob, Player.class, true) {
            @Override
            protected double getFollowDistance() {
                return NEAR;
            }
        });
    }

    private AntGoals() {}
}
