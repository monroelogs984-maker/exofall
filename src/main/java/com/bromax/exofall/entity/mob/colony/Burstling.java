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
 * Dungeon suicide defender. Within 3 blocks it stops and swells for 1.5 s, then bursts: 18 damage and sticky resin
 * (heavy slowness) within 3.5 blocks. Back away while it swells, or kill it first and it never goes off.
 */
public class Burstling extends Bug implements IMob {
    private static final DataParameter<Boolean> SWELLING = EntityDataManager.createKey(Burstling.class, DataSerializers.BOOLEAN);
    private static final RawAnimation SWELL = RawAnimation.begin().thenPlayAndHold("attack.windup");
    private static final BugSounds SOUNDS = BugSounds.of(null, SoundEvents.ENTITY_SILVERFISH_HURT, SoundEvents.ENTITY_SLIME_DEATH, SoundEvents.ENTITY_SPIDER_STEP, 1.2f);
    static final int FUSE = 30;
    static final double TRIGGER = 2.8, RADIUS = 3.5;
    static final float DAMAGE = 18;
    private int fuse;

    public Burstling(World level) {
        super(level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attrs(22, 3, 0, 0.32).add(Attributes.FOLLOW_RANGE, 40);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.dataManager.register(SWELLING, false);
    }

    @Override
    protected BugSounds sounds() {
        return SOUNDS;
    }

    @Override
    protected void registerGoals() {
        tasks.addTask(0, new FloatGoal(this));
        tasks.addTask(2, new MeleeAttackGoal(this, 1.15, true) {
            @Override public boolean canUse() { return !dataManager.get(SWELLING) && super.canUse(); }
            @Override public boolean canContinueToUse() { return !dataManager.get(SWELLING) && super.canContinueToUse(); }
            @Override protected void checkAndPerformAttack(EntityLivingBase e, double distSqr) { }
        });
        tasks.addTask(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        AntGoals.targets(this, targetTasks);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof World)) return;
        EntityLivingBase t = getTarget();
        if (!dataManager.get(SWELLING)) {
            if (t != null && distanceTo(t) <= TRIGGER && hasLineOfSight(t)) {
                dataManager.set(SWELLING, true);
                fuse = 0;
                playSound(SoundEvents.ENTITY_CREEPER_PRIMED, 1.0f, 1.6f);
            }
            return;
        }
        getNavigation().stop();
        if (fuse % 4 == 0) E.sendParticles(((World) (level())), EnumParticleTypes.DRIP_LAVA, getX(), getY() + 0.8, getZ(), 4, 0.35, 0.3, 0.35, 0);
        if (++fuse >= FUSE) burst(((World) (level())));
    }

    private void burst(World sl) {
        E.sendParticles(sl, Particle.block(Palette.HONEY_BLOCK), getX(), getY() + 0.5, getZ(), 80, 1.4, 0.6, 1.4, 0.2);
        playSound(SoundEvents.BLOCK_SLIME_BREAK, 2.0f, 0.5f);
        playSound(SoundEvents.ENTITY_GENERIC_EXPLODE, 0.7f, 1.7f);
        for (EntityLivingBase e : E.getEntitiesOfClass(sl, EntityLivingBase.class, getBoundingBox().grow(RADIUS),
                e -> e != this && E.isAlive(e) && !(e instanceof Bug && !((Bug) (e)).isTamedPet()) && E.distanceToSqr(e, this) <= RADIUS * RADIUS)) {
            if (E.hurt(e, ExoDamage.mobAttack(this), DAMAGE)) E.addEffect(e, new PotionEffect(MobEffects.SLOWNESS, 100, 3), this);
        }
        discard();
    }

    @Override
    protected RawAnimation baseAnimation(AnimationState<? extends Bug> state) {
        return dataManager.get(SWELLING) ? SWELL : super.baseAnimation(state);
    }
}
