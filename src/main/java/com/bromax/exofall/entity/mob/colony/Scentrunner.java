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
import com.bromax.exofall.registry.ModEffects;
import com.bromax.exofall.registry.ModEntities;




/**
 * Colony scout. Sees you, raises its antennae for 1.5 s (the tell), marks you with scent and runs for help. If it is
 * still alive 6 s later, two soldiers come to it and follow the trail. Kill it first and the scent goes with it.
 */
public class Scentrunner extends Bug implements IMob {
    private static final DataParameter<Integer> PHASE = EntityDataManager.createKey(Scentrunner.class, DataSerializers.VARINT);
    private static final int IDLE_PHASE = 0, SIGNAL = 1, FLEE = 2;
    private static final RawAnimation SIGNALLING = RawAnimation.begin().thenPlayAndHold("attack.windup");
    private static final BugSounds SOUNDS = BugSounds.of(null, SoundEvents.ENTITY_SILVERFISH_HURT, SoundEvents.ENTITY_SILVERFISH_DEATH, SoundEvents.ENTITY_SPIDER_STEP, 1.5f);

    static final int SIGNAL_TICKS = 30, FLEE_TICKS = 120, REST = 400;
    static final double NOTICE = 14;

    private int timer, cooldown = 20;
    private UUID marked;

    public Scentrunner(World level) {
        super(level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attrs(24, 4, 0, 0.34);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.dataManager.register(PHASE, IDLE_PHASE);
    }

    @Override
    protected BugSounds sounds() {
        return SOUNDS;
    }

    @Override
    protected void registerGoals() {
        tasks.addTask(0, new FloatGoal(this));
        tasks.addTask(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        tasks.addTask(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof World)) return;
        if (cooldown > 0) cooldown--;
        int phase = dataManager.get(PHASE);
        EntityPlayer p = marked == null ? null : ((World) (level())).getPlayerEntityByUUID(marked);
        switch (phase) {
            case IDLE_PHASE: {
                if (cooldown > 0 || ticksExisted % 5 != 0) return;
                EntityPlayer near = E.getNearestPlayer(((World) (level())), getX(), getY(), getZ(), NOTICE, EntitySelectors.CAN_AI_TARGET);
                if (near != null && hasLineOfSight(near) && !Scent.marked(near)) {
                    marked = E.getUUID(near);
                    timer = 0;
                    dataManager.set(PHASE, SIGNAL);
                    playSound(SoundEvents.BLOCK_NOTE_CHIME, 1.2f, 0.7f);
                }
            } break;
            case SIGNAL: {
                getNavigation().stop();
                if (p == null || distanceToSqr(p) > 24 * 24) { rest(60); return; }
                getLookControl().setLookAt(p, 60, 30);
                if (timer % 5 == 0) Scent.trail(world, getX(), getY() + getBbHeight() + 0.2, getZ(), 6, 0.2);
                if (++timer >= SIGNAL_TICKS) {
                    if (distanceToSqr(p) <= NOTICE * NOTICE && hasLineOfSight(p)) {
                        Scent.mark(p);
                        dataManager.set(PHASE, FLEE);
                        timer = 0;
                    } else {
                        rest(60);   // you broke line of sight: no mark
                    }
                }
            } break;
            case FLEE: {
                if (p == null) { rest(REST); return; }
                if (getNavigation().isDone() || timer % 20 == 0) {
                    Vec3d away = net.minecraft.entity.ai.RandomPositionGenerator.findRandomTargetBlockAwayFrom(this, 14, 6, E.position(p));
                    if (away != null) getNavigation().moveTo(away.x, away.y, away.z, 1.25);
                }
                if (timer % 4 == 0) Scent.trail(world, getX(), getY() + 0.4, getZ(), 2, 0.15);
                if (++timer >= FLEE_TICKS) {
                    if (Scent.marked(p)) reinforce(((World) (level())), p);
                    rest(REST);
                }
            } break;
            default: rest(REST); break;
        }
    }

    private void rest(int ticks) {
        dataManager.set(PHASE, IDLE_PHASE);
        cooldown = ticks;
        timer = 0;
        marked = null;
    }

    /** It got away: two soldiers answer. */
    private void reinforce(World sl, EntityPlayer target) {
        playSound(SoundEvents.ENTITY_ENDERDRAGON_GROWL, 0.8f, 1.8f);
        if (E.getEntitiesOfClass(sl, Gatehead.class, getBoundingBox().grow(32)).size() >= 4) return;
        for (int i = 0; i < 2; i++) {
            EntityLiving m = (i == 0 ? ModEntities.GATEHEAD : ModEntities.TRAPJAW).get().create(sl);
            if (m == null) continue;
            E.moveTo(m, getX() + (i - 0.5), getY(), getZ(), getYRot(), 0);
            m.onInitialSpawn(sl.getDifficultyForLocation(blockPosition()), null);
            if (!sl.getCollisionBoxes(m, m.getEntityBoundingBox()).isEmpty()) E.moveTo(m, getX(), getY(), getZ());
            E.setTarget(m, target);
            sl.spawnEntity(m);
            E.sendParticles(sl, EnumParticleTypes.EXPLOSION_NORMAL, E.getX(m), E.getY(m) + 0.5, E.getZ(m), 15, 0.5, 0.4, 0.5, 0.02);
        }
    }

    @Override
    public void die(DamageSource source) {
        if (dataManager.get(PHASE) == FLEE && marked != null && level() instanceof World) {
            EntityPlayer p = ((World) (level())).getPlayerEntityByUUID(marked);
            if (p != null) E.removeEffect(p, ModEffects.SCENTED.get());
        }
        super.die(source);
    }

    @Override
    protected RawAnimation baseAnimation(AnimationState<? extends Bug> state) {
        return dataManager.get(PHASE) == SIGNAL ? SIGNALLING : super.baseAnimation(state);
    }
}
