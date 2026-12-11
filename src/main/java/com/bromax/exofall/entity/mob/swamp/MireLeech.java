package com.bromax.exofall.entity.mob.swamp;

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
 * Swamp leech. Lurks in murky pools and only hunts things that are in the water. The tell: ripples
 * on the surface drift toward you as it closes in. When it touches you it latches onto your legs and
 * drains 1 heart every 2 s (healing itself). Climb out of the water or hit it to knock it off.
 */
public class MireLeech extends Bug implements IMob {
    private static final DataParameter<Integer> HOST = EntityDataManager.createKey(MireLeech.class, DataSerializers.VARINT);
    private static final RawAnimation SWIM = RawAnimation.begin().thenLoop("move.swim");
    private static final RawAnimation LATCH = RawAnimation.begin().thenLoop("misc.latch");
    private static final BugSounds SOUNDS = BugSounds.of(null, SoundEvents.ENTITY_SMALL_SLIME_HURT, SoundEvents.ENTITY_SMALL_SLIME_DEATH, null, 0.7f);

    static final int DRAIN_EVERY = 40, MAX_LATCH = 600, DRY_LIMIT = 10;
    static final float DRAIN = 6;

    private int latched, dry, relatch;

    public MireLeech(World level) {
        super(level);
        useAmphibiousMovement(85, 0.1F);
        this.xpReward = 4;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attrs(24, 4, 0, 1.0);
    }

    @Override
    public boolean getCanSpawnHere() {
        BlockPos p = new BlockPos(posX, getEntityBoundingBox().minY, posZ);
        return world.getDifficulty() != EnumDifficulty.PEACEFUL && world.getBlockState(p).getMaterial() == net.minecraft.block.material.Material.WATER
                && !(world.getBiome(p) instanceof com.bromax.exofall.registry.ModBiomes.MeteorBiome && world.canSeeSky(p));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.dataManager.register(HOST, -1);
    }

    @Nullable
    public EntityLivingBase host() {
        int id = dataManager.get(HOST);
        return id >= 0 && world.getEntityByID(id) instanceof EntityLivingBase ? ((EntityLivingBase) (world.getEntityByID(id))) : null;
    }

    public boolean isLatched() {
        return dataManager.get(HOST) >= 0;
    }

    @Override
    protected BugSounds sounds() {
        return SOUNDS;
    }

    @Override
    protected PathNavigate createNavigator(World level) {
        return new PathNavigateGround(this, level);
    }

    @Override
    protected void registerGoals() {
        tasks.addTask(1, new MeleeAttackGoal(this, 1.3, true) {
            @Override
            public boolean canUse() {
                return !isLatched() && super.canUse();
            }
        });
        tasks.addTask(3, new RandomSwimmingGoal(this, 0.8, 60));
        targetTasks.addTask(1, new HurtByTargetGoal(this));
        targetTasks.addTask(2, new NearestAttackableTargetGoal<>(this, EntityPlayer.class, 10, true, false, p -> p.isInWater()));
    }

    /** A landed bite latches on instead of just hurting. */
    @Override
    public boolean doHurtTarget(Entity target) {
        if (relatch > 0 || !(target instanceof EntityLivingBase) || !((EntityLivingBase) (target)).isInWater()) return super.doHurtTarget(target);
        dataManager.set(HOST, E.getId(((EntityLivingBase) (target))));
        latched = 0;
        dry = 0;
        playSound(SoundEvents.ENTITY_SLIME_ATTACK, 1.0f, 0.6f);
        triggerAnim("action", "attack");
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        EntityLivingBase h = host();
        if (h == null) {
            noClip = false;
            return;
        }
        // ride along on the host's legs, behind them
        noClip = true;
        Vec3d back = V.directionFromRotation(0, E.getYRot(h)).scale(-0.35);
        setPos(E.getX(h) + back.x, E.getY(h) + 0.25, E.getZ(h) + back.z);
        setDeltaMovement(Vec3d.ZERO);
        setYRot(E.getYRot(h));
        renderYawOffset = E.getYRot(h);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (relatch > 0) relatch--;
        EntityLivingBase h = host();
        if (h == null) {
            if (isLatched()) dataManager.set(HOST, -1);
            ripples();
            return;
        }
        getNavigation().stop();
        dry = h.isInWater() ? 0 : dry + 1;
        if (!E.isAlive(h) || dry > DRY_LIMIT || ++latched > MAX_LATCH || (h instanceof EntityPlayer && (((EntityPlayer) (h)).isCreative() || ((EntityPlayer) (h)).isSpectator()))) {
            detach(false);
            return;
        }
        if (latched % DRAIN_EVERY == 0 && E.hurt(h, ExoDamage.mobAttack(this), DRAIN)) {
            heal(DRAIN);
            playSound(SoundEvents.ENTITY_GENERIC_DRINK, 0.7f, 0.5f);
        }
    }

    /** The tell: surface ripples above the leech while it stalks someone in the water. */
    private void ripples() {
        if (getTarget() == null || !isInWater() || ticksExisted % 4 != 0 || !(level() instanceof World)) return;
        BlockPos p = blockPosition();
        for (int i = 0; i < 8 && world.getBlockState(p.up()).getMaterial() == net.minecraft.block.material.Material.WATER; i++) p = p.up();
        E.sendParticles(((World) (level())), EnumParticleTypes.WATER_WAKE, getX(), p.getY() + 1.0, getZ(), 3, 0.25, 0, 0.25, 0.02);
    }

    private void detach(boolean knocked) {
        EntityLivingBase h = host();
        dataManager.set(HOST, -1);
        noClip = false;
        relatch = 60;
        if (h != null) {
            Vec3d away = V.multiply(position().subtract(E.position(h)), 1, 0, 1);
            away = away.lengthSquared() < 1.0E-4 ? new Vec3d(0.3, 0, 0) : away.normalize();
            moveTo(E.getX(h) + away.x * 0.8, E.getY(h) + 0.1, E.getZ(h) + away.z * 0.8);
            setDeltaMovement(away.x * (knocked ? 0.5 : 0.2), 0.3, away.z * (knocked ? 0.5 : 0.2));
        }
        playSound(SoundEvents.ENTITY_SMALL_SLIME_SQUISH, 1.0f, 0.7f);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && isLatched() && !world.isRemote) detach(true);
        return hurt;
    }

    @Override
    public void move(MoverType type, double x, double y, double z) {
        if (!isLatched()) super.move(type, x, y, z);
    }

    @Override
    public boolean isPushable() {
        return !isLatched() && super.isPushable();
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isLatched() && super.canBeCollidedWith();
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByWater() {
        return false;
    }

    @Override
    public void travel(Vec3d input) {
        if (isLatched()) return;
        super.travel(input);
    }

    @Override
    protected RawAnimation baseAnimation(AnimationState<? extends Bug> state) {
        if (isLatched()) return LATCH;
        return isInWater() ? SWIM : super.baseAnimation(state);
    }
}
