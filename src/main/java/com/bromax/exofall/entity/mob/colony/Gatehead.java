package com.bromax.exofall.entity.mob.colony;

import com.bromax.exofall.entity.mob.Bug;
import com.bromax.exofall.entity.mob.BugSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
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
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * Colony soldier with a head like a gate: hits from the front do 20% damage. From 5-11 blocks it lowers its head for
 * 1 s and charges in a straight line. Sidestep it: if it runs into a wall it is stunned for 3 s, shield down.
 */
public class Gatehead extends Bug implements Enemy {
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(Gatehead.class, EntityDataSerializers.INT);
    private static final int WALK_PHASE = 0, LOWER = 1, CHARGE = 2, STUNNED = 3;
    private static final RawAnimation LOWERED = RawAnimation.begin().thenPlayAndHold("attack.windup");
    private static final RawAnimation DAZED = RawAnimation.begin().thenLoop("misc.stunned");
    private static final RawAnimation BLOCK = RawAnimation.begin().thenPlay("misc.block");
    private static final BugSounds SOUNDS = BugSounds.of(null, SoundEvents.IRON_GOLEM_HURT, SoundEvents.SILVERFISH_DEATH, SoundEvents.SPIDER_STEP, 0.55f);

    static final float FRONT_TAKEN = 0.2f, CHARGE_DAMAGE = 26;
    static final double FRONT_CONE = 0.5;

    private int timer, cooldown = 40;
    private Vec3 run = Vec3.ZERO;
    private boolean struck;

    public Gatehead(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 14;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attrs(95, 16, 10, 0.22).add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.FOLLOW_RANGE, 40);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PHASE, WALK_PHASE);
    }

    @Override
    protected BugSounds sounds() {
        return SOUNDS;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true) {
            @Override public boolean canUse() { return entityData.get(PHASE) == WALK_PHASE && super.canUse(); }
            @Override public boolean canContinueToUse() { return entityData.get(PHASE) == WALK_PHASE && super.canContinueToUse(); }
        });
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        AntGoals.targets(this, targetSelector);
    }

    @Override
    public int getHeadRotSpeed() {
        return 4;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel sl)) return;
        if (cooldown > 0) cooldown--;
        LivingEntity t = getTarget();
        switch (entityData.get(PHASE)) {
            case WALK_PHASE -> {
                if (isTamedPet() || cooldown > 0 || t == null || !onGround()) return;
                double d = distanceTo(t);
                if (d >= 5 && d <= 11 && hasLineOfSight(t)) {
                    entityData.set(PHASE, LOWER);
                    timer = 0;
                    playSound(SoundEvents.RAVAGER_ATTACK, 1.0f, 1.4f);
                }
            }
            case LOWER -> {
                getNavigation().stop();
                if (t != null && timer < 14) {
                    run = t.position().subtract(position()).multiply(1, 0, 1).normalize();
                    face(run);
                }
                if (timer % 4 == 0) sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.1, getZ(), 3, 0.5, 0, 0.5, 0.02);
                if (++timer >= 20) {
                    entityData.set(PHASE, CHARGE);
                    timer = 0;
                    struck = false;
                }
            }
            case CHARGE -> {
                getNavigation().stop();
                face(run);
                setDeltaMovement(run.x * 0.62, getDeltaMovement().y, run.z * 0.62);
                if (!struck && t != null && getBoundingBox().inflate(0.4).intersects(t.getBoundingBox())) {
                    struck = true;
                    if (t.hurt(damageSources().mobAttack(this), CHARGE_DAMAGE)) {
                        t.push(run.x * 1.4, 0.45, run.z * 1.4);
                        t.hurtMarked = true;
                    }
                }
                if (horizontalCollision && timer > 2 && !struck) {
                    entityData.set(PHASE, STUNNED);
                    timer = 0;
                    playSound(SoundEvents.ANVIL_LAND, 0.8f, 0.6f);
                    sl.sendParticles(ParticleTypes.CRIT, getX(), getY() + 1.4, getZ(), 20, 0.5, 0.2, 0.5, 0.1);
                } else if (++timer >= 24 || horizontalCollision) {
                    calm();
                }
            }
            case STUNNED -> {
                getNavigation().stop();
                setDeltaMovement(0, getDeltaMovement().y, 0);
                if (timer % 8 == 0) sl.sendParticles(ParticleTypes.CRIT, getX(), getY() + 1.5, getZ(), 3, 0.4, 0.1, 0.4, 0);
                if (++timer >= 60) calm();
            }
            default -> calm();
        }
    }

    private void calm() {
        entityData.set(PHASE, WALK_PHASE);
        cooldown = 100;
        timer = 0;
    }

    private void face(Vec3 dir) {
        float yaw = (float) (net.minecraft.util.Mth.atan2(dir.z, dir.x) * net.minecraft.util.Mth.RAD_TO_DEG) - 90f;
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Vec3 from = source.getSourcePosition();
        if (from != null && entityData.get(PHASE) != STUNNED && !source.is(DamageTypeTags.BYPASSES_ARMOR) && !source.is(DamageTypeTags.BYPASSES_SHIELD)) {
            Vec3 facing = Vec3.directionFromRotation(0, yBodyRot);
            Vec3 to = from.subtract(position()).multiply(1, 0, 1);
            if (to.lengthSqr() > 1.0E-4 && facing.dot(to.normalize()) > FRONT_CONE) {
                amount *= FRONT_TAKEN;
                playSound(SoundEvents.SHIELD_BLOCK, 1.0f, 0.5f + random.nextFloat() * 0.2f);
                triggerAnim("action", "block");
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void addTriggers(AnimationController<Bug> action) {
        action.triggerableAnim("block", BLOCK);
    }

    @Override
    protected RawAnimation baseAnimation(AnimationState<? extends Bug> state) {
        return switch (entityData.get(PHASE)) {
            case LOWER, CHARGE -> LOWERED;
            case STUNNED -> DAZED;
            default -> super.baseAnimation(state);
        };
    }
}
