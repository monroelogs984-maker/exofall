package com.bromax.exofall.entity.mob.colony;

import com.bromax.exofall.entity.mob.Bug;
import com.bromax.exofall.entity.mob.BugSounds;
import com.bromax.exofall.registry.ModEffects;
import com.bromax.exofall.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.RawAnimation;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;

import java.util.UUID;

/**
 * Colony scout. Sees you, raises its antennae for 1.5 s (the tell), marks you with scent and runs for help. If it is
 * still alive 6 s later, two soldiers come to it and follow the trail. Kill it first and the scent goes with it.
 */
public class Scentrunner extends Bug implements Enemy {
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(Scentrunner.class, EntityDataSerializers.INT);
    private static final int IDLE_PHASE = 0, SIGNAL = 1, FLEE = 2;
    private static final RawAnimation SIGNALLING = RawAnimation.begin().thenPlayAndHold("attack.windup");
    private static final BugSounds SOUNDS = BugSounds.of(null, SoundEvents.SILVERFISH_HURT, SoundEvents.SILVERFISH_DEATH, SoundEvents.SPIDER_STEP, 1.5f);

    static final int SIGNAL_TICKS = 30, FLEE_TICKS = 120, REST = 400;
    static final double NOTICE = 14;

    private int timer, cooldown = 20;
    private UUID marked;

    public Scentrunner(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attrs(24, 4, 0, 0.34);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PHASE, IDLE_PHASE);
    }

    @Override
    protected BugSounds sounds() {
        return SOUNDS;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel sl)) return;
        if (cooldown > 0) cooldown--;
        int phase = entityData.get(PHASE);
        Player p = marked == null ? null : sl.getPlayerByUUID(marked);
        switch (phase) {
            case IDLE_PHASE -> {
                if (cooldown > 0 || tickCount % 5 != 0) return;
                Player near = sl.getNearestPlayer(getX(), getY(), getZ(), NOTICE, EntitySelector.NO_CREATIVE_OR_SPECTATOR);
                if (near != null && hasLineOfSight(near) && !Scent.marked(near)) {
                    marked = near.getUUID();
                    timer = 0;
                    entityData.set(PHASE, SIGNAL);
                    playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 0.7f);
                }
            }
            case SIGNAL -> {
                getNavigation().stop();
                if (p == null || distanceToSqr(p) > 24 * 24) { rest(60); return; }
                getLookControl().setLookAt(p, 60, 30);
                if (timer % 5 == 0) sl.sendParticles(Scent.TRAIL, getX(), getY() + getBbHeight() + 0.2, getZ(), 6, 0.2, 0.2, 0.2, 0);
                if (++timer >= SIGNAL_TICKS) {
                    if (distanceToSqr(p) <= NOTICE * NOTICE && hasLineOfSight(p)) {
                        Scent.mark(p);
                        entityData.set(PHASE, FLEE);
                        timer = 0;
                    } else {
                        rest(60);   // you broke line of sight: no mark
                    }
                }
            }
            case FLEE -> {
                if (p == null) { rest(REST); return; }
                if (getNavigation().isDone() || timer % 20 == 0) {
                    Vec3 away = DefaultRandomPos.getPosAway(this, 14, 6, p.position());
                    if (away != null) getNavigation().moveTo(away.x, away.y, away.z, 1.25);
                }
                if (timer % 4 == 0) sl.sendParticles(Scent.TRAIL, getX(), getY() + 0.4, getZ(), 2, 0.15, 0.1, 0.15, 0);
                if (++timer >= FLEE_TICKS) {
                    if (Scent.marked(p)) reinforce(sl, p);
                    rest(REST);
                }
            }
            default -> rest(REST);
        }
    }

    private void rest(int ticks) {
        entityData.set(PHASE, IDLE_PHASE);
        cooldown = ticks;
        timer = 0;
        marked = null;
    }

    /** It got away: two soldiers answer. */
    private void reinforce(ServerLevel sl, Player target) {
        playSound(SoundEvents.RAVAGER_ROAR, 0.8f, 1.8f);
        if (sl.getEntitiesOfClass(Gatehead.class, getBoundingBox().inflate(32)).size() >= 4) return;
        for (int i = 0; i < 2; i++) {
            Mob m = (i == 0 ? ModEntities.GATEHEAD : ModEntities.TRAPJAW).get().create(sl);
            if (m == null) continue;
            m.moveTo(getX() + (i - 0.5), getY(), getZ(), getYRot(), 0);
            m.finalizeSpawn(sl, sl.getCurrentDifficultyAt(blockPosition()), MobSpawnType.MOB_SUMMONED, null);
            if (!sl.noCollision(m)) m.moveTo(getX(), getY(), getZ());
            m.setTarget(target);
            sl.addFreshEntity(m);
            sl.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + 0.5, m.getZ(), 15, 0.5, 0.4, 0.5, 0.02);
        }
    }

    @Override
    public void die(net.minecraft.world.damagesource.DamageSource source) {
        if (entityData.get(PHASE) == FLEE && marked != null && level() instanceof ServerLevel sl) {
            Player p = sl.getPlayerByUUID(marked);
            if (p != null) p.removeEffect(ModEffects.SCENTED);
        }
        super.die(source);
    }

    @Override
    protected RawAnimation baseAnimation(AnimationState<? extends Bug> state) {
        return entityData.get(PHASE) == SIGNAL ? SIGNALLING : super.baseAnimation(state);
    }
}
