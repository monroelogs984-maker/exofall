package com.bromax.exofall.entity.mob;

import com.bromax.exofall.port.*;
import com.bromax.exofall.entity.mob.pet.Pet;
import com.bromax.exofall.entity.mob.pet.PetPair;
import com.bromax.exofall.entity.mob.pet.PetState;
import com.bromax.exofall.entity.mob.pet.Pets;
import com.bromax.exofall.port.AttributeSupplier;
import com.bromax.exofall.port.Attributes;
import com.bromax.exofall.port.EntityType;
import com.bromax.exofall.port.InteractionResult;
import com.bromax.exofall.port.ai.LookControl;
import com.bromax.exofall.port.ai.MoveControl;
import com.bromax.exofall.port.ai.Navigation;
import com.bromax.exofall.port.anim.AnimationController;
import com.bromax.exofall.port.anim.AnimationState;
import com.bromax.exofall.port.anim.ControllerRegistrar;
import com.bromax.exofall.port.anim.GeoEntity;
import com.bromax.exofall.port.anim.PlayState;
import com.bromax.exofall.port.anim.RawAnimation;
import com.bromax.exofall.registry.ModBiomes;
import com.bromax.exofall.registry.ModEntities;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.ai.attributes.IAttribute;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import software.bernie.geckolib3.core.manager.AnimationFactory;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Base of every Exofall creature. On 1.12.2 it also bridges vanilla's names to the 1.20.1 ones the mob code was
 * written against: vanilla calls {@code attackEntityFrom}, which calls {@link #hurt}, whose default calls vanilla's
 * {@code attackEntityFrom}; and so on for ticking, goals, saving, interaction, sounds and attributes.
 */
public abstract class Bug extends EntityCreature implements GeoEntity, Pet, Pets.BabySize {
    public static final RawAnimation IDLE = RawAnimation.begin().thenLoop("misc.idle");
    public static final RawAnimation WALK = RawAnimation.begin().thenLoop("move.walk");
    public static final RawAnimation FLY = RawAnimation.begin().thenLoop("move.fly");
    public static final RawAnimation STRIKE = RawAnimation.begin().thenPlay("attack.strike");

    /** createAttributes() results, by class (MobSetup fills it). */
    public static final Map<Class<?>, AttributeSupplier.Builder> ATTRIBUTES = new HashMap<>();

    private static final DataParameter<Boolean> PET_BABY = EntityDataManager.createKey(Bug.class, DataSerializers.BOOLEAN);

    private final AnimationFactory cache = GeoEntity.createInstanceCache(this);
    private final PetState petState = new PetState();
    /** 1.20 name for {@link #rand}. */
    protected final Random random;
    /** 1.20 name for {@link #experienceValue}; copied over at the end of construction (see {@link #onUpdate}). */
    protected int xpReward;
    private final ModEntities.Info info;

    protected Bug(World level) {
        super(level);
        this.random = rand;
        this.info = ModEntities.of(getClass());
        if (info != null) {
            setSize(info.width, info.height);
            if (info.fireImmune) this.isImmuneToFire = true;
        }
    }

    // ------------------------------------------------------------------ attributes

    /** Mob attributes with the usual bug stats. */
    public static AttributeSupplier.Builder attrs(double health, double damage, double armor, double speed) {
        return createMobAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.ATTACK_DAMAGE, damage)
                .add(Attributes.ARMOR, armor).add(Attributes.MOVEMENT_SPEED, speed).add(Attributes.FOLLOW_RANGE, 24);
    }

    public static AttributeSupplier.Builder createMobAttributes() {
        return new AttributeSupplier.Builder();
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(Attributes.ATTACK_DAMAGE);
        getAttributeMap().registerAttribute(Attributes.FLYING_SPEED);
        getAttributeMap().registerAttribute(Attributes.ATTACK_KNOCKBACK);
        AttributeSupplier.Builder b = ATTRIBUTES.get(getClass());
        if (b != null) b.applyTo(this);
    }

    @Nullable
    public IAttributeInstance getAttribute(IAttribute a) {
        return getEntityAttribute(a);
    }

    public double getAttributeValue(IAttribute a) {
        IAttributeInstance i = getEntityAttribute(a);
        return i == null ? 0 : i.getAttributeValue();
    }

    public double getAttributeBaseValue(IAttribute a) {
        IAttributeInstance i = getEntityAttribute(a);
        return i == null ? 0 : i.getBaseValue();
    }

    // ------------------------------------------------------------------ 1.20 names: lifecycle

    @Override
    public final void onUpdate() {
        tick();
    }

    public void tick() {
        if (xpReward != 0 && experienceValue == 0) experienceValue = xpReward;
        if (waterNav != null) swapNavigation();
        super.onUpdate();
        if (!world.isRemote && shouldDespawnInPeaceful() && world.getDifficulty() == EnumDifficulty.PEACEFUL) setDead();
        if (!world.isRemote && isPetSpecies()) {
            Pets.tick(this, this, l -> (EntityLiving) EntityList.newEntity(getClass(), l), this::setBabySize);
        }
    }

    /** Drops: assets/exofall/loot_tables/entities/&lt;id&gt;.json (a missing table drops nothing). */
    @Override
    @Nullable
    protected net.minecraft.util.ResourceLocation getLootTable() {
        return new net.minecraft.util.ResourceLocation(com.bromax.exofall.Exofall.MOD_ID, "entities/" + info.id);
    }

    // ------------------------------------------------------------------ amphibious movement (1.20 AmphibiousPathNavigation)

    @Nullable private net.minecraft.pathfinding.PathNavigate landNav, waterNav;

    /** Call from the constructor: a swimmer navigator stands in for the ground one while in water. */
    protected void useAmphibiousMovement(int maxTurn, float inWaterSpeed) {
        landNav = navigator;
        waterNav = new net.minecraft.pathfinding.PathNavigateSwimmer(this, world);
        moveHelper = new com.bromax.exofall.port.ai.SwimMoveHelper(this, maxTurn, inWaterSpeed);
        setPathPriority(net.minecraft.pathfinding.PathNodeType.WATER, 0.0F);
    }

    private void swapNavigation() {
        net.minecraft.pathfinding.PathNavigate want = isInWater() ? waterNav : landNav;
        if (navigator != want) {
            navigator.clearPath();
            navigator = want;
        }
    }

    /** In water (amphibious mobs): swim in the facing direction with drag, no gravity. */
    @Override
    public void travel(float strafe, float vertical, float forward) {
        travel(new Vec3d(strafe, vertical, forward));
    }

    public void travel(Vec3d input) {
        if (waterNav != null && isServerWorld() && isInWater()) {
            moveRelative((float) input.x, (float) input.y, (float) input.z, getAIMoveSpeed());
            move(net.minecraft.entity.MoverType.SELF, motionX, motionY, motionZ);
            motionX *= 0.9;
            motionY *= 0.9;
            motionZ *= 0.9;
        } else {
            super.travel((float) input.x, (float) input.y, (float) input.z);
        }
    }

    @Override
    public final void onLivingUpdate() {
        aiStep();
    }

    public void aiStep() {
        super.onLivingUpdate();
    }

    @Override
    protected final void updateAITasks() {
        customServerAiStep();
    }

    protected void customServerAiStep() {
        super.updateAITasks();
    }

    @Override
    protected final void initEntityAI() {
        registerGoals();
    }

    protected void registerGoals() {}

    @Override
    protected final void entityInit() {
        defineSynchedData();
    }

    protected void defineSynchedData() {
        super.entityInit();
        dataManager.register(PET_BABY, false);
    }

    @Override
    public final void writeEntityToNBT(NBTTagCompound tag) {
        addAdditionalSaveData(tag);
    }

    public void addAdditionalSaveData(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        if (isPetSpecies()) petState.save(tag);
    }

    @Override
    public final void readEntityFromNBT(NBTTagCompound tag) {
        readAdditionalSaveData(tag);
    }

    public void readAdditionalSaveData(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        if (isPetSpecies()) {
            petState.load(tag);
            setBabySize(petState.age < 0);
        }
    }

    @Override
    public final void notifyDataManagerChange(DataParameter<?> key) {
        onSyncedDataUpdated(key);
    }

    public void onSyncedDataUpdated(DataParameter<?> key) {
        if (PET_BABY.equals(key)) refreshDimensions();
        super.notifyDataManagerChange(key);
    }

    /** Re-applies the registered size (halved for babies). */
    public void refreshDimensions() {
        if (info == null) return;
        float s = isBaby() ? 0.5f : 1f;
        setSize(info.width * s, info.height * s);
    }

    @Nullable
    @Override
    public final IEntityLivingData onInitialSpawn(DifficultyInstance difficulty, @Nullable IEntityLivingData data) {
        return finalizeSpawn(difficulty, data);
    }

    @Nullable
    public IEntityLivingData finalizeSpawn(DifficultyInstance difficulty, @Nullable IEntityLivingData data) {
        return super.onInitialSpawn(difficulty, data);
    }

    // ------------------------------------------------------------------ 1.20 names: combat

    @Override
    public final boolean attackEntityFrom(DamageSource source, float amount) {
        return hurt(source, amount);
    }

    public boolean hurt(DamageSource source, float amount) {
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public final boolean attackEntityAsMob(Entity target) {
        return doHurtTarget(target);
    }

    /** Vanilla mob melee (1.12 EntityCreature has none: EntityMob's, with the knockback attribute). */
    public boolean doHurtTarget(Entity target) {
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
        float knock = (float) getAttributeValue(Attributes.ATTACK_KNOCKBACK);
        if (target instanceof EntityLivingBase) {
            damage += net.minecraft.enchantment.EnchantmentHelper.getModifierForCreature(getHeldItemMainhand(), ((EntityLivingBase) target).getCreatureAttribute());
            knock += net.minecraft.enchantment.EnchantmentHelper.getKnockbackModifier(this);
        }
        boolean hit = target.attackEntityFrom(DamageSource.causeMobDamage(this), damage);
        if (hit) {
            if (knock > 0 && target instanceof EntityLivingBase) {
                ((EntityLivingBase) target).knockBack(this, knock * 0.5F, Math.sin(rotationYaw * 0.017453292F), -Math.cos(rotationYaw * 0.017453292F));
                motionX *= 0.6D;
                motionZ *= 0.6D;
            }
            applyEnchantments(this, target);
            triggerAnim("action", "attack");
        }
        return hit;
    }

    @Override
    public final void onDeath(DamageSource cause) {
        die(cause);
    }

    public void die(DamageSource cause) {
        super.onDeath(cause);
    }

    @Override
    public final boolean isEntityInvulnerable(DamageSource source) {
        return isInvulnerableTo(source);
    }

    public boolean isInvulnerableTo(DamageSource source) {
        return super.isEntityInvulnerable(source);
    }

    @Override
    public final void fall(float distance, float multiplier) {
        causeFallDamage(distance, multiplier, DamageSource.FALL);
    }

    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        super.fall(distance, multiplier);
        return true;
    }

    @Override
    public final boolean canBePushed() {
        return isPushable();
    }

    public boolean isPushable() {
        return super.canBePushed();
    }

    @Override
    public final boolean hasNoGravity() {
        return isNoGravity();
    }

    public boolean isNoGravity() {
        return super.hasNoGravity();
    }

    @Override
    public void setAttackTarget(@Nullable EntityLivingBase target) {
        if (target != null && !canAttack(target)) target = null;
        super.setAttackTarget(Pets.refuses(this, target) ? null : target);
    }

    /** 1.20 Mob.canAttack: checked whenever a target is set. */
    public boolean canAttack(EntityLivingBase target) {
        return com.bromax.exofall.port.E.canAttack(this, target);
    }

    @Nullable
    public EntityLivingBase getTarget() {
        return getAttackTarget();
    }

    public void setTarget(@Nullable EntityLivingBase target) {
        setAttackTarget(target);
    }

    public boolean shouldDespawnInPeaceful() {
        return this instanceof IMob && !petState.tamed;
    }

    // ------------------------------------------------------------------ 1.20 names: interaction

    @Override
    public final boolean processInteract(EntityPlayer player, EnumHand hand) {
        return mobInteract(player, hand).consumesAction();
    }

    public InteractionResult mobInteract(EntityPlayer player, EnumHand hand) {
        InteractionResult r = Pets.interact(this, this, player, hand, isBaby());
        if (r != InteractionResult.PASS) return r;
        return super.processInteract(player, hand) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    // ------------------------------------------------------------------ sounds

    private static final BugSounds NO_SOUNDS = new BugSounds(null, null, null, null, 1f, 1f);

    /** Sounds: vanilla stand-ins, pitched per bug. Mobs that override the sound getters themselves can skip this. */
    protected BugSounds sounds() {
        return NO_SOUNDS;
    }

    @Nullable @Override protected SoundEvent getAmbientSound() { return sounds().ambient(); }
    @Nullable @Override protected SoundEvent getHurtSound(DamageSource s) { return sounds().hurt(); }
    @Nullable @Override protected SoundEvent getDeathSound() { return sounds().death(); }

    @Override
    protected final float getSoundPitch() {
        return getVoicePitch();
    }

    public float getVoicePitch() {
        return sounds().pitch() * (0.9f + rand.nextFloat() * 0.2f);
    }

    @Override
    protected float getSoundVolume() {
        return sounds().volume();
    }

    @Override
    public final int getTalkInterval() {
        return getAmbientSoundInterval();
    }

    public int getAmbientSoundInterval() {
        return 80;
    }

    @Override
    protected final void playStepSound(BlockPos pos, Block block) {
        playStepSound(pos, world.getBlockState(pos));
    }

    protected void playStepSound(BlockPos pos, IBlockState state) {
        if (sounds().step() != null) playSound(sounds().step(), 0.15f, sounds().pitch());
    }

    // ------------------------------------------------------------------ spawning and despawning

    @Override
    public float getEyeHeight() {
        if (info == null || info.eyeHeight < 0) return height * 0.85f;
        return isBaby() ? info.eyeHeight * 0.5f : info.eyeHeight;
    }

    /** Counts towards its 1.20 spawn category's cap (vanilla 1.12 counts by base class). */
    @Override
    public boolean isCreatureType(EnumCreatureType type, boolean forSpawnCount) {
        if (petState.tamed && forSpawnCount) return false;
        return info != null && info.category == type;
    }

    /**
     * Meteor biomes cover whole columns on 1.12.2 (biomes are 2D), so natural spawns also need to be under the
     * shell: never where the sky shows (the shell's roof, the crater).
     */
    @Override
    public boolean getCanSpawnHere() {
        BlockPos p = new BlockPos(posX, getEntityBoundingBox().minY, posZ);
        Biome b = world.getBiome(p);
        if (b instanceof ModBiomes.MeteorBiome && world.canSeeSky(p)) return false;
        if (this instanceof IMob && world.getDifficulty() == EnumDifficulty.PEACEFUL) return false;
        IBlockState under = world.getBlockState(p.down());
        return under.canEntitySpawn(this) || under.getMaterial().isLiquid() && info != null && info.category == EnumCreatureType.WATER_CREATURE;
    }

    @Override
    protected final boolean canDespawn() {
        return removeWhenFarAway(0);
    }

    public boolean removeWhenFarAway(double distance) {
        return !petState.tamed && info != null && info.category == EnumCreatureType.MONSTER;
    }

    // ------------------------------------------------------------------ animation

    /** The looping pose for the "main" controller. */
    protected RawAnimation baseAnimation(AnimationState<? extends Bug> state) {
        return state.isMoving() ? WALK : IDLE;
    }

    /** Playback speed of the "main" controller (e.g. a cocoon twitching faster as it ripens). */
    protected double animationSpeed() {
        return 1.0;
    }

    /** Add more one-shot animations to the "action" controller. */
    protected void addTriggers(AnimationController<Bug> action) {}

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(new AnimationController<Bug>(this, "main", 4, state -> state.setAndContinue(baseAnimation(state)))
                .setAnimationSpeedHandler(b -> b.animationSpeed()));
        AnimationController<Bug> action = new AnimationController<Bug>(this, "action", 0, state -> PlayState.STOP)
                .triggerableAnim("attack", STRIKE);
        addTriggers(action);
        controllers.add(action);
    }

    @Override
    public AnimationFactory getAnimatableInstanceCache() {
        return cache;
    }

    // ------------------------------------------------------------------ pets (only the PetPair species use this; see pet.Pets)

    @Override
    public PetState petState() {
        return petState;
    }

    private boolean isPetSpecies() {
        return PetPair.of(getType()) != null;
    }

    public boolean isBaby() {
        return dataManager.get(PET_BABY);
    }

    @Override
    public boolean isChild() {
        return isBaby();
    }

    @Override
    public void setBabySize(boolean baby) {
        dataManager.set(PET_BABY, baby);
    }

    // ------------------------------------------------------------------ 1.20 names: entity accessors

    public EntityType<?> getType() {
        return EntityType.of(getClass());
    }

    public World level() { return world; }
    public double getX() { return posX; }
    public double getY() { return posY; }
    public double getZ() { return posZ; }
    public double getEyeY() { return posY + getEyeHeight(); }
    public double getY(double fraction) { return posY + height * fraction; }
    public Vec3d position() { return new Vec3d(posX, posY, posZ); }
    public Vec3d getEyePosition() { return new Vec3d(posX, posY + getEyeHeight(), posZ); }
    public BlockPos blockPosition() { return new BlockPos(this); }
    public Vec3d getDeltaMovement() { return new Vec3d(motionX, motionY, motionZ); }
    public void setDeltaMovement(Vec3d v) { motionX = v.x; motionY = v.y; motionZ = v.z; velocityChanged = true; }
    public void setDeltaMovement(double x, double y, double z) { motionX = x; motionY = y; motionZ = z; velocityChanged = true; }
    public void push(double x, double y, double z) { motionX += x; motionY += y; motionZ += z; isAirBorne = true; }
    public double distanceToSqr(Entity o) { return getDistanceSq(o); }
    public double distanceToSqr(Vec3d v) { return getDistanceSq(v.x, v.y, v.z); }
    public double distanceToSqr(double x, double y, double z) { return getDistanceSq(x, y, z); }
    public float distanceTo(Entity o) { return getDistance(o); }
    public AxisAlignedBB getBoundingBox() { return getEntityBoundingBox(); }
    public float getBbWidth() { return width; }
    public float getBbHeight() { return height; }
    public boolean isAlive() { return isEntityAlive(); }
    public boolean isDeadOrDying() { return getHealth() <= 0; }
    public void discard() { setDead(); }
    public float getYRot() { return rotationYaw; }
    public void setYRot(float yaw) { rotationYaw = yaw; }
    public float getXRot() { return rotationPitch; }
    public void setXRot(float pitch) { rotationPitch = pitch; }
    public int getId() { return getEntityId(); }
    public UUID getUUID() { return getUniqueID(); }
    public boolean onGround() { return onGround; }
    public Random getRandom() { return rand; }
    public void setPos(double x, double y, double z) { setPosition(x, y, z); }
    public void moveTo(double x, double y, double z, float yaw, float pitch) { setLocationAndAngles(x, y, z, yaw, pitch); }
    public void moveTo(double x, double y, double z) { setPosition(x, y, z); }
    public boolean hasLineOfSight(Entity o) { return canEntityBeSeen(o); }
    public void teleportTo(double x, double y, double z) { setPositionAndUpdate(x, y, z); }
    public IBlockState getBlockStateOn() { return world.getBlockState(new BlockPos(posX, posY - 0.2, posZ)); }
    public void setId(int id) { setEntityId(id); }
    public void setYHeadRot(float yaw) { rotationYawHead = yaw; }
    public void setYBodyRot(float yaw) { renderYawOffset = yaw; }
    public boolean addEffect(PotionEffect e) { addPotionEffect(e); return true; }
    public boolean hasEffect(Potion p) { return isPotionActive(p); }
    public void removeEffect(Potion p) { removePotionEffect(p); }

    public Navigation getNavigation() { return new Navigation(getNavigator()); }
    public LookControl getLookControl() { return new LookControl(getLookHelper()); }
    public MoveControl getMoveControl() { return new MoveControl(getMoveHelper()); }
}
