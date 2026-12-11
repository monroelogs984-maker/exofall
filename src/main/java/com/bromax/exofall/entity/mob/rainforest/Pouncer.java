package com.bromax.exofall.entity.mob.rainforest;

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
 * Rainforest jumping spider. From 3-7 blocks it crouches for 0.75 s, front legs raised and eyes
 * glinting (the tell), then leaps at where you stood when the crouch ended: 7 damage if it lands on
 * you. Sidestep during the leap. 3 s between leaps; bites for 4 meanwhile.
 */
public class Pouncer extends Bug implements IMob {
    private static final DataParameter<Integer> PHASE = EntityDataManager.createKey(Pouncer.class, DataSerializers.VARINT);
    static final int READY = 0, CROUCH = 1, LEAP = 2;
    private static final RawAnimation WINDUP = RawAnimation.begin().thenPlayAndHold("attack.windup");
    private static final RawAnimation LEAPING = RawAnimation.begin().thenLoop("move.leap");
    private static final BugSounds SOUNDS = BugSounds.of(null, SoundEvents.ENTITY_SPIDER_HURT, SoundEvents.ENTITY_SPIDER_DEATH, SoundEvents.ENTITY_SPIDER_STEP, 1.3f);

    static final int CROUCH_TICKS = 15, COOLDOWN = 60;
    static final double MIN = 3, MAX = 7;
    static final float LEAP_DAMAGE = 20;

    private int cooldown = 20, leapTicks;
    private boolean leapHit;

    public Pouncer(World level) {
        super(level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attrs(45, 10, 2, 0.3);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.dataManager.register(PHASE, READY);
    }

    @Override
    protected BugSounds sounds() {
        return SOUNDS;
    }

    @Override
    protected void registerGoals() {
        tasks.addTask(0, new FloatGoal(this));
        tasks.addTask(2, new LeapGoal());
        tasks.addTask(3, new MeleeAttackGoal(this, 1.2, true));
        tasks.addTask(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        tasks.addTask(6, new LookAtPlayerGoal(this, EntityPlayer.class, 8));
        tasks.addTask(7, new RandomLookAroundGoal(this));
        targetTasks.addTask(1, new HurtByTargetGoal(this));
        targetTasks.addTask(2, new NearestAttackableTargetGoal<>(this, EntityPlayer.class, true));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (cooldown > 0) cooldown--;
        if (dataManager.get(PHASE) != LEAP) return;
        leapTicks++;
        EntityLivingBase t = getTarget();
        if (!leapHit && t != null && getBoundingBox().grow(0.3).intersects(E.getBoundingBox(t))) {
            leapHit = true;
            if (E.hurt(t, ExoDamage.mobAttack(this), LEAP_DAMAGE)) triggerAnim("action", "attack");
        }
        if ((onGround() && leapTicks > 3) || leapTicks > 40) {
            dataManager.set(PHASE, READY);
            cooldown = COOLDOWN;
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected RawAnimation baseAnimation(AnimationState<? extends Bug> state) {
        switch (dataManager.get(PHASE)) {
            case CROUCH: return WINDUP;
            case LEAP: return LEAPING;
            default: return super.baseAnimation(state);
        }
    }

    class LeapGoal extends Goal {
        private int crouch;

        LeapGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase t = getTarget();
            if (t == null || !E.isAlive(t) || cooldown > 0 || !onGround()) return false;
            double d = distanceTo(t);
            return d >= MIN && d <= MAX && hasLineOfSight(t);
        }

        @Override
        public boolean canContinueToUse() {
            return crouch > 0 || dataManager.get(PHASE) == LEAP;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            crouch = CROUCH_TICKS;
            dataManager.set(PHASE, CROUCH);
            getNavigation().stop();
            playSound(SoundEvents.ENTITY_SPIDER_AMBIENT, 1.0f, 1.7f);
        }

        @Override
        public void stop() {
            crouch = 0;
            if (dataManager.get(PHASE) == CROUCH) dataManager.set(PHASE, READY);
        }

        @Override
        public void tick() {
            EntityLivingBase t = getTarget();
            if (crouch <= 0) return;
            getNavigation().stop();
            if (t == null) { crouch = 0; return; }
            getLookControl().setLookAt(t, 60, 30);
            if (crouch % 5 == 0 && level() instanceof World) {   // the tell: eye glint
                Vec3d f = V.directionFromRotation(0, renderYawOffset).scale(0.45);
                E.sendParticles(((World) (level())), EnumParticleTypes.CRIT_MAGIC, getX() + f.x, getY() + 0.55, getZ() + f.z, 2, 0.12, 0.05, 0.12, 0);
            }
            if (--crouch > 0) return;
            // ballistic hop at where the target stands now: ~11 ticks airborne, air drag 0.91 (~7x the launch speed covered)
            Vec3d d = E.position(t).subtract(position());
            double h = Math.sqrt(d.x * d.x + d.z * d.z);
            double v = Math.min(1.2, (h + 0.6) / 6.8);   // aim a little past the target so the landing overlaps it
            Vec3d dir = h < 1.0E-3 ? Vec3d.ZERO : new Vec3d(d.x / h, 0, d.z / h);
            setDeltaMovement(dir.x * v, 0.45 + Math.max(0, d.y) * 0.08, dir.z * v);
            isAirBorne = true;
            leapTicks = 0;
            leapHit = false;
            dataManager.set(PHASE, LEAP);
            playSound(SoundEvents.ENTITY_SPIDER_STEP, 1.2f, 1.8f);
        }
    }
}
