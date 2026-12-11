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
import com.bromax.exofall.entity.mob.Bloodgnat;
import com.bromax.exofall.entity.mob.Bug;
import com.bromax.exofall.entity.mob.BugSounds;
import com.bromax.exofall.registry.ModEntities;



/**
 * Terror of the Bog: a giant water scorpion. Moves (each with a wind-up you can see):
 * <ul>
 *   <li>Snap: raptorial forelegs rise for 0.7 s, then clap shut in front (16 + Slowness).</li>
 *   <li>Grab: forelegs spread wide for 1 s, then clamp; a caught player is held and squeezed for 2.5 s unless
 *       the boss takes 30 damage meanwhile, which makes it drop them and reel.</li>
 *   <li>Submerge: sinks into the muck (can't be hit), a boil of bubbles marks where it will burst up 1.2 s later (18, launches).</li>
 *   <li>Mud spit: rears back, lobs mud (8 + Slowness III); three at once when enraged.</li>
 *   <li>Enraged (half health): roars and calls Bloodgnat swarms out of the water, more whenever they thin out.</li>
 * </ul>
 */
public class TerrorOfTheBog extends ExofallBoss {
    private static final int SNAP = 1, GRAB = 2, SUBMERGE = 3, SPIT = 4, ROAR = 5, STAGGER = 6;
    private static final int CD_SNAP = 0, CD_GRAB = 1, CD_SUBMERGE = 2, CD_SPIT = 3, CD_GNATS = 4;
    @Nullable private EntityLivingBase grabbed;
    private float grabDamage;

