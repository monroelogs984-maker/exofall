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
import com.bromax.exofall.entity.mob.HiveMob;



/**
 * Hive guard. Slow and heavy, holds corridors behind a tall wax shield and shoves you back with
 * every bash (big knockback, little damage). Hits on the shield (from the front) do 15% damage but
 * wear it down by the damage dealt, doubled for heavy hits of 12+: the Royal Grandhammer breaks
 * it in one blow, a netherite sword in about three. Once broken it fights bare for 30 s while it
 * reseals the comb. Hurting it alarms the hive.
 */
public class Honeyguard extends Bug implements IMob, HiveMob {
    private static final DataParameter<Float> SHIELD = EntityDataManager.createKey(Honeyguard.class, DataSerializers.FLOAT);
    private static final RawAnimation BLOCK = RawAnimation.begin().thenPlay("misc.block");
    private static final BugSounds SOUNDS = new BugSounds(SoundEvents.ENTITY_PARROT_FLY, SoundEvents.ENTITY_PARROT_HURT, SoundEvents.ENTITY_PARROT_DEATH, SoundEvents.ENTITY_SPIDER_STEP, 0.5f, 0.6f);

    public static final float SHIELD_MAX = 60, HEAVY = 28;
    static final float FRONT_TAKEN = 0.15f;
    static final double FRONT_CONE = 0.35;
    static final int RESEAL = 600;

    private int reseal;

    public Honeyguard(World level) {
        super(level);
        this.xpReward = 14;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attrs(100, 16, 10, 0.18).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.ATTACK_KNOCKBACK, 2.5);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.dataManager.register(SHIELD, SHIELD_MAX);
    }

    public boolean hasShield() {
        return dataManager.get(SHIELD) > 0;
    }

    @Override
    protected BugSounds sounds() {
        return SOUNDS;
    }

    public int getHeadRotSpeed() {
        return 5;
    }

    @Override
    protected void registerGoals() {
        tasks.addTask(0, new FloatGoal(this));
        tasks.addTask(2, new MeleeAttackGoal(this, 1.0, true));
        tasks.addTask(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        tasks.addTask(6, new LookAtPlayerGoal(this, EntityPlayer.class, 10));
        tasks.addTask(7, new RandomLookAroundGoal(this));
        targetTasks.addTask(1, new HurtByTargetGoal(this));
        targetTasks.addTask(2, new NearestAttackableTargetGoal<>(this, EntityPlayer.class, true));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Vec3d from = source.getDamageLocation();
        if (hasShield() && from != null && !world.isRemote && !source.isUnblockable() && !source.isUnblockable()) {
            Vec3d facing = V.directionFromRotation(0, renderYawOffset);
            Vec3d to = V.multiply(from.subtract(position()), 1, 0, 1);
            if (to.lengthSquared() > 1.0E-4 && facing.dotProduct(to.normalize()) > FRONT_CONE) {
                float left = dataManager.get(SHIELD) - amount * (amount >= HEAVY ? 2 : 1);
                amount *= FRONT_TAKEN;
                if (left <= 0) {
                    shatter();
                } else {
                    dataManager.set(SHIELD, left);
                    playSound(SoundEvents.ITEM_SHIELD_BLOCK, 1.0f, 0.6f + random.nextFloat() * 0.2f);
                    playSound(SoundEvents.BLOCK_SLIME_HIT, 1.0f, 0.8f);
                    triggerAnim("action", "block");
                }
            }
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt) HiveMob.alarm(this, source);
        return hurt;
    }

    private void shatter() {
        dataManager.set(SHIELD, 0f);
        reseal = RESEAL;
        playSound(SoundEvents.ITEM_SHIELD_BREAK, 1.2f, 0.7f);
        playSound(SoundEvents.BLOCK_SLIME_BREAK, 1.4f, 0.6f);
        if (level() instanceof World) {
            Vec3d f = V.directionFromRotation(0, renderYawOffset).scale(0.9);
            E.sendParticles(((World) (level())), Particle.block(Palette.HONEYCOMB_BLOCK),
                    getX() + f.x, getY() + 1.0, getZ() + f.z, 40, 0.5, 0.6, 0.5, 0.15);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!hasShield() && --reseal <= 0) {
            dataManager.set(SHIELD, SHIELD_MAX);
            playSound(SoundEvents.BLOCK_SLIME_PLACE, 1.2f, 0.7f);
        }
    }

    @Override
    protected void addTriggers(AnimationController<Bug> action) {
        action.triggerableAnim("block", BLOCK);
    }

    @Override
    public void addAdditionalSaveData(NBTTagCompound tag) {
        super.addAdditionalSaveData(tag);
        tag.setFloat("Shield", dataManager.get(SHIELD));
        tag.setInteger("Reseal", reseal);
    }

    @Override
    public void readAdditionalSaveData(NBTTagCompound tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasKey("Shield")) dataManager.set(SHIELD, tag.getFloat("Shield"));
        reseal = tag.getInteger("Reseal");
    }
}
