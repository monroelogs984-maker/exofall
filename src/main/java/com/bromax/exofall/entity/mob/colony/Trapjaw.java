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
 * Dungeon ambusher. In reach, it opens its jaws and clicks three times over 0.9 s, then snaps: 22 damage and you are
 * flung back and up. Step out of reach during the clicks.
 */
public class Trapjaw extends Bug implements IMob {
    private static final DataParameter<Boolean> COCKED = EntityDataManager.createKey(Trapjaw.class, DataSerializers.BOOLEAN);
    private static final RawAnimation OPEN = RawAnimation.begin().thenPlayAndHold("attack.windup");
    private static final BugSounds SOUNDS = BugSounds.of(null, SoundEvents.ENTITY_SPIDER_HURT, SoundEvents.ENTITY_SPIDER_DEATH, SoundEvents.ENTITY_SPIDER_STEP, 0.9f);
    static final int CLICKS = 18, COOLDOWN = 50;
    static final double REACH = 3.2;
    static final float SNAP = 22;

    private int timer, cooldown = 20;

    public Trapjaw(World level) {
        super(level);
        this.xpReward = 11;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attrs(55, 8, 4, 0.31).add(Attributes.FOLLOW_RANGE, 40);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.dataManager.register(COCKED, false);
    }

    @Override
    protected BugSounds sounds() {
        return SOUNDS;
    }

    @Override
    protected void registerGoals() {
        tasks.addTask(0, new FloatGoal(this));
        tasks.addTask(2, new MeleeAttackGoal(this, 1.15, true) {
            @Override public boolean canUse() { return !dataManager.get(COCKED) && super.canUse(); }
            @Override public boolean canContinueToUse() { return !dataManager.get(COCKED) && super.canContinueToUse(); }
            @Override protected void checkAndPerformAttack(EntityLivingBase e, double distSqr) { if (cooldown > 0) super.checkAndPerformAttack(e, distSqr); }
        });
        tasks.addTask(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        tasks.addTask(6, new LookAtPlayerGoal(this, EntityPlayer.class, 8));
        AntGoals.targets(this, targetTasks);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof World)) return;
        EntityLivingBase t = getTarget();
        if (!dataManager.get(COCKED)) {
            if (cooldown > 0) cooldown--;
            else if (t != null && distanceTo(t) <= REACH && hasLineOfSight(t)) {
                dataManager.set(COCKED, true);
                timer = 0;
            }
            return;
        }
        getNavigation().stop();
        if (t != null && timer < 12) {
            getLookControl().setLookAt(t, 60, 40);
            float yaw = (float) (MathHelper.atan2(E.getZ(t) - getZ(), E.getX(t) - getX()) * (float) (180.0 / Math.PI)) - 90f;
            setYRot(yaw);
            renderYawOffset = yaw;
        }
        if (timer % 6 == 0 && timer < CLICKS) {
            playSound(SoundEvents.BLOCK_LEVER_CLICK, 1.6f, 1.4f + timer * 0.03f);
            Vec3d f = V.directionFromRotation(0, renderYawOffset);
            E.sendParticles(((World) (level())), EnumParticleTypes.CRIT, getX() + f.x, getY() + 0.6, getZ() + f.z, 4, 0.2, 0.1, 0.2, 0);
        }
        if (++timer < CLICKS) return;
        triggerAnim("action", "attack");
        playSound(SoundEvents.BLOCK_ANVIL_LAND, 0.7f, 1.9f);
        if (t != null && distanceTo(t) <= REACH + 0.6) {
            Vec3d to = V.multiply(E.position(t).subtract(position()), 1, 0, 1).normalize();
            if (to.dotProduct(V.directionFromRotation(0, renderYawOffset)) > 0.4 && E.hurt(t, ExoDamage.mobAttack(this), SNAP)) {
                E.push(t, to.x * 1.3, 0.75, to.z * 1.3);
                t.velocityChanged = true;
            }
        }
        dataManager.set(COCKED, false);
        cooldown = COOLDOWN;
    }

    @Override
    protected RawAnimation baseAnimation(AnimationState<? extends Bug> state) {
        return dataManager.get(COCKED) ? OPEN : super.baseAnimation(state);
    }
}
