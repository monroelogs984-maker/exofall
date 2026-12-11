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
 * Swamp meteor dragonfly. It never bites from the air: it climbs to a point above and to the side
 * of its target, hangs there for a second with its wings buzzing loud (the tell), then dives in a
 * straight line at where the target was when the wind-up ended. Step aside and it misses; hit it
 * during the wind-up and it breaks off. Also hunts Bloodgnats and Mudgrubs.
 */
public class Glasswing extends Bug implements IMob, com.bromax.exofall.entity.mob.pet.Pet,
        com.bromax.exofall.entity.mob.pet.Pets.BabySize {
    public static final byte CRUISE = 0, WINDUP = 1, DIVE = 2;
    private static final DataParameter<Byte> PHASE = EntityDataManager.createKey(Glasswing.class, DataSerializers.BYTE);

    private static final RawAnimation HOVER = RawAnimation.begin().thenLoop("misc.idle");
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("move.fly");
    private static final RawAnimation WINDUP_ANIM = RawAnimation.begin().thenPlayAndHold("attack.windup");
    private static final RawAnimation DIVE_ANIM = RawAnimation.begin().thenLoop("attack.dive");

    static final int WINDUP_TICKS = 20;
    static final int DIVE_TICKS = 24;
    static final double DIVE_SPEED = 0.95;

    private final AnimationFactory cache = GeoEntity.createInstanceCache(this);
    private boolean staggered;

    public Glasswing(World level) {
        super(level);
        this.moveHelper = new net.minecraft.entity.ai.EntityFlyHelper(this);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Bug.createMobAttributes().add(Attributes.MAX_HEALTH, 50).add(Attributes.ATTACK_DAMAGE, 20)
                .add(Attributes.ARMOR, 2).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FLYING_SPEED, 0.7)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.dataManager.register(PHASE, CRUISE);
        this.dataManager.register(PET_BABY, false);
    }

    public byte phase() {
        return dataManager.get(PHASE);
    }

    void setPhase(byte p) {
        dataManager.set(PHASE, p);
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
        tasks.addTask(1, new DiveGoal());
        tasks.addTask(6, new WaterAvoidingRandomFlyingGoal(this, 1.0));
        tasks.addTask(7, new LookAtPlayerGoal(this, EntityPlayer.class, 12));
        targetTasks.addTask(1, new HurtByTargetGoal(this));
        targetTasks.addTask(2, new NearestAttackableTargetGoal<>(this, EntityPlayer.class, true));
        targetTasks.addTask(3, new NearestAttackableTargetGoal<>(this, Bloodgnat.class, 10, true, false, null));
        targetTasks.addTask(3, new NearestAttackableTargetGoal<>(this, Mudgrub.class, 20, true, false, null));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && phase() == WINDUP) staggered = true;
        return hurt;
    }

    @Override
    public boolean isNoGravity() {
        return !isDeadOrDying();   // always flying; /summon NBT would otherwise reset it
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void updateFallState(double y, boolean onGround, IBlockState state, BlockPos pos) {}

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_PARROT_FLY; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.ENTITY_SILVERFISH_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_SILVERFISH_DEATH; }

    @Override
    public int getAmbientSoundInterval() {
        return 120;
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 3, state -> { switch (phase()) {
            case WINDUP: return state.setAndContinue(WINDUP_ANIM);
            case DIVE: return state.setAndContinue(DIVE_ANIM);
            default: return state.setAndContinue(state.isMoving() ? FLY : HOVER);
        } }));
    }

    @Override
    public AnimationFactory getAnimatableInstanceCache() {
        return cache;
    }

    /** Approach -> wind-up (tell) -> straight dive -> climb away -> repeat. */
    class DiveGoal extends Goal {
        private static final int APPROACH = 0, HOLD = 1, STRIKE = 2, RECOVER = 3;
        private int step;
        private int timer;
        private Vec3d hover;
        private Vec3d dir = Vec3d.ZERO;
        private Vec3d retreat;
        private float angleOffset;
        private Vec3d bearing;

        DiveGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase t = getTarget();
            return t != null && E.isAlive(t) && canAttack(t);
        }

        @Override
        public boolean canContinueToUse() {
            EntityLivingBase t = getTarget();
            return t != null && E.isAlive(t) && canAttack(t) && distanceToSqr(t) < 32 * 32;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            step = APPROACH;
            timer = 0;
            hover = null;
            bearing = null;
            angleOffset = 0;
            getNavigation().stop();
        }

        @Override
        public void stop() {
            setPhase(CRUISE);
            staggered = false;
        }

        @Override
        public void tick() {
            EntityLivingBase t = getTarget();
            if (t == null) return;
            switch (step) {
                case APPROACH: {
                    if (hover == null || timer % 10 == 0) hover = pickHover(t);
                    getMoveControl().setWantedPosition(hover.x, hover.y, hover.z, 1.0);
                    getLookControl().setLookAt(t, 30, 30);
                    timer++;
                    if (distanceToSqr(hover) < 2.25 && hasLineOfSight(t)) {
                        step = HOLD;
                        timer = WINDUP_TICKS;
                        staggered = false;
                        setPhase(WINDUP);
                        playSound(SoundEvents.ENTITY_BAT_TAKEOFF, 1.2f, 1.7f);
                    } else if (timer > 160) {
                        angleOffset += 70;   // stuck: try another side
                        bearing = null;
                        timer = 0;
                    }
                } break;
                case HOLD: {
                    setDeltaMovement(getDeltaMovement().scale(0.5));
                    getLookControl().setLookAt(t, 60, 60);
                    faceTowards(E.position(t).addVector(0, E.getBbHeight(t) * 0.5, 0).subtract(position()));
                    if (staggered) {
                        recover(new Vec3d(0, -1, 0));
                    } else if (--timer <= 0) {
                        dir = E.position(t).addVector(0, E.getBbHeight(t) * 0.5, 0).subtract(position().addVector(0, getBbHeight() * 0.5, 0)).normalize();
                        step = STRIKE;
                        timer = DIVE_TICKS;
                        setPhase(DIVE);
                    }
                } break;
                case STRIKE: {
                    setDeltaMovement(dir.scale(DIVE_SPEED));
                    faceTowards(dir);
                    if (getBoundingBox().grow(0.35).intersects(E.getBoundingBox(t))) {
                        doHurtTarget(t);
                        recover(dir);
                    } else if (collidedHorizontally || collidedVertically || --timer <= 0) {
                        recover(dir);
                    }
                } break;
                case RECOVER: {
                    getMoveControl().setWantedPosition(retreat.x, retreat.y, retreat.z, 1.0);
                    if (--timer <= 0) {
                        step = APPROACH;
                        timer = 0;
                        hover = null;
                        bearing = null;
                        angleOffset += 40 + random.nextInt(60);
                    }
                } break;
                default: {} break;
            }
        }

        private void recover(Vec3d from) {
            step = RECOVER;
            timer = 30;
            setPhase(CRUISE);
            retreat = position().addVector(from.x * 4, 4, from.z * 4);
        }

        private void faceTowards(Vec3d d) {
            float yaw = (float) (MathHelper.atan2(d.z, d.x) * (float) (180.0 / Math.PI)) - 90f;
            setYRot(yaw);
            renderYawOffset = yaw;
            rotationYawHead = yaw;
            double h = Math.sqrt(d.x * d.x + d.z * d.z);
            setXRot((float) -(MathHelper.atan2(d.y, h) * (float) (180.0 / Math.PI)));
        }

        /**
         * A point ~6 blocks out and ~4 up from the target that we fit into. The side is fixed once per
         * approach (our side of the target, turned by angleOffset) so the point only follows the target.
         */
        private Vec3d pickHover(EntityLivingBase t) {
            if (bearing == null) {
                Vec3d away = V.multiply(position().subtract(E.position(t)), 1, 0, 1);
                if (away.lengthSquared() < 0.01) away = new Vec3d(1, 0, 0);
                bearing = away.normalize().rotateYaw(angleOffset * (float) (Math.PI / 180.0));
            }
            Vec3d away = bearing;
            for (int up = 4; up >= 1; up--) {
                Vec3d p = E.position(t).addVector(away.x * 6, up, away.z * 6);
                if (level().getCollisionBoxes(Glasswing.this, getBoundingBox().offset(p.subtract(position()))).isEmpty()) return p;
            }
            return E.position(t).addVector(away.x * 4, 2, away.z * 4);
        }
    }
    // ---- pets (only the PetPair species use this; see pet.Pets)
    private static final DataParameter<Boolean> PET_BABY =
            EntityDataManager.createKey(Glasswing.class, DataSerializers.BOOLEAN);
    private final com.bromax.exofall.entity.mob.pet.PetState petState = new com.bromax.exofall.entity.mob.pet.PetState();

    @Override
    public com.bromax.exofall.entity.mob.pet.PetState petState() {
        return petState;
    }

    private boolean isPetSpecies() {
        return true;
    }

    @Override
    public boolean isBaby() {
        return dataManager.get(PET_BABY);
    }

    @Override
    public void setBabySize(boolean baby) {
        dataManager.set(PET_BABY, baby);
    }

    @Override
    public void onSyncedDataUpdated(DataParameter<?> key) {
        if (PET_BABY.equals(key)) refreshDimensions();
        super.onSyncedDataUpdated(key);
    }

    @Override
    public InteractionResult mobInteract(EntityPlayer player, EnumHand hand) {
        InteractionResult r = com.bromax.exofall.entity.mob.pet.Pets.interact(this, this, player, hand, isBaby());
        return r != InteractionResult.PASS ? r : super.mobInteract(player, hand);
    }

    @Override
    public void setTarget(@Nullable EntityLivingBase target) {
        super.setTarget(com.bromax.exofall.entity.mob.pet.Pets.refuses(this, target) ? null : target);
    }

    @Override
    public void tick() {
        super.tick();
        if (!world.isRemote && isPetSpecies()) {
            com.bromax.exofall.entity.mob.pet.Pets.tick(this, this, l -> (EntityLiving) getType().create(l), this::setBabySize);
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !petState.tamed && super.removeWhenFarAway(distance);
    }


    @Override
    public boolean shouldDespawnInPeaceful() {
        return !petState.tamed;
    }

    /** A tamed Glasswing doesn't count as a monster nearby when its owner goes to bed. */
    public boolean isPreventingPlayerRest(EntityPlayer player) {
        return !petState.tamed;
    }

    @Override
    public void addAdditionalSaveData(NBTTagCompound tag) {
        super.addAdditionalSaveData(tag);
        petState.save(tag);
    }

    @Override
    public void readAdditionalSaveData(NBTTagCompound tag) {
        super.readAdditionalSaveData(tag);
        petState.load(tag);
        setBabySize(petState.age < 0);
    }
}
