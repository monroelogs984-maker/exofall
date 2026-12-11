package com.bromax.exofall.entity.mob.rainforest;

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
 * Leafcutter ant. March in columns carrying leaves: each ant follows the nearest one ranked ahead of
 * it, the head of the column wanders to far points. Neutral, unless you stand in their way: an ant
 * that is blocked by a player chitters (tell) and after 2 s the whole column turns on them.
 */
public class Leafcutter extends Bug {
    private static final BugSounds SOUNDS = BugSounds.of(null, SoundEvents.ENTITY_SILVERFISH_HURT, SoundEvents.ENTITY_SILVERFISH_DEATH,
            SoundEvents.ENTITY_SILVERFISH_STEP, 1.1f);
    static final int BLOCKED_TELL = 20, BLOCKED_ANGER = 40;

    private int rank;
    private int blocked;

    public Leafcutter(World level) {
        super(level);
        this.rank = random.nextInt(1_000_000);
        this.xpReward = 3;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attrs(18, 8, 4, 0.3);
    }

    @Override
    protected BugSounds sounds() {
        return SOUNDS;
    }

    @Override
    protected void registerGoals() {
        tasks.addTask(0, new FloatGoal(this));
        tasks.addTask(1, new MeleeAttackGoal(this, 1.2, true));
        tasks.addTask(3, new ColumnGoal());
        tasks.addTask(6, new LookAtPlayerGoal(this, EntityPlayer.class, 6));
        targetTasks.addTask(1, new HurtByTargetGoal(this).setAlertOthers());
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (getTarget() != null || !getNavigation().isInProgress()) {
            blocked = Math.max(0, blocked - 1);
            return;
        }
        Vec3d ahead = position().add(V.directionFromRotation(0, getYRot()).scale(0.9));
        EntityPlayer p = E.getNearestPlayer(level(), ahead.x, ahead.y, ahead.z, 1.0, EntitySelectors.CAN_AI_TARGET);
        if (p == null) {
            blocked = Math.max(0, blocked - 2);
            return;
        }
        blocked++;
        if (blocked == BLOCKED_TELL) playSound(SoundEvents.ENTITY_SILVERFISH_AMBIENT, 1.2f, 1.6f);
        if (blocked >= BLOCKED_ANGER) {
            blocked = 0;
            for (Leafcutter ant : E.getEntitiesOfClass(level(), Leafcutter.class, getBoundingBox().grow(16), a -> a.getTarget() == null)) {
                ant.setTarget(p);
            }
        }
    }

    @Override
    public void addAdditionalSaveData(NBTTagCompound tag) {
        super.addAdditionalSaveData(tag);
        tag.setInteger("Rank", rank);
    }

    @Override
    public void readAdditionalSaveData(NBTTagCompound tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasKey("Rank")) rank = tag.getInteger("Rank");
    }

    class ColumnGoal extends Goal {
        @Nullable private Vec3d dest;
        private int delay;

        ColumnGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return getTarget() == null;
        }

        @Override
        public void tick() {
            if (--delay > 0) return;   // ticked every other tick
            delay = 5;
            Leafcutter leader = E.getEntitiesOfClass(level(), Leafcutter.class, getBoundingBox().grow(12), a -> a != Leafcutter.this && a.rank < rank)
                    .stream().max(Comparator.comparingInt(a -> a.rank)).orElse(null);
            if (leader != null) {
                Vec3d behind = leader.position().subtract(V.directionFromRotation(0, leader.getYRot()).scale(1.6));
                if (distanceToSqr(behind) > 2.25) getNavigation().moveTo(behind.x, behind.y, behind.z, 1.1);
                else getNavigation().stop();
                return;
            }
            if (dest == null || distanceToSqr(dest) < 4 || getNavigation().isDone()) {
                dest = net.minecraft.entity.ai.RandomPositionGenerator.findRandomTarget(Leafcutter.this, 24, 4);
                if (dest != null) getNavigation().moveTo(dest.x, dest.y, dest.z, 0.9);
            }
        }
    }
}
