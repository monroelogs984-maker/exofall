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
import com.bromax.exofall.registry.ModEffects;



/**
 * Desert tomb guardian. Pincers grab (5 damage, Slowness I 1 s). Every 3 s, when you are within 3.4
 * blocks, it stops and raises its glowing turquoise sting for 0.75 s (the tell, with a dry rattle),
 * then strikes up to 3.8 blocks away: 8 damage and Sandbound (-10% speed) for 3 s. Back off out of
 * the tail's reach during the tell.
 */
public class TombScorpion extends Bug implements IMob {
    private static final DataParameter<Boolean> WINDING = EntityDataManager.createKey(TombScorpion.class, DataSerializers.BOOLEAN);
    private static final RawAnimation WINDUP = RawAnimation.begin().thenPlayAndHold("attack.windup");
    private static final RawAnimation STING = RawAnimation.begin().thenPlay("attack.sting");
    private static final BugSounds SOUNDS = BugSounds.of(null, SoundEvents.ENTITY_SILVERFISH_HURT, SoundEvents.ENTITY_SILVERFISH_DEATH, SoundEvents.ENTITY_SPIDER_STEP, 0.6f);

    static final int WINDUP_TICKS = 15, COOLDOWN = 60;
    static final double START = 3.4, HIT = 3.8;
    static final float STING_DAMAGE = 26;

    private int cooldown = 20;

    public TombScorpion(World level) {
        super(level);
        this.xpReward = 10;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attrs(70, 12, 8, 0.27);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.dataManager.register(WINDING, false);
    }

    @Override
    protected BugSounds sounds() {
        return SOUNDS;
    }

    @Override
    protected void registerGoals() {
        tasks.addTask(0, new FloatGoal(this));
        tasks.addTask(2, new StingGoal());
        tasks.addTask(3, new MeleeAttackGoal(this, 1.15, true));
        tasks.addTask(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        tasks.addTask(6, new LookAtPlayerGoal(this, EntityPlayer.class, 8));
        tasks.addTask(7, new RandomLookAroundGoal(this));
        targetTasks.addTask(1, new HurtByTargetGoal(this));
        targetTasks.addTask(2, new NearestAttackableTargetGoal<>(this, EntityPlayer.class, true));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof EntityLivingBase) E.addEffect(((EntityLivingBase) (target)), new PotionEffect(MobEffects.SLOWNESS, 20, 0), this);
        return hit;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (cooldown > 0) cooldown--;
    }

    @Override
    protected RawAnimation baseAnimation(AnimationState<? extends Bug> state) {
        return dataManager.get(WINDING) ? WINDUP : super.baseAnimation(state);
    }

    @Override
    protected void addTriggers(AnimationController<Bug> action) {
        action.triggerableAnim("sting", STING);
    }

    class StingGoal extends Goal {
        private int windup;

        StingGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase t = getTarget();
            return t != null && E.isAlive(t) && cooldown == 0 && distanceTo(t) <= START && hasLineOfSight(t);
        }

        @Override
        public boolean canContinueToUse() {
            return windup > 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            windup = WINDUP_TICKS;
            dataManager.set(WINDING, true);
            getNavigation().stop();
            playSound(SoundEvents.ITEM_ARMOR_EQUIP_CHAIN, 1.4f, 0.6f);
        }

        @Override
        public void stop() {
            windup = 0;
            dataManager.set(WINDING, false);
        }

        @Override
        public void tick() {
            EntityLivingBase t = getTarget();
            getNavigation().stop();
            if (t != null) getLookControl().setLookAt(t, 30, 30);
            if (--windup > 0) return;
            dataManager.set(WINDING, false);
            cooldown = COOLDOWN;
            triggerAnim("action", "sting");
            playSound(SoundEvents.ENTITY_ARROW_SHOOT, 1.0f, 0.6f);
            if (t != null && E.isAlive(t) && distanceTo(t) <= HIT && hasLineOfSight(t)
                    && E.hurt(t, ExoDamage.mobAttack(TombScorpion.this), STING_DAMAGE)) {
                E.addEffect(t, new PotionEffect(ModEffects.SANDBOUND.get(), 60, 0), TombScorpion.this);
            }
        }
    }
}
