package com.bromax.exofall.entity.mob.desert;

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
import com.bromax.exofall.entity.mob.Hideable;



/**
 * Desert ambusher. Lies buried in sand, invisible. Anything that walks within ~3.5 blocks gets
 * 0.8 s of warning: sand puffs up and hisses where it is (the tell). Then it bursts out and bites.
 * Reburrows after 5 calm seconds on sand. Hitting it while buried digs it out at once.
 */
public class Sanddiver extends Bug implements IMob, Hideable {
    private static final DataParameter<Boolean> BURROWED = EntityDataManager.createKey(Sanddiver.class, DataSerializers.BOOLEAN);
    private static final RawAnimation EMERGE = RawAnimation.begin().thenPlay("misc.emerge");
    private static final BugSounds SOUNDS = BugSounds.of(null, SoundEvents.ENTITY_SILVERFISH_HURT, SoundEvents.ENTITY_SILVERFISH_DEATH, SoundEvents.BLOCK_SAND_STEP, 0.7f);

    static final int TELL_TICKS = 16, CALM_TO_BURROW = 100;
    static final double DETECT = 3.5;

    private int emergeTicks, calm;
    @Nullable private EntityLivingBase prey;

    public Sanddiver(World level) {
        super(level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attrs(55, 18, 4, 0.3);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.dataManager.register(BURROWED, false);
    }

    public boolean isBurrowed() {
        return dataManager.get(BURROWED);
    }

    void setBurrowed(boolean b) {
        dataManager.set(BURROWED, b);
    }

    @Override
    public boolean isHidden() {
        return isBurrowed();
    }

    @Override
    protected BugSounds sounds() {
        return SOUNDS;
    }

    @Override
    protected void registerGoals() {
        tasks.addTask(0, new FloatGoal(this));
        tasks.addTask(1, new HoldStillGoal());
        tasks.addTask(2, new MeleeAttackGoal(this, 1.3, true));
        tasks.addTask(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        tasks.addTask(6, new LookAtPlayerGoal(this, EntityPlayer.class, 8));
        tasks.addTask(7, new RandomLookAroundGoal(this));
        targetTasks.addTask(1, new HurtByTargetGoal(this));
        targetTasks.addTask(2, new NearestAttackableTargetGoal<>(this, EntityPlayer.class, 10, true, false, p -> !isBurrowed()));
    }

    @Override
    public IEntityLivingData finalizeSpawn(DifficultyInstance difficulty, @Nullable IEntityLivingData data) {
        if (world.getBlockState(blockPosition().down()).getMaterial() == net.minecraft.block.material.Material.SAND) setBurrowed(true);
        return super.finalizeSpawn(difficulty, data);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof World)) return;
        if (emergeTicks > 0) {
            emergeTicks--;
            IBlockState sand = ((World) (level())).getBlockState(blockPosition().down());
            if (emergeTicks % 2 == 0) {
                E.sendParticles(((World) (level())), Particle.block(sand.getMaterial() == net.minecraft.block.material.Material.AIR ? Blocks.SAND.getDefaultState() : sand),
                        getX(), getY() + 0.2, getZ(), 10, 0.5, 0.15, 0.5, 0.15);
            }
            if (emergeTicks == TELL_TICKS / 2) playSound(SoundEvents.BLOCK_SAND_BREAK, 1.4f, 0.6f);
            if (emergeTicks == 0) emerge(prey);
            return;
        }
        if (isBurrowed()) {
            if (ticksExisted % 5 == 0) {
                EntityLivingBase found = E.getNearestPlayer(((World) (level())), getX(), getY(), getZ(), DETECT, EntitySelectors.CAN_AI_TARGET);
                if (found == null) {
                    found = E.getEntitiesOfClass(((World) (level())), EntityLivingBase.class, getBoundingBox().grow(3),
                            e -> e instanceof EmberBeetle || e instanceof GoldenScarab).stream().findFirst().orElse(null);
                }
                if (found != null) {
                    prey = found;
                    emergeTicks = TELL_TICKS;
                    playSound(SoundEvents.BLOCK_SAND_BREAK, 1.4f, 0.8f);
                }
            }
            return;
        }
        if (getTarget() == null) {
            if (++calm > CALM_TO_BURROW && onGround() && ((World) (level())).getBlockState(blockPosition().down()).getMaterial() == net.minecraft.block.material.Material.SAND) {
                calm = 0;
                getNavigation().stop();
                setBurrowed(true);
                playSound(SoundEvents.BLOCK_SAND_PLACE, 1.0f, 0.7f);
            }
        } else {
            calm = 0;
        }
    }

    private void emerge(@Nullable EntityLivingBase target) {
        setBurrowed(false);
        triggerAnim("action", "emerge");
        playSound(SoundEvents.BLOCK_SAND_BREAK, 1.5f, 1.0f);
        if (target != null && E.isAlive(target)) {
            setTarget(target);
            Vec3d d = V.multiply(E.position(target).subtract(position()), 1, 0, 1);
            if (d.lengthSquared() > 0.01) d = d.normalize();
            setDeltaMovement(d.x * 0.5, 0.4, d.z * 0.5);
            if (distanceTo(target) < 2.5) doHurtTarget(target);
        }
        prey = null;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && (isBurrowed() || emergeTicks > 0)) {
            emergeTicks = 0;
            emerge(null);
        }
        return hurt;
    }

    @Override
    protected void addTriggers(AnimationController<Bug> action) {
        action.triggerableAnim("emerge", EMERGE);
    }

    @Override
    public void addAdditionalSaveData(NBTTagCompound tag) {
        super.addAdditionalSaveData(tag);
        tag.setBoolean("Burrowed", isBurrowed());
    }

    @Override
    public void readAdditionalSaveData(NBTTagCompound tag) {
        super.readAdditionalSaveData(tag);
        setBurrowed(tag.getBoolean("Burrowed"));
    }

    /** No moving while buried or bursting out. */
    class HoldStillGoal extends Goal {
        HoldStillGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isBurrowed() || emergeTicks > 0;
        }

        @Override
        public void tick() {
            getNavigation().stop();
            setDeltaMovement(0, getDeltaMovement().y, 0);
        }
    }

    @Override
    public boolean isPushable() {
        return !isBurrowed() && super.isPushable();
    }

    @Override
    protected void playStepSound(BlockPos pos, IBlockState state) {
        if (!isBurrowed()) super.playStepSound(pos, state);
    }
}
