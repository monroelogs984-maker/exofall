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



/**
 * Armoured desert beetle. Its front shield blocks 80% of damage from anything in front of it
 * (a clang tells you), but it turns slowly: get around to its side or back.
 */
public class Shieldback extends Bug implements IMob {
    private static final RawAnimation BLOCK = RawAnimation.begin().thenPlay("misc.block");
    private static final BugSounds SOUNDS = BugSounds.of(null, SoundEvents.ENTITY_IRONGOLEM_HURT, SoundEvents.ENTITY_SILVERFISH_DEATH, SoundEvents.ENTITY_SPIDER_STEP, 0.5f);

    static final float FRONT_TAKEN = 0.2f;
    static final double FRONT_CONE = 0.5;   // cos 60 degrees

    public Shieldback(World level) {
        super(level);
        this.xpReward = 12;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attrs(100, 20, 8, 0.2).add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
    }

    @Override
    protected BugSounds sounds() {
        return SOUNDS;
    }

    @Override
    protected void registerGoals() {
        tasks.addTask(0, new FloatGoal(this));
        tasks.addTask(2, new MeleeAttackGoal(this, 1.0, true));
        tasks.addTask(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        tasks.addTask(6, new LookAtPlayerGoal(this, EntityPlayer.class, 8));
        targetTasks.addTask(1, new HurtByTargetGoal(this));
        targetTasks.addTask(2, new NearestAttackableTargetGoal<>(this, EntityPlayer.class, true));
    }

    @Override
    public int getHorizontalFaceSpeed() {
        return 20;
    }

    public int getHeadRotSpeed() {
        return 4;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Vec3d from = source.getDamageLocation();
        if (from != null && !source.isUnblockable() && !source.isUnblockable()) {
            Vec3d facing = V.directionFromRotation(0, renderYawOffset);
            Vec3d to = V.multiply(from.subtract(position()), 1, 0, 1);
            if (to.lengthSquared() > 1.0E-4 && facing.dotProduct(to.normalize()) > FRONT_CONE) {
                amount *= FRONT_TAKEN;
                playSound(SoundEvents.ITEM_SHIELD_BLOCK, 1.0f, 0.7f + random.nextFloat() * 0.2f);
                triggerAnim("action", "block");
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void addTriggers(AnimationController<Bug> action) {
        action.triggerableAnim("block", BLOCK);
    }
}
