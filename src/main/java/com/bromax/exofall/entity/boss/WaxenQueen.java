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
import com.bromax.exofall.entity.mob.HiveMob;
import com.bromax.exofall.entity.mob.hive.LarvaCocoon;
import com.bromax.exofall.registry.ModEntities;




/**
 * Waxen Queen: the hive's huge queen wasp. Circles above the fight. Moves:
 * <ul>
 *   <li>Sting dive: hovers over you for 1.2 s with her abdomen curled and glowing, then dives where you stood
 *       (18 + Poison II). She lands dazed for 1.5 s afterwards: the time to hit her.</li>
 *   <li>Wax spray: abdomen pulses for 0.8 s, then a fan of 5 wax globs (6 + Slowness II); 7 when enraged.</li>
 *   <li>Brood: lays two nearly ripe Larva Cocoons (they hatch in ~18 s unless broken).</li>
 *   <li>Wing buffet: if you stand under her, a 0.6 s wing-up tell, then a downdraft that throws you back.</li>
 *   <li>Enraged (half health): screeches and calls two Stingers. Hive mobs defend her and Nursemaids heal her.</li>
 * </ul>
 */
public class WaxenQueen extends ExofallBoss implements HiveMob {
    private static final int DIVE = 1, SPRAY = 2, BROOD = 3, BUFFET = 4, GUARD = 5;
    private static final int CD_DIVE = 0, CD_SPRAY = 1, CD_BROOD = 2, CD_BUFFET = 3;
    public static final RawAnimation FLY = RawAnimation.begin().thenLoop("move.fly");
    private final Set<Integer> hitThisDive = new HashSet<>();
    private boolean diving;
    private int diveEnd;
    private double orbit;

    public WaxenQueen(World level) {
        super(level, BossInfo.Color.YELLOW);
        this.moveHelper = new net.minecraft.entity.ai.EntityFlyHelper(this);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttrs(900, 22, 10, 0.3).add(Attributes.FLYING_SPEED, 0.55);
    }

    @Override
    protected BugSounds sounds() {
        return new BugSounds(SoundEvents.ENTITY_PARROT_FLY, SoundEvents.ENTITY_PARROT_HURT, SoundEvents.ENTITY_PARROT_DEATH, null, 0.45f, 2.5f);
    }

    @Override
    protected PathNavigate createNavigator(World level) {
        PathNavigateFlying nav = new PathNavigateFlying(this, level);
        nav.setCanFloat(true);
        return nav;
    }

    @Override public boolean isNoGravity() { return !isDeadOrDying(); }
    @Override protected void updateFallState(double y, boolean onGround, IBlockState state, BlockPos pos) {}

    @Override
    protected void addTriggers(AnimationController<Bug> action) {
        for (String a : new String[] {"dive", "recover", "spray", "lay", "buffet", "screech"}) {
            action.triggerableAnim(a, RawAnimation.begin().thenPlay("attack." + a));
        }
    }

    @Override
    protected RawAnimation fightAnimation(AnimationState<? extends Bug> state) {
        return FLY;
    }

    private double floorY() {
        return home != null ? home.getY() : getY() - 5;
    }

    @Override
    protected void fightTick(@Nullable EntityLivingBase target) {
        if (target == null) {
            hoverAt(home != null ? V.atBottomCenterOf(home).addVector(0, 6, 0) : position(), 0.6);
            return;
        }
        getLookControl().setLookAt(target, 30, 30);
        Vec3d tp = E.position(target);
        double flat = Math.sqrt((tp.x - getX()) * (tp.x - getX()) + (tp.z - getZ()) * (tp.z - getZ()));
        if (flat < 3.5 && getY() - tp.y > 2 && ready(CD_BUFFET)) {
            startMove(BUFFET, "buffet");
        } else if (ready(CD_DIVE) && random.nextFloat() < 0.04f) {
            startMove(DIVE, null);
        } else if (flat > 5 && flat < 20 && ready(CD_SPRAY)) {
            startMove(SPRAY, "spray");
        } else if (ready(CD_BROOD) && E.getEntitiesOfClass(level(), LarvaCocoon.class, getBoundingBox().grow(20)).size() < 4) {
            startMove(BROOD, "lay");
        } else {
            orbit += 0.025;
            Vec3d want = tp.addVector(Math.cos(orbit) * 7, 0, Math.sin(orbit) * 7);
            hoverAt(new Vec3d(want.x, Math.max(floorY() + 5, tp.y + 4.5), want.z), 1.0);
        }
    }

    private void hoverAt(Vec3d p, double speed) {
        if (home != null) {
            double dx = p.x - (home.getX() + 0.5), dz = p.z - (home.getZ() + 0.5), r = Math.sqrt(dx * dx + dz * dz), max = 11;
            if (r > max) p = new Vec3d(home.getX() + 0.5 + dx / r * max, p.y, home.getZ() + 0.5 + dz / r * max);
            p = new Vec3d(p.x, Math.min(p.y, home.getY() + 9), p.z);
        }
        moveHelper.setMoveTo(p.x, p.y, p.z, speed);
    }

    @Override
    protected void onEnrage() {
        startMove(GUARD, "screech");
    }