    public TerrorOfTheBog(World level) {
        super(level, BossInfo.Color.PURPLE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttrs(1000, 26, 12, 0.26);
    }

    @Override
    protected BugSounds sounds() {
        return new BugSounds(SoundEvents.ENTITY_POLAR_BEAR_AMBIENT, SoundEvents.ENTITY_POLAR_BEAR_HURT, SoundEvents.ENTITY_POLAR_BEAR_DEATH, SoundEvents.ENTITY_SPIDER_STEP, 0.6f, 2.0f);
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    protected void addTriggers(AnimationController<Bug> action) {
        for (String a : new String[] {"snap", "grab", "throw", "submerge", "erupt", "spit", "roar", "stagger"}) {
            action.triggerableAnim(a, RawAnimation.begin().thenPlay("attack." + a));
        }
    }

    @Override
    protected void fightTick(@Nullable EntityLivingBase target) {
        if (target == null) return;
        getLookControl().setLookAt(target, 20, 20);
        double d = Math.sqrt(distanceToSqr(target)) - getBbWidth() / 2;
        if (d <= 4.0 && ready(CD_GRAB) && random.nextFloat() < 0.35f) {
            startMove(GRAB, "grab");
        } else if (d <= 4.5 && ready(CD_SNAP)) {
            startMove(SNAP, "snap");
        } else if (d >= 6 && d <= 22 && ready(CD_SPIT)) {
            startMove(SPIT, "spit");
        } else if (d >= 3 && ready(CD_SUBMERGE) && random.nextFloat() < 0.03f) {
            startMove(SUBMERGE, "submerge");
        } else if (enraged() && ready(CD_GNATS)
                && E.getEntitiesOfClass(level(), Bloodgnat.class, getBoundingBox().grow(20)).size() < 3) {
            cooldown(CD_GNATS, 400);
            startMove(ROAR, "roar");
        } else if (d > 3.0) {
            getNavigation().moveTo(target, 1.0);
        } else {
            getNavigation().stop();
        }
        if (move != 0) lockedYaw = yawTo(E.position(target));
    }

    @Override
    protected void onEnrage() {
        cooldowns[CD_GNATS] = 0;
    }

    @Override
    protected void tickMove(int m, int t, @Nullable EntityLivingBase target) {
        switch (m) {
            case SNAP: {
                if (t < 10 && target != null) lockedYaw = yawTo(E.position(target));
                faceYaw(lockedYaw);
                if (t == 14) {
                    playSound(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 2f, 0.5f);
                    hitCone(lockedYaw, 4.5, 60, 42, effect(MobEffects.SLOWNESS, 40, 1));
                }
                if (t >= 24) {
                    cooldown(CD_SNAP, 30);
                    endMove();
                }
            } break;
            case GRAB: grab(t, target); break;
            case SUBMERGE: submerge(t, target); break;
            case SPIT: {
                if (target != null) lockedYaw = yawTo(E.position(target));
                faceYaw(lockedYaw);
                if (t == 16 && target != null) {
                    int n = enraged() ? 3 : 1;
                    for (int i = 0; i < n; i++) {
                        BossGlob g = BossGlob.shoot(this, BossGlob.MUD, 26, MobEffects.SLOWNESS, 60, 2);
                        Vec3d from = position().add(forward(lockedYaw).scale(2.0)).addVector(0, 1.3, 0);
                        E.setPos(g, from);
                        Vec3d to = E.position(target).addVector(0, E.getBbHeight(target) * 0.5, 0).subtract(from);
                        double flat = Math.sqrt(to.x * to.x + to.z * to.z);
                        float spread = (i - (n - 1) / 2f) * 9f;
                        Vec3d dir = new Vec3d(to.x, 0, to.z).rotateYaw((float) Math.toRadians(spread));
                        g.shoot(dir.x, to.y + flat * 0.22, dir.z, 1.2f, 1.5f);
                        level().spawnEntity(g);
                    }
                    playSound(SoundEvents.ENTITY_LLAMA_SPIT, 2f, 0.5f);
                }
                if (t >= 26) {
                    cooldown(CD_SPIT, 90);
                    endMove();
                }
            } break;
            case ROAR: {
                if (t == 8) level().playSound(null, blockPosition(), SoundEvents.ENTITY_ENDERDRAGON_GROWL, SoundCategory.HOSTILE, 3f, 0.55f);
                if (t == 14) {
                    for (int i = 0; i < 4; i++) summon(ModEntities.BLOODGNAT.get(), nearbyFloor(3, 7).addVector(0, 1.5, 0), target);
                }
                if (t >= 30) endMove();
            } break;
            case STAGGER: {
                if (t >= 40) endMove();
            } break;
            default: endMove(); break;
        }
    }

    private void grab(int t, @Nullable EntityLivingBase target) {
        if (t < 16 && target != null) lockedYaw = yawTo(E.position(target));
        faceYaw(lockedYaw);
        if (t == 20) {
            grabbed = null;
            grabDamage = 0;
            playSound(SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 2f, 0.4f);
            if (target != null && hittable(target)) {
                Vec3d to = E.position(target).subtract(position());
                double dist = Math.sqrt(to.x * to.x + to.z * to.z) - getBbWidth() / 2 - E.getBbWidth(target) / 2;
                if (dist <= 3.5 && new Vec3d(to.x, 0, to.z).normalize().dotProduct(forward(lockedYaw)) > 0.6 && hurtTarget(target, 20)) {
                    grabbed = target;
                }
            }
            if (grabbed == null) {
                cooldown(CD_GRAB, 120);
                triggerAnim("action", "throw");
            }
        }
        if (t > 20) {
            if (grabbed == null) {
                if (t >= 34) endMove();
                return;
            }
            if (!E.isAlive(grabbed) || grabDamage >= 30) {
                // Hurt enough to let go: drops the prey and reels
                grabbed = null;
                cooldown(CD_GRAB, 300);
                triggerAnim("action", "stagger");
                playSound(SoundEvents.ENTITY_IRONGOLEM_HURT, 2f, 0.6f);
                move = STAGGER;
                moveTick = 0;
                return;
            }
            Vec3d hold = position().add(forward(lockedYaw).scale(getBbWidth() / 2 + 1.0)).addVector(0, 0.4, 0);
            if (t % 2 == 0) {
                if (grabbed instanceof EntityPlayerMP) E.teleportTo(((EntityPlayerMP) (grabbed)), hold.x, hold.y, hold.z);
                else E.teleportTo(grabbed, hold.x, hold.y, hold.z);
            }
            E.setDeltaMovement(grabbed, Vec3d.ZERO);
            if (t % 10 == 0) hurtTarget(grabbed, 8);
            if (t >= 70) {
                Vec3d f = forward(lockedYaw);
                E.push(grabbed, f.x * 1.4, 0.6, f.z * 1.4);
                grabbed.velocityChanged = true;
                triggerAnim("action", "throw");
                grabbed = null;
                cooldown(CD_GRAB, 260);
                endMove();
            }
        }
    }

    private void submerge(int t, @Nullable EntityLivingBase target) {
        if (t == 0) playSound(SoundEvents.ENTITY_GENERIC_SPLASH, 2f, 0.5f);
        if (t < 12) {
            particlesAt(Particle.block(Palette.MUD), position(), 12, 1.2, 0.1);
            return;
        }
        if (t == 12) {
            setHidden(true);
            lockedPoint = target != null ? E.position(target) : nearbyFloor(4, 8);
        }
        if (t < 36) {
            particlesAt(EnumParticleTypes.WATER_BUBBLE, lockedPoint.addVector(0, 0.3, 0), 10, 1.2, 0.05);
            particlesAt(Particle.block(Palette.MUD), lockedPoint.addVector(0, 0.2, 0), 6, 1.0, 0.05);
            if (t % 6 == 0) level().playSound(null, lockedPoint.x, lockedPoint.y, lockedPoint.z, SoundEvents.ENTITY_GENERIC_SWIM, SoundCategory.HOSTILE, 2f, 0.6f);
            return;
        }
        if (t == 36) {
            teleportTo(lockedPoint.x, lockedPoint.y, lockedPoint.z);
            setHidden(false);
            triggerAnim("action", "erupt");
            playSound(SoundEvents.ENTITY_GENERIC_EXPLODE, 1.5f, 0.6f);
            particlesAt(Particle.block(Palette.MUD), lockedPoint.addVector(0, 0.5, 0), 60, 2.0, 0.3);
            hitRadius(lockedPoint, 3.2, 50, knock(this, 0.6, 0.9));
        }
        if (t >= 52) {
            cooldown(CD_SUBMERGE, 260);
            endMove();
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || (isHidden() && !source.canHarmInCreative());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && grabbed != null) grabDamage += amount;
        return hit;
    }

    @Override
    protected void onReset() {
        grabbed = null;
    }
}
