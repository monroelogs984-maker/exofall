package com.bromax.exofall.entity.mob.hive;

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
import com.bromax.exofall.entity.mob.FlyingBug;
import com.bromax.exofall.entity.mob.HiveMob;



/**
 * Hive soldier. Slow, heavy sting with a long, obvious wind-up: it stops, curls its abdomen
 * forward and buzzes louder for 1.2 s, then stings whatever is still in reach. Back off during the
 * wind-up and it hits air.
 */
public class Stinger extends FlyingBug implements IMob, HiveMob {
    private static final DataParameter<Boolean> WINDING = EntityDataManager.createKey(Stinger.class, DataSerializers.BOOLEAN);
    private static final RawAnimation WINDUP = RawAnimation.begin().thenPlayAndHold("attack.windup");
    private static final BugSounds SOUNDS = new BugSounds(SoundEvents.ENTITY_PARROT_FLY, SoundEvents.ENTITY_PARROT_HURT,
            SoundEvents.ENTITY_PARROT_DEATH, null, 0.55f, 0.8f);

    static final int WINDUP_TICKS = 24, COOLDOWN = 40;
    static final double START_RANGE = 3.0, HIT_RANGE = 3.6;

    public Stinger(World level) {
        super(level);
        this.xpReward = 10;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return flyingAttrs(70, 28, 4, 0.55);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.dataManager.register(WINDING, false);
    }

    @Override
    protected BugSounds sounds() {
        return SOUNDS;
    }

    @Override
    protected void registerGoals() {
        tasks.addTask(2, new StingGoal());
        tasks.addTask(6, new WaterAvoidingRandomFlyingGoal(this, 1.0));
        tasks.addTask(7, new LookAtPlayerGoal(this, EntityPlayer.class, 10));
        targetTasks.addTask(1, new HurtByTargetGoal(this));
        targetTasks.addTask(2, new NearestAttackableTargetGoal<>(this, EntityPlayer.class, true));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt) HiveMob.alarm(this, source);
        return hurt;
    }

    @Override
    protected RawAnimation baseAnimation(AnimationState<? extends Bug> state) {
        return dataManager.get(WINDING) ? WINDUP : super.baseAnimation(state);
    }

    class StingGoal extends Goal {
        private int windup, cooldown;

        StingGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase t = getTarget();
            return t != null && E.isAlive(t);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            windup = 0;
            dataManager.set(WINDING, false);
        }

        @Override
        public void tick() {
            EntityLivingBase t = getTarget();
            if (t == null) return;
            if (cooldown > 0) cooldown--;
            getLookControl().setLookAt(t, 30, 30);
            double d = distanceTo(t);
            if (windup > 0) {
                setDeltaMovement(getDeltaMovement().scale(0.6));
                if (--windup == 0) {
                    dataManager.set(WINDING, false);
                    cooldown = COOLDOWN;
                    if (distanceTo(t) <= HIT_RANGE && hasLineOfSight(t)) {
                        if (doHurtTarget(t)) E.addEffect(t, new PotionEffect(MobEffects.POISON, 100, 1), Stinger.this);
                    } else {
                        triggerAnim("action", "attack");   // stings the air
                    }
                }
                return;
            }
            if (d < START_RANGE && cooldown == 0 && hasLineOfSight(t)) {
                windup = WINDUP_TICKS;
                dataManager.set(WINDING, true);
                playSound(SoundEvents.ENTITY_PARROT_FLY, 1.6f, 0.4f);
                return;
            }
            // close in to just over sting range, slightly above the target
            Vec3d to = E.position(t).addVector(0, E.getBbHeight(t) * 0.5, 0);
            Vec3d off = V.multiply(position().subtract(to), 1, 0, 1);
            off = off.lengthSquared() < 0.01 ? new Vec3d(1, 0, 0) : off.normalize();
            Vec3d want = to.add(off.scale(cooldown > 0 ? 4.5 : 2.2)).addVector(0, 0.6, 0);
            getMoveControl().setWantedPosition(want.x, want.y, want.z, 1.0);
        }
    }
}
