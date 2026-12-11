package com.bromax.exofall.entity.boss;

import net.minecraft.entity.ai.attributes.IAttributeInstance;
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




/**
 * Dozen-legged Wrath: a giant red centipede, head plus six leg-bearing body segments and a tail that follow the head's path
 * (each segment takes the heading the head had a few ticks earlier; the model and the hittable
 * {@link WrathSegment} parts use the same history). Moves:
 * <ul>
 *   <li>Bite: head rears back 0.5 s, then strikes (15 + Poison II).</li>
 *   <li>Charge: rears the front third up and hisses for 1 s, then runs straight where it was aimed (18, big knockback).
 *       Hitting a wall stuns it for 2.5 s. Charges twice in a row when enraged.</li>
 *   <li>Burrow: dives into the sand (can't be hit), a sand puff marks where it bursts up 1 s later (16, launches).</li>
 *   <li>Tail sweep: if you're beside or behind it, the body coils for 0.6 s and sweeps around (10, knockback).</li>
 *   <li>Enraged (40% health): faster, cooldowns shorter.</li>
 * </ul>
 */
public class DozenLeggedWrath extends ExofallBoss implements net.minecraft.entity.IEntityMultiPart {
    @Override
    public World getWorld() {
        return world;
    }

    /** A hit on a segment counts as 80% of a hit on the body. */
    @Override
    public boolean attackEntityFromPart(net.minecraft.entity.MultiPartEntityPart part, DamageSource source, float amount) {
        return !isInvulnerableTo(source) && hurt(source, amount * 0.8f);
    }

    public static final int SEGMENTS = 7, LAG = 4;
    public static final double SEG_LEN = 1.375, HEAD_BACK = 0.5;
    private static final int BITE = 1, CHARGE = 2, BURROW = 3, SWEEP = 4, STUN = 5;
    private static final int CD_BITE = 0, CD_CHARGE = 1, CD_BURROW = 2, CD_SWEEP = 3;
    private static final ResourceLocation ENRAGE_SPEED = com.bromax.exofall.Exofall.id("wrath_enrage");
    private static final int[] PART_AT = {1, 2, 3, 4, 5, 6, 7};

    private final float[] yawHist = new float[SEGMENTS * LAG + 1];
    private boolean histReady;
    private final WrathSegment[] parts;
    private final Set<Integer> hitThisCharge = new HashSet<>();
    private boolean chained;

    public DozenLeggedWrath(World level) {
        super(level, BossInfo.Color.RED);
        parts = new WrathSegment[PART_AT.length];
        for (int i = 0; i < parts.length; i++) parts[i] = new WrathSegment(this, 1.5f - i * 0.1f, 1.0f - i * 0.05f);
        setId(getId());   // parts take the ids right after ours (as the ender dragon's do), on both sides
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttrs(1000, 26, 14, 0.3);
    }

    @Override
    protected BugSounds sounds() {
        return new BugSounds(SoundEvents.ENTITY_SILVERFISH_AMBIENT, SoundEvents.ENTITY_SILVERFISH_HURT, SoundEvents.ENTITY_SILVERFISH_DEATH, SoundEvents.ENTITY_SILVERFISH_STEP, 0.35f, 2.5f);
    }

    @Override
    protected float enrageAt() {
        return 0.4f;
    }

    @Override
    protected void addTriggers(AnimationController<Bug> action) {
        for (String a : new String[] {"bite", "charge", "stun", "burrow", "erupt", "sweep"}) {
            action.triggerableAnim(a, RawAnimation.begin().thenPlay("attack." + a));
        }
    }

    // ---------------------------------------------------------------- body

    @Override
    public void setId(int id) {
        super.setId(id);
        if (parts != null) for (int i = 0; i < parts.length; i++) parts[i].setEntityId(id + i + 1);
    }

    @Override
    public Entity[] getParts() {
        return parts;
    }

    /** World heading of body segment i (0 = head, 1..SEGMENTS trailing). */
    public float segmentYaw(int i) {
        return yawHist[Math.min(yawHist.length - 1, i * LAG)];
    }

