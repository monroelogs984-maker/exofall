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
import com.bromax.exofall.entity.mob.SpitGlob;



/**
 * Hive artillery. Hovers 6-12 blocks off and a little above its target. The tell: it stops, tips
 * its head back and its glowing belly pumps for 1 s (dripping resin), then it spits a propolis
 * glob: 4 damage, Slowness II for 3 s, and sticky puddles on the floor for 10 s.
 */
public class PropolisSpitter extends FlyingBug implements IMob, HiveMob {
    private static final DataParameter<Boolean> WINDING = EntityDataManager.createKey(PropolisSpitter.class, DataSerializers.BOOLEAN);
    private static final RawAnimation WINDUP = RawAnimation.begin().thenPlayAndHold("attack.windup");
    private static final BugSounds SOUNDS = new BugSounds(SoundEvents.ENTITY_PARROT_FLY, SoundEvents.ENTITY_PARROT_HURT, SoundEvents.ENTITY_PARROT_DEATH, null, 0.7f, 0.7f);

    static final int WINDUP_TICKS = 20, COOLDOWN = 60;
    static final double MIN = 6, MAX = 12, RANGE = 16;

    private int cooldown = 30;

    public PropolisSpitter(World level) {
        super(level);
        this.xpReward = 9;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return flyingAttrs(44, 8, 2, 0.5);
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
        tasks.addTask(2, new SpitGoal());
        tasks.addTask(6, new WaterAvoidingRandomFlyingGoal(this, 1.0));
        tasks.addTask(7, new LookAtPlayerGoal(this, EntityPlayer.class, 12));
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
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (cooldown > 0) cooldown--;
    }

    @Override
    protected RawAnimation baseAnimation(AnimationState<? extends Bug> state) {
        return dataManager.get(WINDING) ? WINDUP : super.baseAnimation(state);
    }

    class SpitGoal extends Goal {
        private int windup;

        SpitGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase t = getTarget();
            return t != null && E.isAlive(t) && distanceTo(t) < RANGE * 1.5;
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
            getLookControl().setLookAt(t, 30, 30);
            if (windup > 0) {
                setDeltaMovement(getDeltaMovement().scale(0.5));
                if (windup % 4 == 0 && level() instanceof World)
                    E.sendParticles(((World) (level())), EnumParticleTypes.DRIP_LAVA, getX(), getY() + 0.3, getZ(), 2, 0.2, 0.1, 0.2, 0);
                if (--windup == 0) spit(t);
                return;
            }
            double d = distanceTo(t);
            if (d >= MIN - 1 && d <= RANGE && cooldown == 0 && hasLineOfSight(t)) {
                windup = WINDUP_TICKS;
                dataManager.set(WINDING, true);
                playSound(SoundEvents.BLOCK_SLIME_STEP, 1.5f, 0.6f);
                return;
            }
            // hold a ring 6-12 blocks out, 2-3 blocks above the target
            Vec3d to = E.position(t);
            Vec3d off = V.multiply(position().subtract(to), 1, 0, 1);
            off = off.lengthSquared() < 0.01 ? new Vec3d(1, 0, 0) : off.normalize();
            double want = Math.max(MIN + 1, Math.min(MAX - 1, d));
            Vec3d at = to.add(off.scale(want)).addVector(0, 2.5, 0);
            getMoveControl().setWantedPosition(at.x, at.y, at.z, 1.0);
        }

        private void spit(EntityLivingBase t) {
            dataManager.set(WINDING, false);
            cooldown = COOLDOWN;
            SpitGlob g = SpitGlob.propolis(PropolisSpitter.this);
            double dx = E.getX(t) - getX(), dz = E.getZ(t) - getZ();
            double dy = E.getY(t, 0.3) - g.getY();
            g.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.1, dz, 1.0f, 2.0f);
            level().spawnEntity(g);
            triggerAnim("action", "attack");
            playSound(SoundEvents.ENTITY_LLAMA_SPIT, 1.0f, 0.7f);
        }
    }
}
