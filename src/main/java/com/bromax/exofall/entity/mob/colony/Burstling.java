package com.bromax.exofall.entity.mob.colony;

import com.bromax.exofall.entity.mob.Bug;
import com.bromax.exofall.entity.mob.BugSounds;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * Dungeon suicide defender. Within 3 blocks it stops and swells for 1.5 s, then bursts: 18 damage and sticky resin
 * (heavy slowness) within 3.5 blocks. Back away while it swells, or kill it first and it never goes off.
 */
public class Burstling extends Bug implements Enemy {
    private static final EntityDataAccessor<Boolean> SWELLING = SynchedEntityData.defineId(Burstling.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation SWELL = RawAnimation.begin().thenPlayAndHold("attack.windup");
    private static final BugSounds SOUNDS = BugSounds.of(null, SoundEvents.SILVERFISH_HURT, SoundEvents.SLIME_DEATH, SoundEvents.SPIDER_STEP, 1.2f);
    static final int FUSE = 30;
    static final double TRIGGER = 2.8, RADIUS = 3.5;
    static final float DAMAGE = 18;
    private int fuse;

    public Burstling(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attrs(22, 3, 0, 0.32).add(Attributes.FOLLOW_RANGE, 40);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SWELLING, false);
    }

    @Override
    protected BugSounds sounds() {
        return SOUNDS;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true) {
            @Override public boolean canUse() { return !entityData.get(SWELLING) && super.canUse(); }
            @Override public boolean canContinueToUse() { return !entityData.get(SWELLING) && super.canContinueToUse(); }
            @Override protected boolean canPerformAttack(LivingEntity e) { return false; }
        });
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        AntGoals.targets(this, targetSelector);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel sl)) return;
        LivingEntity t = getTarget();
        if (!entityData.get(SWELLING)) {
            if (t != null && distanceTo(t) <= TRIGGER && hasLineOfSight(t)) {
                entityData.set(SWELLING, true);
                fuse = 0;
                playSound(SoundEvents.CREEPER_PRIMED, 1.0f, 1.6f);
            }
            return;
        }
        getNavigation().stop();
        if (fuse % 4 == 0) sl.sendParticles(ParticleTypes.FALLING_HONEY, getX(), getY() + 0.8, getZ(), 4, 0.35, 0.3, 0.35, 0);
        if (++fuse >= FUSE) burst(sl);
    }

    private void burst(ServerLevel sl) {
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.HONEY_BLOCK.defaultBlockState()), getX(), getY() + 0.5, getZ(), 80, 1.4, 0.6, 1.4, 0.2);
        playSound(SoundEvents.HONEY_BLOCK_BREAK, 2.0f, 0.5f);
        playSound(SoundEvents.GENERIC_EXPLODE.value(), 0.7f, 1.7f);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RADIUS),
                e -> e != this && e.isAlive() && !(e instanceof Bug b && !b.isTamedPet()) && e.distanceToSqr(this) <= RADIUS * RADIUS)) {
            if (e.hurt(damageSources().mobAttack(this), DAMAGE)) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3), this);
        }
        discard();
    }

    @Override
    protected RawAnimation baseAnimation(AnimationState<? extends Bug> state) {
        return entityData.get(SWELLING) ? SWELL : super.baseAnimation(state);
    }
}