    @Override
    public void tick() {
        super.tick();
        if (!histReady) {
            java.util.Arrays.fill(yawHist, renderYawOffset);
            histReady = true;
        }
        System.arraycopy(yawHist, 0, yawHist, 1, yawHist.length - 1);
        yawHist[0] = renderYawOffset;
        // Lay the hittable parts along the trail
        Vec3d p = position().add(back(segmentYaw(0)).scale(HEAD_BACK));
        int next = 0;
        for (int i = 1; i <= SEGMENTS && next < parts.length; i++) {
            Vec3d dir = back(segmentYaw(i));
            Vec3d mid = p.add(dir.scale(SEG_LEN / 2));
            if (i == PART_AT[next]) {
                WrathSegment s = parts[next++];
                s.prevPosX = s.lastTickPosX = E.getX(s);
                s.prevPosY = s.lastTickPosY = E.getY(s);
                s.prevPosZ = s.lastTickPosZ = E.getZ(s);
                s.setPos(mid.x, getY(), mid.z);
            }
            p = p.add(dir.scale(SEG_LEN));
        }
    }

    private static Vec3d back(float yaw) {
        return V.directionFromRotation(0, yaw).scale(-1);
    }

    private Vec3d midBody() {
        return parts[3].position();
    }

    // ---------------------------------------------------------------- fight

