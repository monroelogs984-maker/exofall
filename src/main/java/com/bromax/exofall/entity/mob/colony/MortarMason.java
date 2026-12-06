package com.bromax.exofall.entity.mob.colony;

import com.bromax.exofall.entity.mob.Bug;
import com.bromax.exofall.entity.mob.BugSounds;
import com.bromax.exofall.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;

/**
 * Neutral builder. Leaves you alone until hurt; then it throws up a mortar wall between you (3 wide, 2 high, at most
 * once every 8 s) and bites if you get round it. The walls can be dug through and crumble after a minute.
 */
public class MortarMason extends Bug {
    private static final BugSounds SOUNDS = BugSounds.of(null, SoundEvents.SILVERFISH_HURT, SoundEvents.SILVERFISH_DEATH, SoundEvents.SPIDER_STEP, 0.8f);
    static final int WALL_COOLDOWN = 160;
    private int cooldown;

    public MortarMason(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 6;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attrs(40, 8, 4, 0.26);
    }

    @Override
    protected BugSounds sounds() {
        return SOUNDS;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (cooldown > 0) cooldown--;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && cooldown == 0 && isAlive() && source.getEntity() instanceof LivingEntity attacker && level() instanceof ServerLevel sl
                && distanceToSqr(attacker) > 2) {
            if (wall(sl, attacker) > 0) {
                cooldown = WALL_COOLDOWN;
                triggerAnim("action", "build");
                playSound(SoundEvents.MUD_PLACE, 1.5f, 0.7f);
            }
        }
        return hit;
    }

    /** A 3x2 wall one step toward the attacker. Never replaces anything solid or traps an entity inside. */
    public int wall(ServerLevel level, LivingEntity from) {
        Direction d = Direction.getNearest((float) (from.getX() - getX()), 0f, (float) (from.getZ() - getZ()));
        if (d.getAxis().isVertical()) d = Direction.NORTH;
        // the first row of blocks that doesn't overlap the mason's own (wide) body
        BlockPos base = BlockPos.containing(position().add(Vec3.atLowerCornerOf(d.getNormal()).scale(getBbWidth() / 2 + 1.0)));
        BlockState mortar = ModBlocks.ANT_MORTAR.get().defaultBlockState();
        int placed = 0;
        for (int side = -1; side <= 1; side++) for (int up = 0; up < 2; up++) {
            BlockPos p = base.relative(d.getClockWise(), side).above(up);
            if (!level.getBlockState(p).canBeReplaced() || !level.getFluidState(p).isEmpty()) continue;
            if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(p)).isEmpty()) continue;
            level.setBlockAndUpdate(p, mortar);
            placed++;
        }
        return placed;
    }

    @Override
    protected void addTriggers(AnimationController<Bug> action) {
        action.triggerableAnim("build", RawAnimation.begin().thenPlay("attack.build"));
    }
}