    @Override
    protected void tickMove(int m, int t, @Nullable EntityLivingBase target) {
        switch (m) {
            case DIVE: dive(t, target); break;
            case SPRAY: {
                if (target != null) {
                    getLookControl().setLookAt(target, 30, 30);
                    lockedYaw = yawTo(E.position(target));
                }
                faceYaw(lockedYaw);
                moveHelper.setMoveTo(getX(), getY(), getZ(), 0.2);
                if (t == 16 && target != null) {
                    int n = enraged() ? 7 : 5;
                    Vec3d from = position().addVector(0, 0.8, 0);
                    Vec3d to = E.position(target).addVector(0, E.getBbHeight(target) * 0.5, 0).subtract(from);
                    for (int i = 0; i < n; i++) {
                        BossGlob g = BossGlob.shoot(this, BossGlob.HONEYCOMB, 20, MobEffects.SLOWNESS, 80, 1);
                        E.setPos(g, from);
                        Vec3d dir = to.rotateYaw((float) Math.toRadians((i - (n - 1) / 2.0) * 11));
                        g.shoot(dir.x, dir.y + Math.sqrt(dir.x * dir.x + dir.z * dir.z) * 0.08, dir.z, 1.1f, 2f);
                        level().spawnEntity(g);
                    }
                    playSound(SoundEvents.BLOCK_SLIME_STEP, 2f, 0.6f);
                }
                if (t >= 28) {
                    cooldown(CD_SPRAY, 90);
                    endMove();
                }
            } break;
            case BROOD: {
                moveHelper.setMoveTo(getX(), floorY() + 2.5, getZ(), 0.6);
                if (t == 20) {
                    for (int i = 0; i < 2; i++) {
                        LarvaCocoon c = summon(ModEntities.LARVA_COCOON.get(), nearbyFloor(2, 5), null);
                        if (c != null) c.setRipeness(0.85f);
                    }
                    playSound(SoundEvents.BLOCK_SLIME_PLACE, 2f, 0.6f);
                }
                if (t >= 40) {
                    cooldown(CD_BROOD, 420);
                    endMove();
                }
            } break;
            case BUFFET: {
                moveHelper.setMoveTo(getX(), getY(), getZ(), 0.2);
                if (t == 12) {
                    playSound(SoundEvents.ENTITY_ENDERDRAGON_FLAP, 3f, 0.7f);
                    Vec3d below = position().addVector(0, -2.5, 0);
                    particlesAt(EnumParticleTypes.CLOUD, below, 30, 2.5, 0.1);
                    hitRadius(below, 5.5, 22, knock(this, 1.3, 0.2));
                }
                if (t >= 22) {
                    cooldown(CD_BUFFET, 160);
                    endMove();
                }
            } break;
            case GUARD: {
                moveHelper.setMoveTo(getX(), getY(), getZ(), 0.2);
                if (t == 6) level().playSound(null, blockPosition(), SoundEvents.ENTITY_ENDERDRAGON_GROWL, SoundCategory.HOSTILE, 3f, 1.4f);
                if (t == 14) {
                    for (int i = 0; i < 2; i++) summon(ModEntities.STINGER.get(), nearbyFloor(3, 6).addVector(0, 2, 0), target);
                }
                if (t >= 30) endMove();
            } break;
            default: endMove(); break;
        }
    }

    private void dive(int t, @Nullable EntityLivingBase target) {
        if (t == 0) {
            diving = false;
            hitThisDive.clear();
            triggerAnim("action", "dive");
            playSound(SoundEvents.ENTITY_PARROT_FLY, 3f, 0.4f);
        }
        if (t < 24) {
            // Tell: hover over the target, abdomen curled
            if (target != null) {
                lockedPoint = E.position(target);
                hoverAt(lockedPoint.addVector(0, 6, 0), 1.2);
                getLookControl().setLookAt(target, 30, 30);
            }
            particlesAt(EnumParticleTypes.VILLAGER_HAPPY, position(), 3, 0.8, 0.02);
            return;
        }
        if (t == 24) {
            diving = true;
            diveEnd = 0;
            faceYaw(yawTo(lockedPoint));
        }
        if (diving) {
            Vec3d to = lockedPoint.addVector(0, 0.5, 0).subtract(position());
            if (to.lengthVector() > 1.2 && t < 50 && !onGround() && !collidedHorizontally) {
                setDeltaMovement(to.normalize().scale(1.1));
                for (EntityLivingBase e : E.getEntitiesOfClass(level(), EntityLivingBase.class, getBoundingBox().grow(0.8), this::hittable)) {
                    if (hitThisDive.add(E.getId(e))) {
                        hurtTarget(e, 50);
                        E.addEffect(e, new PotionEffect(MobEffects.POISON, 100, 1));
                    }
                }
                return;
            }
            diving = false;
            setDeltaMovement(Vec3d.ZERO);
            hitRadius(position(), 2.2, 28, e -> {
                if (hitThisDive.add(E.getId(e))) E.addEffect(e, new PotionEffect(MobEffects.POISON, 100, 1));
            });
            particlesAt(EnumParticleTypes.CLOUD, position(), 20, 1.5, 0.05);
            playSound(SoundEvents.ENTITY_GENERIC_SMALL_FALL, 2f, 0.6f);
            triggerAnim("action", "recover");
            diveEnd = t;
        }
        // Dazed on the floor
        moveHelper.setMoveTo(getX(), floorY() + 0.1, getZ(), 0.3);
        if (t >= diveEnd + 30) {
            cooldown(CD_DIVE, 130);
            endMove();
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit) HiveMob.alarm(this, source);
        return hit;
    }
}