    @Override
    protected void onEnrage() {
        IAttributeInstance speed = getEntityAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && !com.bromax.exofall.port.Attr.has(speed, ENRAGE_SPEED)) {
            Attr.replaceTransient(speed, Attr.mod(ENRAGE_SPEED, 0.2, Attr.MULTIPLY_BASE));
        }
        level().playSound(null, blockPosition(), SoundEvents.ENTITY_ENDERDRAGON_GROWL, SoundCategory.HOSTILE, 3f, 0.8f);
    }

    @Override
    protected void onReset() {
        IAttributeInstance speed = getEntityAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) com.bromax.exofall.port.Attr.remove(speed, ENRAGE_SPEED);
    }

    @Override
    protected void fightTick(@Nullable EntityLivingBase target) {
        if (target == null) return;
        getLookControl().setLookAt(target, 30, 30);
        double d = Math.sqrt(distanceToSqr(target)) - getBbWidth() / 2;
        Vec3d to = E.position(target).subtract(position());
        double facing = new Vec3d(to.x, 0, to.z).normalize().dotProduct(forward(getYRot()));
        if (d <= 6 && facing < -0.2 && ready(CD_SWEEP)) {
            startMove(SWEEP, "sweep");
        } else if (d <= 3.2 && ready(CD_BITE)) {
            startMove(BITE, "bite");
        } else if (d >= 6 && d <= 24 && ready(CD_CHARGE)) {
            chained = false;
            startMove(CHARGE, "charge");
        } else if (ready(CD_BURROW) && random.nextFloat() < 0.025f) {
            startMove(BURROW, "burrow");
        } else if (d > 2.5) {
            getNavigation().moveTo(target, 1.0);
        }
    }

    @Override
    protected void tickMove(int m, int t, @Nullable EntityLivingBase target) {
        switch (m) {
            case BITE: {
                if (t < 6 && target != null) lockedYaw = yawTo(E.position(target));
                faceYaw(lockedYaw);
                if (t == 10) {
                    playSound(SoundEvents.EVOCATION_FANGS_ATTACK, 2f, 0.6f);
                    hitCone(lockedYaw, 3.5, 70, 40, effect(MobEffects.POISON, 80, 1));
                }
                if (t >= 18) {
                    cooldown(CD_BITE, 25);
                    endMove();
                }
            } break;
            case CHARGE: charge(t, target); break;
            case STUN: {
                if (t % 5 == 0) particlesAt(EnumParticleTypes.CRIT, position().addVector(0, 1.5, 0), 4, 0.5, 0.1);
                if (t >= 50) endMove();
            } break;
            case BURROW: burrow(t, target); break;
            case SWEEP: {
                if (t == 12) {
                    playSound(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 2.5f, 0.4f);
                    hitRadius(midBody(), 4.5, 28, knock(this, 1.4, 0.4));
                    hitRadius(position(), 3.0, 28, knock(this, 1.4, 0.4));
                }
                if (t >= 22) {
                    cooldown(CD_SWEEP, 80);
                    endMove();
                }
            } break;
            default: endMove(); break;
        }
    }

    private void charge(int t, @Nullable EntityLivingBase target) {
        if (t < 16 && target != null) lockedYaw = yawTo(E.position(target));
        faceYaw(lockedYaw);
        if (t < 20) {
            if (t % 4 == 0) playSound(SoundEvents.ENTITY_SILVERFISH_AMBIENT, 2.5f, 0.3f);
            return;
        }
        if (t == 20) {
            hitThisCharge.clear();
            playSound(SoundEvents.ENTITY_ENDERDRAGON_GROWL, 2f, 1.1f);
        }
        Vec3d f = forward(lockedYaw);
        setDeltaMovement(f.x * 0.85, getDeltaMovement().y, f.z * 0.85);
        particlesAt(Particle.block(getBlockStateOn()), position(), 4, 0.8, 0.05);
        for (EntityLivingBase e : E.getEntitiesOfClass(level(), EntityLivingBase.class, getBoundingBox().grow(0.6), this::hittable)) {
            if (hitThisCharge.add(E.getId(e))) {
                hurtTarget(e, 50);
                knock(this, 1.8, 0.5).accept(e);
            }
        }
        if (collidedHorizontally && t > 22) {
            // Slammed into a wall: stunned
            setDeltaMovement(Vec3d.ZERO);
            playSound(SoundEvents.ENTITY_ZOMBIE_ATTACK_DOOR_WOOD, 2.5f, 0.5f);
            triggerAnim("action", "stun");
            cooldown(CD_CHARGE, 200);
            move = STUN;
            moveTick = 0;
            return;
        }
        if (t >= 50) {
            setDeltaMovement(Vec3d.ZERO);
            if (enraged() && !chained) {
                chained = true;
                moveTick = 8;   // short re-aim, then a second charge
                triggerAnim("action", "charge");
                return;
            }
            cooldown(CD_CHARGE, 160);
            endMove();
        }
    }

    private void burrow(int t, @Nullable EntityLivingBase target) {
        Particle sand = Particle.block(Blocks.SAND.getDefaultState());
        if (t < 14) {
            particlesAt(sand, position(), 14, 1.4, 0.15);
            if (t == 0) playSound(SoundEvents.BLOCK_SAND_BREAK, 2.5f, 0.5f);
            return;
        }
        if (t == 14) {
            setHidden(true);
            lockedPoint = target != null ? E.position(target) : nearbyFloor(4, 9);
        }
        if (t < 34) {
            particlesAt(sand, lockedPoint.addVector(0, 0.2, 0), 8, 1.0, 0.08);
            if (t % 5 == 0) level().playSound(null, lockedPoint.x, lockedPoint.y, lockedPoint.z, SoundEvents.BLOCK_SAND_HIT, SoundCategory.HOSTILE, 2f, 0.5f);
            return;
        }
        if (t == 34) {
            teleportTo(lockedPoint.x, lockedPoint.y, lockedPoint.z);
            histReady = false;   // the body follows straight up out of the hole
            setHidden(false);
            triggerAnim("action", "erupt");
            playSound(SoundEvents.ENTITY_GENERIC_EXPLODE, 1.5f, 0.7f);
            particlesAt(sand, lockedPoint.addVector(0, 0.5, 0), 60, 2.0, 0.3);
            hitRadius(lockedPoint, 3.2, 44, knock(this, 0.5, 1.0));
        }
        if (t >= 50) {
            cooldown(CD_BURROW, 260);
            endMove();
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || (isHidden() && !source.canHarmInCreative());
    }

    /** For the renderer: smoothly turning segment yaw. */
    public float segmentYaw(int i, float partialTick) {
        int k = Math.min(yawHist.length - 2, i * LAG);
        return yawHist[k + 1] + partialTick * MathHelper.wrapDegrees(yawHist[k] - yawHist[k + 1]);
    }
}
