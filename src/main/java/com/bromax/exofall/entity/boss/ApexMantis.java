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



/**
 * Apex Mantis: a towering green mantis with blade-arms. Moves:
 * <ul>
 *   <li>Blade combo: blades lift for 0.6 s, then two quick slashes (12 each) and, after a pause, an overhead
 *       chop (18, knockback). It steps in with each.</li>
 *   <li>Leap: crouches for 0.7 s, then jumps to where you stood and lands blades-first (14 in a circle).</li>
 *   <li>Guard: after three hits in 3 s it crosses its blades for 1.5 s. Melee hits from the front are parried
 *       and answered with a riposte (20); hits from behind or from range go through.</li>
 *   <li>Camouflage (enraged, half health): fades into the foliage. Rustling leaves and a soft chime give it
 *       away. It creeps behind you; a loud chime and a leaf burst come 0.5 s before it strikes (22). Hitting
 *       it while hidden knocks it out of hiding.</li>
 * </ul>
 */
public class ApexMantis extends ExofallBoss {
    private static final int COMBO = 1, LEAP = 2, GUARD = 3, CAMO = 4, STAGGER = 5;
    private static final int CD_COMBO = 0, CD_LEAP = 1, CD_GUARD = 2, CD_CAMO = 3;
    private int recentHits, recentHitsTimer, revealAt = -1, landedAt = -1;
    private boolean riposted;

    public ApexMantis(World level) {
        super(level, BossInfo.Color.GREEN);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttrs(950, 26, 12, 0.32);
    }

    @Override
    protected BugSounds sounds() {
        return new BugSounds(SoundEvents.ENTITY_SPIDER_AMBIENT, SoundEvents.ENTITY_SPIDER_HURT, SoundEvents.ENTITY_SPIDER_DEATH, SoundEvents.ENTITY_SPIDER_STEP, 0.4f, 2.5f);
    }

