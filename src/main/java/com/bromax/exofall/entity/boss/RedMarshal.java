package com.bromax.exofall.entity.boss;

import com.bromax.exofall.entity.mob.Bug;
import com.bromax.exofall.entity.mob.BugSounds;
import com.bromax.exofall.entity.mob.colony.Scent;
import com.bromax.exofall.entity.mob.colony.Scentrunner;
import com.bromax.exofall.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * The Red Marshal: a huge army-ant commander. Moves:
 * <ul>
 *   <li>Mandible sweep: draws its jaws wide for 0.9 s, then sweeps a broad arc (36, knockback).</li>
 *   <li>Marching columns: orange pheromone lines light up on the floor for 1.5 s, then columns of ants charge down
 *       them (26). Step off the lines.</li>
 *   <li>Call: now and then a Scentrunner answers it (at most two at once).</li>
 *   <li>Burrow (enraged, half health): digs under and erupts, three times, wherever you have spent the most time in
 *       the last ten seconds (your strongest scent). The ground churns for 1.2 s first (40 in a circle).</li>
 * </ul>
 */
public class RedMarshal extends ExofallBoss {
    private static final int SWEEP = 1, COLUMNS = 2, CALL = 3, BURROW = 4;
    private static final int CD_SWEEP = 0, CD_COLUMNS = 1, CD_CALL = 2, CD_BURROW = 3;
    private static final int LINE_WARN = 30, LINE_RUN = 20;
    private static final double LINE_LENGTH = 18, LINE_WIDTH = 1.1;

    private final List<Vec3[]> lines = new ArrayList<>();
    private final List<LivingEntity> marched = new ArrayList<>();
    private final Deque<Vec3> trail = new ArrayDeque<>();
    private int eruptions;

