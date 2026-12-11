package com.bromax.exofall.entity.mob;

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




/**
 * A mantis that hides in cover and ambushes. When calm it walks into nearby cover (Sapcane, alien
 * plants...) and crouches still. A player (or prey) that comes within reach sets off the TELL: the
 * cover rustles (particles + sound, {@link #tell}) and the mantis rocks with its arms raised for one
 * second, then it lunges and fights normally. Hurting it while hidden makes it fight at once.
 */
public abstract class AmbushMantis extends Bug implements IMob {
    public static final byte ROAM = 0, HIDDEN = 1, TELL = 2;
    private static final DataParameter<Byte> STATE = EntityDataManager.createKey(AmbushMantis.class, DataSerializers.BYTE);
    private static final RawAnimation HIDE = RawAnimation.begin().thenLoop("misc.hide");
    private static final RawAnimation WINDUP = RawAnimation.begin().thenPlayAndHold("attack.windup");

    static final int TELL_TICKS = 20;
    static final double DETECT_PLAYER = 6, DETECT_PREY = 5;

    private int calmTicks;

    protected AmbushMantis(World level) {
        super(level);
        this.xpReward = 10;
    }

    /** Blocks this mantis hides in. */
    protected abstract boolean isCover(IBlockState state);

    /** The ambush tell: rustle the cover around it. Called at the start and halfway through. */
    protected abstract void tell(World level, BlockPos at);

    /** Non-player things it ambushes. */
    protected abstract boolean isPrey(EntityLivingBase e);

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.dataManager.register(STATE, ROAM);
    }

    public byte ambushState() {
        return dataManager.get(STATE);
    }

    void setAmbushState(byte s) {
        dataManager.set(STATE, s);
    }

    @Override
    protected void registerGoals() {
        tasks.addTask(0, new FloatGoal(this));
        tasks.addTask(1, new AmbushGoal());
        tasks.addTask(2, new MeleeAttackGoal(this, 1.3, true));
        tasks.addTask(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        tasks.addTask(6, new LookAtPlayerGoal(this, EntityPlayer.class, 8));
        tasks.addTask(7, new RandomLookAroundGoal(this));
        targetTasks.addTask(1, new HurtByTargetGoal(this));
        targetTasks.addTask(2, new NearestAttackableTargetGoal<>(this, EntityPlayer.class, 10, true, false, p -> ambushState() == ROAM));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (getTarget() != null) {
            calmTicks = 0;
            if (ambushState() != ROAM) setAmbushState(ROAM);
        } else {
            calmTicks++;
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt) setAmbushState(ROAM);
        return hurt;
    }

    @Override
    protected RawAnimation baseAnimation(AnimationState<? extends Bug> state) {
        switch (ambushState()) {
            case HIDDEN: return HIDE;
            case TELL: return WINDUP;
            default: return super.baseAnimation(state);
        }
    }

    @Override
    public void addAdditionalSaveData(NBTTagCompound tag) {
        super.addAdditionalSaveData(tag);
        tag.setBoolean("Hidden", ambushState() == HIDDEN);
    }

    @Override
    public void readAdditionalSaveData(NBTTagCompound tag) {
        super.readAdditionalSaveData(tag);
        if (tag.getBoolean("Hidden")) setAmbushState(HIDDEN);
    }

    /** Walk into cover, crouch, wait, tell, lunge. Only runs while it has no target. */
    class AmbushGoal extends Goal implements com.bromax.exofall.entity.mob.pet.WildOnly {
        @Nullable private BlockPos cover;
        @Nullable private EntityLivingBase prey;
        private int tellTicks;

        AmbushGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return getTarget() == null && (calmTicks > 60 || ambushState() != ROAM);
        }

        @Override
        public boolean canContinueToUse() {
            return getTarget() == null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            if (ambushState() == ROAM) {
                cover = findCover();
                if (cover != null) getNavigation().moveTo(cover.getX() + 0.5, cover.getY(), cover.getZ() + 0.5, 0.9);
            }
        }

        @Override
        public void stop() {
            if (ambushState() == TELL) setAmbushState(HIDDEN);
            prey = null;
        }

        @Override
        public void tick() {
            switch (ambushState()) {
                case ROAM: {
                    if (cover == null || getNavigation().isDone() || distanceToSqr(V.atBottomCenterOf(cover)) < 1.5) {
                        getNavigation().stop();
                        setAmbushState(HIDDEN);
                    }
                } break;
                case HIDDEN: {
                    getNavigation().stop();
                    if (ticksExisted % 4 != 0) return;
                    EntityLivingBase found = E.getNearestPlayer(level(), getX(), getY(), getZ(), DETECT_PLAYER,
                            e -> EntitySelectors.CAN_AI_TARGET.apply(e) && hasLineOfSight(e));
                    if (found == null) {
                        found = E.nearest(E.getEntitiesOfClass(world, EntityLivingBase.class, getBoundingBox().grow(DETECT_PREY),
                                e -> e != AmbushMantis.this && E.canAttack(AmbushMantis.this, e) && isPrey(e)), AmbushMantis.this);
                    }
                    if (found != null && level() instanceof World) {
                        prey = found;
                        tellTicks = TELL_TICKS;
                        setAmbushState(TELL);
                        tell(((World) (level())), blockPosition());
                    }
                } break;
                case TELL: {
                    getNavigation().stop();
                    if (prey == null || !E.isAlive(prey) || distanceToSqr(prey) > 100) {
                        setAmbushState(HIDDEN);
                        return;
                    }
                    getLookControl().setLookAt(prey, 60, 60);
                    tellTicks--;
                    if (tellTicks == TELL_TICKS / 2 && level() instanceof World) tell(((World) (level())), blockPosition());
                    if (tellTicks <= 0) {
                        Vec3d d = V.multiply(E.position(prey).subtract(position()), 1, 0, 1).normalize();
                        setDeltaMovement(d.x * 0.7, 0.35, d.z * 0.7);
                        setAmbushState(ROAM);
                        setTarget(prey);
                    }
                } break;
                default: {} break;
            }
        }

        @Nullable
        private BlockPos findCover() {
            BlockPos best = null;
            double bestD = Double.MAX_VALUE;
            BlockPos me = blockPosition();
            for (BlockPos p : BlockPos.getAllInBoxMutable(me.add(-8, -2, -8), me.add(8, 2, 8))) {
                if (!isCover(level().getBlockState(p))) continue;
                double d = p.distanceSq(me);
                if (d < bestD) {
                    bestD = d;
                    best = p.toImmutable();
                }
            }
            return best;
        }
    }
}