    @Override
    protected void addTriggers(AnimationController<Bug> action) {
        for (String a : new String[] {"combo", "leap", "guard", "riposte", "fade", "ambush", "stagger"}) {
            action.triggerableAnim(a, RawAnimation.begin().thenPlay("attack." + a));
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (recentHitsTimer > 0 && --recentHitsTimer == 0) recentHits = 0;
    }

    @Override
    protected void fightTick(@Nullable EntityLivingBase target) {
        if (target == null) return;
        getLookControl().setLookAt(target, 30, 30);
        double d = Math.sqrt(distanceToSqr(target)) - getBbWidth() / 2;
        if (recentHits >= 3 && ready(CD_GUARD)) {
            riposted = false;
            startMove(GUARD, "guard");
        } else if (enraged() && ready(CD_CAMO) && random.nextFloat() < 0.03f) {
            revealAt = -1;
            startMove(CAMO, "fade");
        } else if (d <= 4.0 && ready(CD_COMBO)) {
            startMove(COMBO, "combo");
        } else if (d >= 7 && d <= 18 && ready(CD_LEAP)) {
            landedAt = -1;
            startMove(LEAP, "leap");
        } else if (d > 2.5) {
            getNavigation().moveTo(target, 1.0);
        }
    }

    private void slash(float damage, double range, double angle, boolean heavy) {
        Vec3d f = forward(lockedYaw);
        push(f.x * 0.35, 0, f.z * 0.35);
        playSound(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 2f, heavy ? 0.4f : 0.7f);
        particlesAt(EnumParticleTypes.SWEEP_ATTACK, position().add(f.scale(2.5)).addVector(0, 1.8, 0), 3, 0.8, 0);
        hitCone(lockedYaw, range, angle, damage, heavy ? knock(this, 1.2, 0.3) : null);
    }

    private void aim(@Nullable EntityLivingBase target, float maxTurn) {
        if (target == null) return;
        float want = yawTo(E.position(target));
        lockedYaw += MathHelper.clamp(MathHelper.wrapDegrees(want - lockedYaw), -maxTurn, maxTurn);
    }

    @Override
    protected void tickMove(int m, int t, @Nullable EntityLivingBase target) {
        switch (m) {
            case COMBO: {
                if (t == 0 && target != null) lockedYaw = yawTo(E.position(target));
                if (t < 8 || (t > 14 && t < 20) || (t > 24 && t < 30)) aim(target, 8);
                faceYaw(lockedYaw);
                if (t == 12) slash(26, 4.5, 70, false);
                if (t == 22) slash(26, 4.5, 70, false);
                if (t == 36) slash(42, 5.0, 50, true);
                if (t >= 46) {
                    cooldown(CD_COMBO, 40);
                    endMove();
                }
            } break;
            case LEAP: leap(t, target); break;
            case GUARD: {
                if (target != null) {
                    lockedYaw = yawTo(E.position(target));
                    faceYaw(lockedYaw);
                }
                getNavigation().stop();
                if (t >= 30 || riposted) {
                    recentHits = 0;
                    cooldown(CD_GUARD, 300);
                    endMove();
                }
            } break;
            case CAMO: camo(t, target); break;
            case STAGGER: {
                if (t >= 24) endMove();
            } break;
            default: endMove(); break;
        }
    }

    private void leap(int t, @Nullable EntityLivingBase target) {
        if (t < 14) {
            if (target != null) {
                lockedYaw = yawTo(E.position(target));
                lockedPoint = E.position(target);
            }
            faceYaw(lockedYaw);
            return;
        }
        if (t == 14) {
            Vec3d to = lockedPoint.subtract(position());
            double flight = 22;
            setDeltaMovement(to.x / flight, 0.9, to.z / flight);
            isAirBorne = true;
            playSound(SoundEvents.ENTITY_IRONGOLEM_ATTACK, 2f, 1.3f);
            return;
        }
        faceYaw(lockedYaw);
        if (landedAt < 0 && t > 18 && onGround()) {
            landedAt = t;
            setDeltaMovement(Vec3d.ZERO);
            playSound(SoundEvents.ENTITY_GENERIC_EXPLODE, 1.2f, 1.2f);
            particlesAt(Particle.block(getBlockStateOn()), position(), 40, 2.0, 0.2);
            hitRadius(position(), 3.2, 36, knock(this, 0.9, 0.4));
        }
        if ((landedAt >= 0 && t >= landedAt + 12) || t > 70) {
            cooldown(CD_LEAP, 140);
            endMove();
        }
    }

    private void camo(int t, @Nullable EntityLivingBase target) {
        if (t == 10) {
            setHidden(true);
            playSound(SoundEvents.BLOCK_GRASS_BREAK, 1.5f, 0.6f);
        }
        if (t < 10) return;
        if (revealAt < 0) {
            // Hidden: creep round behind the target; leaves rustle where it is
            if (t % 4 == 0) particlesAt(Particle.block(Blocks.LEAVES.getDefaultState()), position().addVector(0, 1.5, 0), 3, 0.8, 0.02);
            if (t % 20 == 0) playSound(SoundEvents.BLOCK_NOTE_CHIME, 0.6f, 1.4f);
            if (target != null) {
                Vec3d behind = E.position(target).add(forward(E.getYRot(target)).scale(-2.5));
                getNavigation().moveTo(behind.x, behind.y, behind.z, 1.1);
                boolean close = distanceToSqr(behind) < 4;
                if ((close && t > 30) || t >= 90) {
                    revealAt = t;
                    getNavigation().stop();
                    lockedYaw = yawTo(E.position(target));
                }
            } else if (t >= 90) {
                revealAt = t;
            }
            return;
        }
        faceYaw(lockedYaw);
        if (t == revealAt) {
            setHidden(false);
            triggerAnim("action", "ambush");
            playSound(SoundEvents.BLOCK_NOTE_BELL, 2.5f, 1.6f);
            particlesAt(Particle.block(Blocks.LEAVES.getDefaultState()), position().addVector(0, 2, 0), 40, 1.2, 0.2);
        }
        if (t == revealAt + 10) slash(55, 4.5, 80, true);
        if (t >= revealAt + 22) {
            cooldown(CD_CAMO, 360);
            endMove();
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (state() == FIGHT && move == GUARD && !riposted && !isInvulnerableTo(source)) {
            Entity attacker = source.getImmediateSource();
            if (attacker != null && attacker == source.getTrueSource() && distanceToSqr(attacker) < 49) {
                Vec3d to = E.position(attacker).subtract(position());
                if (new Vec3d(to.x, 0, to.z).normalize().dotProduct(forward(getYRot())) > 0.3) {
                    // Parried: clang, then riposte
                    riposted = true;
                    playSound(SoundEvents.ITEM_SHIELD_BLOCK, 2f, 0.6f);
                    playSound(SoundEvents.BLOCK_ANVIL_LAND, 0.8f, 1.8f);
                    triggerAnim("action", "riposte");
                    lockedYaw = yawTo(E.position(attacker));
                    faceYaw(lockedYaw);
                    hitCone(lockedYaw, 5.0, 80, 48, knock(this, 1.4, 0.4));
                    return false;
                }
            }
        }
        boolean hit = super.hurt(source, amount);
        if (hit) {
            recentHits++;
            recentHitsTimer = 60;
            if (isHidden()) {
                setHidden(false);
                triggerAnim("action", "stagger");
                getNavigation().stop();
                cooldown(CD_CAMO, 360);
                move = STAGGER;
                moveTick = 0;
            }
        }
        return hit;
    }
}
