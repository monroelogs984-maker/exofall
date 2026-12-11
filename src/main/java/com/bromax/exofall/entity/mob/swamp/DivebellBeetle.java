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
 * Swamp meteor diving beetle. Neutral: swims the pools rowing with its oar legs, carrying an air
 * bubble; bites back hard if attacked and calls nearby divebells. Drops bubble sacs.
 */
public class DivebellBeetle extends Bug {
    private static final RawAnimation SWIM = RawAnimation.begin().thenLoop("move.swim");
    private static final BugSounds SOUNDS = BugSounds.of(SoundEvents.ENTITY_COW_STEP, SoundEvents.ENTITY_SILVERFISH_HURT,
            SoundEvents.ENTITY_SILVERFISH_DEATH, SoundEvents.ENTITY_COW_STEP, 0.7f);

    public DivebellBeetle(World level) {
        super(level);
        useAmphibiousMovement(85, 0.1F);
        this.xpReward = 5;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attrs(50, 14, 6, 1.0);
    }

    @Override
    public boolean getCanSpawnHere() {
        BlockPos p = new BlockPos(posX, getEntityBoundingBox().minY, posZ);
        return world.getBlockState(p).getMaterial() == net.minecraft.block.material.Material.WATER
                && !(world.getBiome(p) instanceof com.bromax.exofall.registry.ModBiomes.MeteorBiome && world.canSeeSky(p));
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
        tasks.addTask(1, new MeleeAttackGoal(this, 1.2, true));
        tasks.addTask(3, new RandomSwimmingGoal(this, 1.0, 40));
        tasks.addTask(4, new RandomStrollGoal(this, 0.8));
        tasks.addTask(6, new LookAtPlayerGoal(this, EntityPlayer.class, 6));
        targetTasks.addTask(1, new HurtByTargetGoal(this).setAlertOthers());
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
    protected RawAnimation baseAnimation(AnimationState<? extends Bug> state) {
        return isInWater() ? SWIM : super.baseAnimation(state);
    }
}
