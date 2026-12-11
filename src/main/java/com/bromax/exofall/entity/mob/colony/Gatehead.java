package com.bromax.exofall.entity.mob.colony;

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
 * Colony soldier with a head like a gate: hits from the front do 20% damage. From 5-11 blocks it lowers its head for
 * 1 s and charges in a straight line. Sidestep it: if it runs into a wall it is stunned for 3 s, shield down.
 */
public class Gatehead extends Bug implements IMob {
    private static final DataParameter<Integer> PHASE = EntityDataManager.createKey(Gatehead.class, DataSerializers.VARINT);
    private static final int WALK_PHASE = 0, LOWER = 1, CHARGE = 2, STUNNED = 3;
    private static final RawAnimation LOWERED = RawAnimation.begin().thenPlayAndHold("attack.windup");
    private static final RawAnimation DAZED = RawAnimation.begin().thenLoop("misc.stunned");
    private static final RawAnimation BLOCK = RawAnimation.begin().thenPlay("misc.block");
    private static final BugSounds SOUNDS = BugSounds.of(null, SoundEvents.ENTITY_IRONGOLEM_HURT, SoundEvents.ENTITY_SILVERFISH_DEATH, SoundEvents.ENTITY_SPIDER_STEP, 0.55f);

    static final float FRONT_TAKEN = 0.2f, CHARGE_DAMAGE = 26;
    static final double FRONT_CONE = 0.5;

    private int timer, cooldown = 40;
    private Vec3d run = Vec3d.ZERO;
    private boolean struck;

    public Gatehead(World level) {
        super(level);
        this.xpReward = 14;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attrs(95, 16, 10, 0.22).add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.FOLLOW_RANGE, 40);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.dataManager.register(PHASE, WALK_PHASE);
    }

    @Override
    protected BugSounds sounds() {
        return SOUNDS;
    }

    @Override
    protected void registerGoals() {
        tasks.addTask(0, new FloatGoal(this));
        tasks.addTask(2, new MeleeAttackGoal(this, 1.1, true) {
            @Override public boolean canUse() { return dataManager.get(PHASE) == WALK_PHASE && super.canUse(); }
            @Override public boolean canContinueToUse() { return dataManager.get(PHASE) == WALK_PHASE && super.canContinueToUse(); }
        });
        tasks.addTask(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        tasks.addTask(6, new LookAtPlayerGoal(this, EntityPlayer.class, 8));
        AntGoals.targets(this, targetTasks);
    }

    public int getHeadRotSpeed() {
        return 4;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof World)) return;
        if (cooldown > 0) cooldown--;
        EntityLivingBase t = getTarget();
        switch (dataManager.get(PHASE)) {
            case WALK_PHASE: {
                if (isTamedPet() || cooldown > 0 || t == null || !onGround()) return;
                double d = distanceTo(t);
                if (d >= 5 && d <= 11 && hasLineOfSight(t)) {
                    dataManager.set(PHASE, LOWER);
                    timer = 0;
                    playSound(SoundEvents.ENTITY_IRONGOLEM_ATTACK, 1.0f, 1.4f);
                }
            } break;
            case LOWER: {
                getNavigation().stop();
                if (t != null && timer < 14) {
                    run = V.multiply(E.position(t).subtract(position()), 1, 0, 1).normalize();
                    face(run);
                }
                if (timer % 4 == 0) E.sendParticles(((World) (level())), EnumParticleTypes.EXPLOSION_NORMAL, getX(), getY() + 0.1, getZ(), 3, 0.5, 0, 0.5, 0.02);
                if (++timer >= 20) {
                    dataManager.set(PHASE, CHARGE);
                    timer = 0;
                    struck = false;
                }
            } break;
            case CHARGE: {
                getNavigation().stop();
                face(run);
                setDeltaMovement(run.x * 0.62, getDeltaMovement().y, run.z * 0.62);
                if (!struck && t != null && getBoundingBox().grow(0.4).intersects(E.getBoundingBox(t))) {
                    struck = true;
                    if (E.hurt(t, ExoDamage.mobAttack(this), CHARGE_DAMAGE)) {
                        E.push(t, run.x * 1.4, 0.45, run.z * 1.4);
                        t.velocityChanged = true;
                    }
                }
                if (collidedHorizontally && timer > 2 && !struck) {
                    dataManager.set(PHASE, STUNNED);
                    timer = 0;
                    playSound(SoundEvents.BLOCK_ANVIL_LAND, 0.8f, 0.6f);
                    E.sendParticles(((World) (level())), EnumParticleTypes.CRIT, getX(), getY() + 1.4, getZ(), 20, 0.5, 0.2, 0.5, 0.1);
                } else if (++timer >= 24 || collidedHorizontally) {
                    calm();
                }
            } break;
            case STUNNED: {
                getNavigation().stop();
                setDeltaMovement(0, getDeltaMovement().y, 0);
                if (timer % 8 == 0) E.sendParticles(((World) (level())), EnumParticleTypes.CRIT, getX(), getY() + 1.5, getZ(), 3, 0.4, 0.1, 0.4, 0);
                if (++timer >= 60) calm();
            } break;
            default: calm(); break;
        }
    }

    private void calm() {
        dataManager.set(PHASE, WALK_PHASE);
        cooldown = 100;
        timer = 0;
    }

    private void face(Vec3d dir) {
        float yaw = (float) (MathHelper.atan2(dir.z, dir.x) * (float) (180.0 / Math.PI)) - 90f;
        setYRot(yaw);
        renderYawOffset = yaw;
        rotationYawHead = yaw;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Vec3d from = source.getDamageLocation();
        if (from != null && dataManager.get(PHASE) != STUNNED && !source.isUnblockable() && !source.isUnblockable()) {
            Vec3d facing = V.directionFromRotation(0, renderYawOffset);
            Vec3d to = V.multiply(from.subtract(position()), 1, 0, 1);
            if (to.lengthSquared() > 1.0E-4 && facing.dotProduct(to.normalize()) > FRONT_CONE) {
                amount *= FRONT_TAKEN;
                playSound(SoundEvents.ITEM_SHIELD_BLOCK, 1.0f, 0.5f + random.nextFloat() * 0.2f);
                triggerAnim("action", "block");
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void addTriggers(AnimationController<Bug> action) {
        action.triggerableAnim("block", BLOCK);
    }

    @Override
    protected RawAnimation baseAnimation(AnimationState<? extends Bug> state) {
        switch (dataManager.get(PHASE)) {
            case LOWER: case CHARGE: return LOWERED;
            case STUNNED: return DAZED;
            default: return super.baseAnimation(state);
        }
    }
}
