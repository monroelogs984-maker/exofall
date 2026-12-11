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
 * Desert dung-roller. Keeps 5-16 blocks from its target; when lined up on roughly the same level it
 * rears back for 1 s (digging sound), then shoves its boulder, which rolls straight along the floor
 * and hits hard. Step out of the line. Takes 8 s to pack a new boulder, and bites weakly meanwhile.
 */
public class Roller extends Bug implements IMob {
    private static final DataParameter<Boolean> HAS_BOULDER = EntityDataManager.createKey(Roller.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> WINDING = EntityDataManager.createKey(Roller.class, DataSerializers.BOOLEAN);
    private static final RawAnimation WINDUP = RawAnimation.begin().thenPlayAndHold("attack.windup");
    private static final BugSounds SOUNDS = BugSounds.of(null, SoundEvents.ENTITY_SILVERFISH_HURT, SoundEvents.ENTITY_SILVERFISH_DEATH, SoundEvents.ENTITY_SPIDER_STEP, 0.6f);

    static final int WINDUP_TICKS = 20, REGROW = 160;

    private int regrow;

    public Roller(World level) {
        super(level);
        this.xpReward = 10;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attrs(60, 12, 6, 0.25);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.dataManager.register(HAS_BOULDER, true);
        this.dataManager.register(WINDING, false);
    }

    public boolean hasBoulder() {
        return dataManager.get(HAS_BOULDER);
    }

    @Override
    protected BugSounds sounds() {
        return SOUNDS;
    }

    @Override
    protected void registerGoals() {
        tasks.addTask(0, new FloatGoal(this));
        tasks.addTask(1, new RollGoal());
        tasks.addTask(2, new MeleeAttackGoal(this, 1.1, true) {
            @Override
            public boolean canUse() {
                return !hasBoulder() && super.canUse();
            }
        });
        tasks.addTask(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        tasks.addTask(6, new LookAtPlayerGoal(this, EntityPlayer.class, 8));
        targetTasks.addTask(1, new HurtByTargetGoal(this));
        targetTasks.addTask(2, new NearestAttackableTargetGoal<>(this, EntityPlayer.class, true));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!hasBoulder() && --regrow <= 0) {
            dataManager.set(HAS_BOULDER, true);
            playSound(SoundEvents.BLOCK_GRAVEL_PLACE, 0.8f, 0.8f);
        }
    }

    @Override
    protected RawAnimation baseAnimation(AnimationState<? extends Bug> state) {
        return dataManager.get(WINDING) ? WINDUP : super.baseAnimation(state);
    }

    @Override
    public void addAdditionalSaveData(NBTTagCompound tag) {
        super.addAdditionalSaveData(tag);
        tag.setBoolean("HasBoulder", hasBoulder());
        tag.setInteger("Regrow", regrow);
    }

    @Override
    public void readAdditionalSaveData(NBTTagCompound tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasKey("HasBoulder")) dataManager.set(HAS_BOULDER, tag.getBoolean("HasBoulder"));
        regrow = tag.getInteger("Regrow");
    }

    class RollGoal extends Goal {
        private int windup;

        RollGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase t = getTarget();
            return hasBoulder() && t != null && E.isAlive(t);
        }

        @Override
        public boolean canContinueToUse() {
            return canUse() || windup > 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            windup = 0;
            dataManager.set(WINDING, false);
        }

        @Override
        public void tick() {
            EntityLivingBase t = getTarget();
            if (t == null) {
                windup = 0;
                dataManager.set(WINDING, false);
                return;
            }
            getLookControl().setLookAt(t, 30, 30);
            if (windup > 0) {
                getNavigation().stop();
                renderYawOffset = getYRot();
                if (--windup == 0) launch(t);
                return;
            }
            double dist = distanceTo(t);
            boolean level = Math.abs(E.getY(t) - getY()) < 2;
            if (dist < 5) {
                Vec3d away = net.minecraft.entity.ai.RandomPositionGenerator.findRandomTargetBlockAwayFrom(Roller.this, 8, 3, E.position(t));
                if (away != null && getNavigation().isDone()) getNavigation().moveTo(away.x, away.y, away.z, 1.1);
            } else if (dist > 16 || !hasLineOfSight(t) || !level) {
                if (ticksExisted % 10 == 0) getNavigation().moveTo(t, 1.0);
            } else {
                getNavigation().stop();
                windup = WINDUP_TICKS;
                dataManager.set(WINDING, true);
                playSound(SoundEvents.BLOCK_GRAVEL_BREAK, 1.3f, 0.6f);
            }
        }

        private void launch(EntityLivingBase t) {
            dataManager.set(WINDING, false);
            Vec3d d = V.multiply(E.position(t).subtract(position()), 1, 0, 1);
            if (d.lengthSquared() < 0.01) return;
            d = d.normalize();
            RolledBoulder b = new RolledBoulder(level(), Roller.this, d);
            E.moveTo(b, getX() + d.x * 1.3, getY() + 0.1, getZ() + d.z * 1.3, getYRot(), 0);
            level().spawnEntity(b);
            dataManager.set(HAS_BOULDER, false);
            regrow = REGROW;
            triggerAnim("action", "attack");
            playSound(SoundEvents.BLOCK_GRAVEL_BREAK, 1.2f, 0.7f);
        }
    }
}
