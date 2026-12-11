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
 * Hive scavenger. Eats food lying on the ground (one item a second; never gear), and only goes for
 * players who are already below half health. Otherwise it minds its own business.
 */
public class Waxmite extends Bug implements IMob, HiveMob {
    private static final BugSounds SOUNDS = BugSounds.of(SoundEvents.ENTITY_SILVERFISH_AMBIENT, SoundEvents.ENTITY_SILVERFISH_HURT,
            SoundEvents.ENTITY_SILVERFISH_DEATH, SoundEvents.ENTITY_SILVERFISH_STEP, 1.2f);

    public Waxmite(World level) {
        super(level);
        this.xpReward = 3;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attrs(16, 7, 2, 0.3);
    }

    @Override
    protected BugSounds sounds() {
        return SOUNDS;
    }

    @Override
    protected void registerGoals() {
        tasks.addTask(0, new FloatGoal(this));
        tasks.addTask(2, new MeleeAttackGoal(this, 1.2, true));
        tasks.addTask(3, new ScavengeGoal());
        tasks.addTask(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        tasks.addTask(6, new LookAtPlayerGoal(this, EntityPlayer.class, 6));
        targetTasks.addTask(1, new HurtByTargetGoal(this));
        targetTasks.addTask(2, new NearestAttackableTargetGoal<>(this, EntityPlayer.class, 10, true, false,
                p -> p.getHealth() < p.getMaxHealth() * 0.5f));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt) HiveMob.alarm(this, source);
        return hurt;
    }

    class ScavengeGoal extends Goal {
        @Nullable private EntityItem food;
        private int chew, searchDelay;

        ScavengeGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (getTarget() != null || --searchDelay > 0) return false;   // polled every other tick
            searchDelay = 10;
            food = E.getEntitiesOfClass(level(), EntityItem.class, getBoundingBox().grow(12),
                            i -> E.isAlive(i) && i.getItem().getItem() instanceof net.minecraft.item.ItemFood)
                    .stream().min(Comparator.comparingDouble(Waxmite.this::distanceToSqr)).orElse(null);
            return food != null;
        }

        @Override
        public boolean canContinueToUse() {
            return food != null && E.isAlive(food) && getTarget() == null;
        }

        @Override
        public void tick() {
            if (food == null) return;
            if (distanceToSqr(food) > 2.0) {
                if (chew++ % 5 == 0) getNavigation().moveTo(food, 1.1);
                return;
            }
            getNavigation().stop();
            getLookControl().setLookAt(food);
            if (++chew % 10 == 0) {
                food.getItem().shrink(1);
                if (food.getItem().isEmpty()) E.discard(food);
                heal(2);
                playSound(SoundEvents.ENTITY_GENERIC_EAT, 0.6f, 1.4f);
                triggerAnim("action", "attack");
            }
        }
    }
}