    public RedMarshal(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level, BossEvent.BossBarColor.RED);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttrs(1100, 28, 12, 0.29);
    }

    @Override
    protected BugSounds sounds() {
        return new BugSounds(SoundEvents.SPIDER_AMBIENT, SoundEvents.IRON_GOLEM_HURT, SoundEvents.RAVAGER_DEATH, SoundEvents.SPIDER_STEP, 0.5f, 2.5f);
    }

    @Override
    protected void addTriggers(AnimationController<Bug> action) {
        for (String a : new String[] {"sweep", "columns", "call", "burrow", "erupt"}) {
            action.triggerableAnim(a, RawAnimation.begin().thenPlay("attack." + a));
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity t = getTarget();
        if (t != null && tickCount % 5 == 0) {   // where the target has been, last 10 s
            trail.addLast(t.position());
            while (trail.size() > 40) trail.removeFirst();
        }
    }

    @Override
    protected void fightTick(@Nullable LivingEntity target) {
        if (target == null) return;
        getLookControl().setLookAt(target, 30, 30);
        double d = Math.sqrt(distanceToSqr(target)) - getBbWidth() / 2;
        if (enraged() && ready(CD_BURROW)) {
            eruptions = 0;
            startMove(BURROW, "burrow");
        } else if (d <= 4.5 && ready(CD_SWEEP)) {
            startMove(SWEEP, "sweep");
        } else if (ready(CD_COLUMNS) && (d > 5 || random.nextFloat() < 0.02f)) {
            startMove(COLUMNS, "columns");
        } else if (ready(CD_CALL) && level().getEntitiesOfClass(Scentrunner.class, getBoundingBox().inflate(32)).size() < 2) {
            startMove(CALL, "call");
        } else if (d > 2.5) {
            getNavigation().moveTo(target, 1.0);
        }
    }

    @Override
    protected void tickMove(int m, int t, @Nullable LivingEntity target) {
        switch (m) {
            case SWEEP -> {
                if (t == 0 && target != null) lockedYaw = yawTo(target.position());
                if (t < 12 && target != null) lockedYaw = yawTo(target.position());
                faceYaw(lockedYaw);
                if (t == 18) {
                    Vec3 f = forward(lockedYaw);
                    playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.5f, 0.4f);
                    for (int a = -80; a <= 80; a += 32) particlesAt(ParticleTypes.SWEEP_ATTACK, position().add(forward(lockedYaw + a).scale(3.8)).add(0, 1.4, 0), 1, 0, 0);
                    push(f.x * 0.3, 0, f.z * 0.3);
                    hitCone(lockedYaw, 5.5, 100, 36, knock(this, 1.4, 0.35));
                }
                if (t >= 34) {
                    cooldown(CD_SWEEP, 50);
                    endMove();
                }
            }
            case COLUMNS -> columns(t, target);
            case CALL -> {
                if (t == 12) {
                    playSound(SoundEvents.RAVAGER_ROAR, 2f, 1.3f);
                    summon(ModEntities.SCENTRUNNER.get(), nearbyFloor(3, 6), target);
                }
                if (t >= 24) {
                    cooldown(CD_CALL, 600);
                    endMove();
                }
            }
            case BURROW -> burrow(t, target);
            default -> endMove();
        }
    }

    private void columns(int t, @Nullable LivingEntity target) {
        if (t == 0) {
            lines.clear();
            marched.clear();
            if (target == null) { endMove(); return; }
            lockedYaw = yawTo(target.position());
            Vec3 origin = position();
            for (int off : new int[] {-35, 0, 35}) lines.add(new Vec3[] {origin, forward(lockedYaw + off)});
            if (enraged()) lines.add(new Vec3[] {target.position().subtract(forward(lockedYaw + 90).scale(9)), forward(lockedYaw + 90)});
            playSound(SoundEvents.HONEY_BLOCK_SLIDE, 2.5f, 0.5f);
        }
        faceYaw(lockedYaw);
        if (t < LINE_WARN) {
            if (t % 4 == 0) for (Vec3[] l : lines) for (double s = 2; s < LINE_LENGTH; s += 0.8)
                particlesAt(Scent.TRAIL, l[0].add(l[1].scale(s)).add(0, 0.15, 0), 1, 0.05, 0);
            return;
        }
        double head = (t - LINE_WARN + 1) * (LINE_LENGTH / LINE_RUN);
        if (t % 3 == 0) playSound(SoundEvents.SPIDER_STEP, 2f, 1.4f);
        for (Vec3[] l : lines) {
            Vec3 at = l[0].add(l[1].scale(head));
            particlesAt(new BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.RED_TERRACOTTA.defaultBlockState()), at.add(0, 0.5, 0), 18, 0.5, 0.1);
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(LINE_WIDTH + 0.8, 1.5, LINE_WIDTH + 0.8), this::hittable)) {
                double dx = e.getX() - at.x, dz = e.getZ() - at.z, reach = LINE_WIDTH + e.getBbWidth() / 2;
                if (marched.contains(e) || dx * dx + dz * dz > reach * reach) continue;
                marched.add(e);
                if (hurtTarget(e, 26)) {
                    e.push(l[1].x * 0.8, 0.35, l[1].z * 0.8);
                    e.hurtMarked = true;
                }
            }
        }
        if (t >= LINE_WARN + LINE_RUN) {
            cooldown(CD_COLUMNS, 160);
            endMove();
        }
    }

    /** The spot the target has lingered at most: the remembered position with the most others around it. */
    private Vec3 strongestScent(@Nullable LivingEntity target) {
        Vec3 best = target != null ? target.position() : position();
        int score = -1;
        for (Vec3 a : trail) {
            int n = 0;
            for (Vec3 b : trail) if (a.distanceToSqr(b) < 6) n++;
            if (n > score) {
                score = n;
                best = a;
            }
        }
        final Vec3 used = best;
        trail.removeIf(p -> p.distanceToSqr(used) < 9);   // the next eruption picks somewhere else
        return best;
    }

    private void burrow(int t, @Nullable LivingEntity target) {
        int cycle = 50, start = 16;
        if (t < start) {
            particlesAt(new BlockParticleOption(ParticleTypes.BLOCK, getBlockStateOn()), position(), 12, 1.5, 0.1);
            return;
        }
        if (t == start) setHidden(true);
        int c = (t - start) % cycle;
        if (c == 0) lockedPoint = strongestScent(target);
        if (c < 24) {
            if (c % 3 == 0) particlesAt(new BlockParticleOption(ParticleTypes.BLOCK, level().getBlockState(BlockPos.containing(lockedPoint).below())), lockedPoint.add(0, 0.2, 0), 25, 1.8, 0.05);
            if (c % 8 == 0) playSound(SoundEvents.WARDEN_DIG, 1.2f, 1.2f);
        } else if (c == 24) {
            Vec3 p = lockedPoint;
            if (home != null && !com.bromax.exofall.world.ArenaLayout.inside(home, p)) p = Vec3.atBottomCenterOf(home);
            teleportTo(p.x, p.y, p.z);
            setHidden(false);
            triggerAnim("action", "erupt");
            playSound(SoundEvents.GENERIC_EXPLODE, 1.5f, 0.9f);
            particlesAt(new BlockParticleOption(ParticleTypes.BLOCK, getBlockStateOn()), p, 80, 2.5, 0.3);
            hitRadius(p, 3.6, 40, knock(this, 0.8, 0.8));
            eruptions++;
        } else if (c == cycle - 1) {
            if (eruptions >= 3) {
                cooldown(CD_BURROW, 500);
                endMove();
            } else {
                setHidden(true);
            }
        }
    }

    @Override
    protected void endMove() {
        super.endMove();
        setHidden(false);
    }

    @Override
    protected void onReset() {
        trail.clear();
        lines.clear();
        level().getEntitiesOfClass(Scentrunner.class, getBoundingBox().inflate(40)).forEach(net.minecraft.world.entity.Entity::discard);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (isHidden() && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
        return super.isInvulnerableTo(source);
    }
}
