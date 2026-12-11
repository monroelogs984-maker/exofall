package com.bromax.exofall.entity.boss;

import com.bromax.exofall.registry.*;
import com.bromax.exofall.block.*;
import com.bromax.exofall.world.*;
import net.minecraft.block.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import com.bromax.exofall.port.*;
import com.bromax.exofall.port.ai.*;
import com.bromax.exofall.port.ai.Goal.Flag;
import com.bromax.exofall.port.anim.*;
import com.bromax.exofall.entity.mob.*;
import com.bromax.exofall.entity.mob.pet.*;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.attributes.*;
import net.minecraft.entity.item.*;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.*;
import net.minecraft.util.text.*;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.WorldServer;
import software.bernie.geckolib3.core.manager.AnimationFactory;
import javax.annotation.Nullable;
import java.util.function.*;
import net.minecraft.entity.ai.*;
import net.minecraft.world.BossInfo;
import net.minecraft.world.BossInfoServer;
import net.minecraft.inventory.InventoryBasic;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.entity.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraft.pathfinding.*;
import java.util.*;
import com.bromax.exofall.entity.mob.Bug;
import com.bromax.exofall.entity.mob.BugSounds;
import com.bromax.exofall.entity.mob.colony.Scent;
import com.bromax.exofall.entity.mob.colony.Scentrunner;
import com.bromax.exofall.registry.ModEntities;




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

    private final List<Vec3d[]> lines = new ArrayList<>();
    private final List<EntityLivingBase> marched = new ArrayList<>();
    private final Deque<Vec3d> trail = new ArrayDeque<>();
    private int eruptions;

    public RedMarshal(World level) {
        super(level, BossInfo.Color.RED);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttrs(1100, 28, 12, 0.29);
    }

    @Override
    protected BugSounds sounds() {
        return new BugSounds(SoundEvents.ENTITY_SPIDER_AMBIENT, SoundEvents.ENTITY_IRONGOLEM_HURT, SoundEvents.ENTITY_POLAR_BEAR_DEATH, SoundEvents.ENTITY_SPIDER_STEP, 0.5f, 2.5f);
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
        EntityLivingBase t = getTarget();
        if (t != null && ticksExisted % 5 == 0) {   // where the target has been, last 10 s
            trail.addLast(E.position(t));
            while (trail.size() > 40) trail.removeFirst();
        }
    }

    @Override
    protected void fightTick(@Nullable EntityLivingBase target) {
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
        } else if (ready(CD_CALL) && E.getEntitiesOfClass(level(), Scentrunner.class, getBoundingBox().grow(32)).size() < 2) {
            startMove(CALL, "call");
        } else if (d > 2.5) {
            getNavigation().moveTo(target, 1.0);
        }
    }

    @Override
    protected void tickMove(int m, int t, @Nullable EntityLivingBase target) {
        switch (m) {
            case SWEEP: {
                if (t == 0 && target != null) lockedYaw = yawTo(E.position(target));
                if (t < 12 && target != null) lockedYaw = yawTo(E.position(target));
                faceYaw(lockedYaw);
                if (t == 18) {
                    Vec3d f = forward(lockedYaw);
                    playSound(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 2.5f, 0.4f);
                    for (int a = -80; a <= 80; a += 32) particlesAt(EnumParticleTypes.SWEEP_ATTACK, position().add(forward(lockedYaw + a).scale(3.8)).addVector(0, 1.4, 0), 1, 0, 0);
                    push(f.x * 0.3, 0, f.z * 0.3);
                    hitCone(lockedYaw, 5.5, 100, 36, knock(this, 1.4, 0.35));
                }
                if (t >= 34) {
                    cooldown(CD_SWEEP, 50);
                    endMove();
                }
            } break;
            case COLUMNS: columns(t, target); break;
            case CALL: {
                if (t == 12) {
                    playSound(SoundEvents.ENTITY_ENDERDRAGON_GROWL, 2f, 1.3f);
                    summon(ModEntities.SCENTRUNNER.get(), nearbyFloor(3, 6), target);
                }
                if (t >= 24) {
                    cooldown(CD_CALL, 600);
                    endMove();
                }
            } break;
            case BURROW: burrow(t, target); break;
            default: endMove(); break;
        }
    }

    private void columns(int t, @Nullable EntityLivingBase target) {
        if (t == 0) {
            lines.clear();
            marched.clear();
            if (target == null) { endMove(); return; }
            lockedYaw = yawTo(E.position(target));
            Vec3d origin = position();
            for (int off : new int[] {-35, 0, 35}) lines.add(new Vec3d[] {origin, forward(lockedYaw + off)});
            if (enraged()) lines.add(new Vec3d[] {E.position(target).subtract(forward(lockedYaw + 90).scale(9)), forward(lockedYaw + 90)});
            playSound(SoundEvents.BLOCK_SLIME_STEP, 2.5f, 0.5f);
        }
        faceYaw(lockedYaw);
        if (t < LINE_WARN) {
            if (t % 4 == 0) for (Vec3d[] l : lines) for (double s = 2; s < LINE_LENGTH; s += 0.8)
                { Vec3d tp = l[0].add(l[1].scale(s)).addVector(0, 0.15, 0); Scent.trail(world, tp.x, tp.y, tp.z, 1, 0.05); }
            return;
        }
        double head = (t - LINE_WARN + 1) * (LINE_LENGTH / LINE_RUN);
        if (t % 3 == 0) playSound(SoundEvents.ENTITY_SPIDER_STEP, 2f, 1.4f);
        for (Vec3d[] l : lines) {
            Vec3d at = l[0].add(l[1].scale(head));
            particlesAt(Particle.block(Palette.RED_TERRACOTTA), at.addVector(0, 0.5, 0), 18, 0.5, 0.1);
            for (EntityLivingBase e : E.getEntitiesOfClass(level(), EntityLivingBase.class, new AxisAlignedBB(at, at).grow(LINE_WIDTH + 0.8, 1.5, LINE_WIDTH + 0.8), this::hittable)) {
                double dx = E.getX(e) - at.x, dz = E.getZ(e) - at.z, reach = LINE_WIDTH + E.getBbWidth(e) / 2;
                if (marched.contains(e) || dx * dx + dz * dz > reach * reach) continue;
                marched.add(e);
                if (hurtTarget(e, 26)) {
                    E.push(e, l[1].x * 0.8, 0.35, l[1].z * 0.8);
                    e.velocityChanged = true;
                }
            }
        }
        if (t >= LINE_WARN + LINE_RUN) {
            cooldown(CD_COLUMNS, 160);
            endMove();
        }
    }

    /** The spot the target has lingered at most: the remembered position with the most others around it. */
    private Vec3d strongestScent(@Nullable EntityLivingBase target) {
        Vec3d best = target != null ? E.position(target) : position();
        int score = -1;
        for (Vec3d a : trail) {
            int n = 0;
            for (Vec3d b : trail) if (E.distanceToSqr(a, b) < 6) n++;
            if (n > score) {
                score = n;
                best = a;
            }
        }
        final Vec3d used = best;
        trail.removeIf(p -> E.distanceToSqr(p, used) < 9);   // the next eruption picks somewhere else
        return best;
    }

    private void burrow(int t, @Nullable EntityLivingBase target) {
        int cycle = 50, start = 16;
        if (t < start) {
            particlesAt(Particle.block(getBlockStateOn()), position(), 12, 1.5, 0.1);
            return;
        }
        if (t == start) setHidden(true);
        int c = (t - start) % cycle;
        if (c == 0) lockedPoint = strongestScent(target);
        if (c < 24) {
            if (c % 3 == 0) particlesAt(Particle.block(level().getBlockState(new BlockPos(lockedPoint).down())), lockedPoint.addVector(0, 0.2, 0), 25, 1.8, 0.05);
            if (c % 8 == 0) playSound(SoundEvents.BLOCK_GRAVEL_BREAK, 1.2f, 1.2f);
        } else if (c == 24) {
            Vec3d p = lockedPoint;
            if (home != null && !com.bromax.exofall.world.ArenaLayout.inside(home, p)) p = V.atBottomCenterOf(home);
            teleportTo(p.x, p.y, p.z);
            setHidden(false);
            triggerAnim("action", "erupt");
            playSound(SoundEvents.ENTITY_GENERIC_EXPLODE, 1.5f, 0.9f);
            particlesAt(Particle.block(getBlockStateOn()), p, 80, 2.5, 0.3);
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
        E.getEntitiesOfClass(level(), Scentrunner.class, getBoundingBox().grow(40)).forEach(Entity::setDead);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (isHidden() && !source.canHarmInCreative()) return true;
        return super.isInvulnerableTo(source);
    }
}
