package com.bromax.exofall.entity.mob.colony;

import com.bromax.exofall.entity.mob.Bug;
import com.bromax.exofall.entity.mob.BugSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;

/**
 * Dungeon ambusher. In reach, it opens its jaws and clicks three times over 0.9 s, then snaps: 22 damage and you are
 * flung back and up. Step out of reach during the clicks.
 */
public class Trapjaw extends Bug implements Enemy {
    private static final EntityDataAccessor<Boolean> COCKED = SynchedEntityData.defineId(Trapjaw.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation OPEN = RawAnimation.begin().thenPlayAndHold("attack.windup");
    private static final BugSounds SOUNDS = BugSounds.of(null, SoundEvents.SPIDER_HURT, SoundEvents.SPIDER_DEATH, SoundEvents.SPIDER_STEP, 0.9f);
    static final int CLICKS = 18, COOLDOWN = 50;
    static final double REACH = 3.2;
    static final float SNAP = 22;

    private int timer, cooldown = 20;

    public Trapjaw(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 11;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attrs(55, 8, 4, 0.31).add(Attributes.FOLLOW_RANGE, 40);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(COCKED, false);
    }

    @Override
    protected BugSounds sounds() {
        return SOUNDS;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true) {
            @Override public boolean canUse() { return !entityData.get(COCKED) && super.canUse(); }
            @Override public boolean canContinueToUse() { return !entityData.get(COCKED) && super.canContinueToUse(); }
            @Override protected void checkAndPerformAttack(LivingEntity e, double distSqr) { if (cooldown > 0) super.checkAndPerformAttack(e, distSqr); }
        });
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        AntGoals.targets(this, targetSelector);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel sl)) return;
        LivingEntity t = getTarget();
        if (!entityData.get(COCKED)) {
            if (cooldown > 0) cooldown--;
            else if (t != null && distanceTo(t) <= REACH && hasLineOfSight(t)) {
                entityData.set(COCKED, true);
                timer = 0;
            }
            return;
        }
        getNavigation().stop();
        if (t != null && timer < 12) {
            getLookControl().setLookAt(t, 60, 40);
            float yaw = (float) (net.minecraft.util.Mth.atan2(t.getZ() - getZ(), t.getX() - getX()) * net.minecraft.util.Mth.RAD_TO_DEG) - 90f;
            setYRot(yaw);
            yBodyRot = yaw;
        }
        if (timer % 6 == 0 && timer < CLICKS) {
            playSound(SoundEvents.LEVER_CLICK, 1.6f, 1.4f + timer * 0.03f);
            Vec3 f = Vec3.directionFromRotation(0, yBodyRot);
            sl.sendParticles(ParticleTypes.CRIT, getX() + f.x, getY() + 0.6, getZ() + f.z, 4, 0.2, 0.1, 0.2, 0);
        }
        if (++timer < CLICKS) return;
        triggerAnim("action", "attack");
        playSound(SoundEvents.ANVIL_LAND, 0.7f, 1.9f);
        if (t != null && distanceTo(t) <= REACH + 0.6) {
            Vec3 to = t.position().subtract(position()).multiply(1, 0, 1).normalize();
            if (to.dot(Vec3.directionFromRotation(0, yBodyRot)) > 0.4 && t.hurt(damageSources().mobAttack(this), SNAP)) {
                t.push(to.x * 1.3, 0.75, to.z * 1.3);
                t.hurtMarked = true;
            }
        }
        entityData.set(COCKED, false);
        cooldown = COOLDOWN;
    }

    @Override
    protected RawAnimation baseAnimation(AnimationState<? extends Bug> state) {
        return entityData.get(COCKED) ? OPEN : super.baseAnimation(state);
    }
}
