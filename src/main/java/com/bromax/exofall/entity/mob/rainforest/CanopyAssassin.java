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
import com.bromax.exofall.effect.BleedingEffect;
import com.bromax.exofall.entity.mob.Bug;
import com.bromax.exofall.entity.mob.BugSounds;



/**
 * Rainforest assassin bug. Hangs upside-down under ceilings (tunnel roofs, canopy leaves). The
 * tell: a silk thread and drips fall from it whenever a player is within 10 blocks, so look up.
 * When a player passes under it (within 2.5 blocks sideways) it drops after 0.5 s: 8 damage and a
 * Bleeding stack if it lands on them. Then it fights on the ground (4 damage) and climbs back up
 * after 10 calm seconds.
 */
public class CanopyAssassin extends Bug implements IMob {
    private static final DataParameter<Integer> STATE = EntityDataManager.createKey(CanopyAssassin.class, DataSerializers.VARINT);
    public static final int GROUND = 0, CLINGING = 1, DROPPING = 2, CLIMBING = 3;
    private static final RawAnimation CLING = RawAnimation.begin().thenLoop("misc.cling");
    private static final RawAnimation DROP = RawAnimation.begin().thenPlayAndHold("misc.drop");
    private static final BugSounds SOUNDS = BugSounds.of(null, SoundEvents.ENTITY_SILVERFISH_HURT, SoundEvents.ENTITY_SILVERFISH_DEATH, SoundEvents.ENTITY_SPIDER_STEP, 1.1f);

    static final int TELL_TICKS = 10, CALM_TO_CLIMB = 200, MAX_CEILING = 6;
    static final double TRIGGER = 2.5, WARN = 10;
    static final float DROP_DAMAGE = 24;

    private int tell, calm;
    @Nullable private EntityLivingBase prey;

    public CanopyAssassin(World level) {
        super(level);
        this.xpReward = 9;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attrs(45, 10, 2, 0.32);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.dataManager.register(STATE, GROUND);
    }

    public int state() {
        return dataManager.get(STATE);
    }

    public boolean isClinging() {
        return state() == CLINGING;
    }

    private void setState(int s) {
        dataManager.set(STATE, s);
        setNoGravity(s == CLINGING || s == CLIMBING);
    }

    @Override
    protected BugSounds sounds() {
        return SOUNDS;
    }

    @Override
    protected void registerGoals() {
        tasks.addTask(0, new FloatGoal(this));
        tasks.addTask(1, new HangGoal());
        tasks.addTask(3, new MeleeAttackGoal(this, 1.2, true));
        tasks.addTask(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        tasks.addTask(6, new LookAtPlayerGoal(this, EntityPlayer.class, 8));
        targetTasks.addTask(1, new HurtByTargetGoal(this));
        targetTasks.addTask(2, new NearestAttackableTargetGoal<>(this, EntityPlayer.class, 10, true, false, p -> !isClinging()));
    }

    @Override
    public IEntityLivingData finalizeSpawn(DifficultyInstance difficulty, @Nullable IEntityLivingData data) {
        IEntityLivingData d = super.finalizeSpawn(difficulty, data);
        BlockPos ceiling = ceiling();
        if (ceiling != null) {
            moveTo(getX(), ceiling.getY() - getBbHeight(), getZ());
            setState(CLINGING);
        }
        return d;
    }

    /** The first solid underside within 6 blocks straight up, with open air all the way to it. */
    @Nullable
    private BlockPos ceiling() {
        BlockPos p = blockPosition();
        for (int i = 1; i <= MAX_CEILING; i++) {
            BlockPos q = p.up(i);
            IBlockState s = level().getBlockState(q);
            if (s.isSideSolid(level(), q, EnumFacing.DOWN) || s.getMaterial() == net.minecraft.block.material.Material.LEAVES) return i >= 3 ? q : null;
            if (E.hasCollision(s, level(), q)) return null;
        }
        return null;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof World)) return;
        switch (state()) {
            case CLINGING: {
                setDeltaMovement(Vec3d.ZERO);
                boolean anchored = level().getBlockState(new BlockPos(getX(), getBoundingBox().maxY + 0.1, getZ())).getMaterial().isSolid();
                if (!anchored) { setState(GROUND); return; }
                EntityPlayer near = E.getNearestPlayer(((World) (level())), getX(), getY(), getZ(), WARN, EntitySelectors.CAN_AI_TARGET);
                if (near != null && ticksExisted % 6 == 0) {   // the tell: silk thread + drips
                    E.sendParticles(((World) (level())), EnumParticleTypes.DRIP_WATER, getX(), getY() - 0.1, getZ(), 1, 0.05, 0, 0.05, 0);
                    E.sendParticles(((World) (level())), EnumParticleTypes.TOWN_AURA, getX(), getY() - 0.6, getZ(), 3, 0.02, 0.4, 0.02, 0);
                }
                if (tell > 0) {
                    if (--tell == 0) drop();
                    return;
                }
                if (near != null && E.getY(near) < getY() && Math.hypot(E.getX(near) - getX(), E.getZ(near) - getZ()) < TRIGGER) {
                    prey = near;
                    tell = TELL_TICKS;
                    playSound(SoundEvents.ENTITY_SPIDER_AMBIENT, 0.8f, 1.8f);
                }
            } break;
            case DROPPING: {
                if (prey != null && E.isAlive(prey) && getBoundingBox().grow(0.4).intersects(E.getBoundingBox(prey))) {
                    if (E.hurt(prey, ExoDamage.mobAttack(this), DROP_DAMAGE)) BleedingEffect.addStack(prey, this);
                    triggerAnim("action", "attack");
                    setTarget(prey);
                    prey = null;
                }
                if (onGround()) {
                    setState(GROUND);
                    prey = null;
                }
            } break;
            case CLIMBING: {
                setDeltaMovement(0, 0.15, 0);
                if (collidedVertically || collidedHorizontally) setState(CLINGING);
                if (++calm > CALM_TO_CLIMB + 80) setState(GROUND);   // nothing up there after all
            } break;
            default: {
                if (getTarget() != null) { calm = 0; return; }
                if (++calm > CALM_TO_CLIMB && onGround() && ceiling() != null) {
                    calm = CALM_TO_CLIMB;
                    setState(CLIMBING);
                }
            } break;
        }
    }

    private void drop() {
        setState(DROPPING);
        calm = 0;
        setDeltaMovement(0, -0.3, 0);
        playSound(SoundEvents.ENTITY_SPIDER_HURT, 0.8f, 1.6f);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !world.isRemote && (isClinging() || state() == CLIMBING)) {
            tell = 0;
            setState(DROPPING);   // shot down
        }
        return hurt;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return !isClinging() && super.isPushable();
    }

    @Override
    protected RawAnimation baseAnimation(AnimationState<? extends Bug> state) {
        switch (state()) {
            case CLINGING: case CLIMBING: return CLING;
            case DROPPING: return DROP;
            default: return super.baseAnimation(state);
        }
    }

    @Override
    public void addAdditionalSaveData(NBTTagCompound tag) {
        super.addAdditionalSaveData(tag);
        tag.setInteger("Hang", state() == CLINGING ? CLINGING : GROUND);
    }

    @Override
    public void readAdditionalSaveData(NBTTagCompound tag) {
        super.readAdditionalSaveData(tag);
        setState(tag.getInteger("Hang"));
    }

    /** No wandering or chasing while up on the ceiling. */
    class HangGoal extends Goal {
        HangGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return state() != GROUND;
        }

        @Override
        public void tick() {
            getNavigation().stop();
        }
    }
}
