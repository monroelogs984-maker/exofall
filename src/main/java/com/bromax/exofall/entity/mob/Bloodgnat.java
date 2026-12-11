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
 * Swamp meteor mosquito. Comes in swarms of 3-5 with a constant high whine. Each bite drains a
 * little health (healing the gnat) and gives Weakness. After three bites a gnat is full and leaves
 * for 30 seconds, so a swarm wears itself out. Campfire smoke (a lit campfire under it) scatters it.
 */
public class Bloodgnat extends Bug implements IMob {
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("move.fly");
    private static final RawAnimation BITE = RawAnimation.begin().thenPlay("attack.bite");

    static final int BITES_TO_SATE = 3;
    static final int SATED_TICKS = 600;
    static final int SMOKED_TICKS = 100;

    private final AnimationFactory cache = GeoEntity.createInstanceCache(this);
    private int bites;
    private int satedTicks;
    private int smokedTicks;
    private BlockPos smokeSource;

    public Bloodgnat(World level) {
        super(level);
        this.moveHelper = new net.minecraft.entity.ai.EntityFlyHelper(this);
        this.xpReward = 2;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Bug.createMobAttributes().add(Attributes.MAX_HEALTH, 12).add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FLYING_SPEED, 0.8).add(Attributes.FOLLOW_RANGE, 20);
    }

    @Override
    protected PathNavigate createNavigator(World level) {
        PathNavigateFlying nav = new PathNavigateFlying(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanEnterDoors(true);
        return nav;
    }

    @Override
    protected void registerGoals() {
        tasks.addTask(1, new FleeSmokeGoal());
        tasks.addTask(2, new MeleeAttackGoal(this, 1.2, true));
        tasks.addTask(6, new WaterAvoidingRandomFlyingGoal(this, 1.0));
        targetTasks.addTask(1, new HurtByTargetGoal(this));
        targetTasks.addTask(2, new NearestAttackableTargetGoal<>(this, EntityPlayer.class, true));
        targetTasks.addTask(3, new NearestAttackableTargetGoal<>(this, Mudgrub.class, true));
    }

    public boolean isSated() {
        return satedTicks > 0;
    }

    public boolean isSmoked() {
        return smokedTicks > 0;
    }

    @Override
    public boolean canAttack(EntityLivingBase target) {
        return !isSated() && !isSmoked() && super.canAttack(target);
    }

    @Override
    public boolean doHurtTarget(Entity entity) {
        boolean hit = super.doHurtTarget(entity);
        if (hit && entity instanceof EntityLivingBase) {
            heal(2);
            E.addEffect(((EntityLivingBase) (entity)), new PotionEffect(MobEffects.WEAKNESS, 100, 0), this);
            triggerAnim("main", "bite");
            if (++bites >= BITES_TO_SATE) {
                bites = 0;
                satedTicks = SATED_TICKS;
                setTarget(null);
            }
        }
        return hit;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (satedTicks > 0) satedTicks--;
        if (smokedTicks > 0) smokedTicks--;
        if (ticksExisted % 10 == 0) {
            BlockPos fire = findSmoke();
            if (fire != null) {
                smokedTicks = SMOKED_TICKS;
                smokeSource = fire;
                setTarget(null);
            }
        }
    }

    /** A lit campfire up to 10 blocks below and 3 to the side counts as being in its smoke. */
    private BlockPos findSmoke() {
        BlockPos p = blockPosition();
        for (BlockPos q : BlockPos.getAllInBoxMutable(p.add(-3, -10, -3), p.add(3, 1, 3))) {
            if (E.isSmoky(level().getBlockState(q))) return q.toImmutable();
        }
        return null;
    }

    @Override
    public boolean isNoGravity() {
        return !isDeadOrDying();   // always flying; /summon NBT would otherwise reset it
    }

    @Override
    public void addAdditionalSaveData(NBTTagCompound tag) {
        super.addAdditionalSaveData(tag);
        tag.setInteger("Bites", bites);
        tag.setInteger("Sated", satedTicks);
    }

    @Override
    public void readAdditionalSaveData(NBTTagCompound tag) {
        super.readAdditionalSaveData(tag);
        bites = tag.getInteger("Bites");
        satedTicks = tag.getInteger("Sated");
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void updateFallState(double y, boolean onGround, IBlockState state, BlockPos pos) {}

    @Override
    public float getVoicePitch() {
        return 1.8f + random.nextFloat() * 0.3f;
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_PARROT_FLY; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.ENTITY_SILVERFISH_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_SILVERFISH_DEATH; }

    @Override
    protected float getSoundVolume() {
        return 0.5f;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 40;
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 3, state -> state.setAndContinue(FLY))
                .triggerableAnim("bite", BITE));
    }

    @Override
    public AnimationFactory getAnimatableInstanceCache() {
        return cache;
    }

    /** Smoked: climb up and away for a few seconds. */
    class FleeSmokeGoal extends Goal {
        FleeSmokeGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return isSmoked();
        }

        /** Sideways away from the fire (climbing would keep it in the smoke column). */
        @Override
        public void tick() {
            if (ticksExisted % 20 != 0 && getMoveControl().hasWanted()) return;
            Vec3d away = smokeSource == null ? new Vec3d(random.nextGaussian(), 0, random.nextGaussian())
                    : V.multiply(position().subtract(V.atCenterOf(smokeSource)), 1, 0, 1);
            if (away.lengthSquared() < 0.01) away = new Vec3d(1, 0, 0);
            away = away.normalize().rotateYaw((random.nextFloat() - 0.5f) * 1.2f);
            Vec3d to = position().addVector(away.x * 10, random.nextInt(3) - 1, away.z * 10);
            getMoveControl().setWantedPosition(to.x, to.y, to.z, 1.3);
        }
    }
}
