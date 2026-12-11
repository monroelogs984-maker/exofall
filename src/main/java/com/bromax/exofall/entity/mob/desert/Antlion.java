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
 * Desert pit trapper. The first time it settles on sand it digs a funnel (radius 3, 2 deep) and
 * sits buried at the bottom with only its jaws showing. Sand trickles down the funnel walls (the
 * tell: you can see the pit and the falling sand). Anything inside the funnel is dragged toward the
 * jaws; sprint and jump to climb out. In reach it bites for 8 and grips (Slowness IV 1 s).
 * Off sand it can't dig and just fights like a slow ground bug.
 */
public class Antlion extends Bug implements IMob {
    private static final DataParameter<Boolean> PIT = EntityDataManager.createKey(Antlion.class, DataSerializers.BOOLEAN);
    private static final RawAnimation BURIED = RawAnimation.begin().thenLoop("misc.buried");
    private static final BugSounds SOUNDS = BugSounds.of(null, SoundEvents.ENTITY_SILVERFISH_HURT, SoundEvents.ENTITY_SILVERFISH_DEATH, SoundEvents.BLOCK_SAND_STEP, 0.5f);

    public static final double PIT_RADIUS = 4.5, REACH = 1.9;
    static final double PULL = 0.05;
    static final int BITE_COOLDOWN = 20;

    private boolean dug;
    private int bite;

    public Antlion(World level) {
        super(level);
        this.xpReward = 10;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attrs(70, 20, 6, 0.2).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.dataManager.register(PIT, false);
    }

    public boolean inPit() {
        return dataManager.get(PIT);
    }

    @Override
    protected BugSounds sounds() {
        return SOUNDS;
    }

    @Override
    protected void registerGoals() {
        tasks.addTask(0, new FloatGoal(this));
        tasks.addTask(1, new PitGoal());
        tasks.addTask(3, new MeleeAttackGoal(this, 1.0, true));
        tasks.addTask(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        tasks.addTask(6, new LookAtPlayerGoal(this, EntityPlayer.class, 8));
        targetTasks.addTask(1, new HurtByTargetGoal(this));
        targetTasks.addTask(2, new NearestAttackableTargetGoal<>(this, EntityPlayer.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (!inPit()) return;
        if (world.isRemote) {
            // the tell: sand trickling down the funnel walls
            if (ticksExisted % 3 == 0) {
                double a = random.nextDouble() * Math.PI * 2, r = 1.5 + random.nextDouble() * 2;
                Particle.dust(Blocks.SAND.getDefaultState()).add(world,
                        getX() + Math.cos(a) * r, getY() + 1.2 + r * 0.3, getZ() + Math.sin(a) * r, 0, 0, 0);
            }
            // players move on their own client, so the local player is dragged here
            for (EntityPlayer p : world.playerEntities) if (p.isUser()) drag(p);
        } else {
            for (EntityLivingBase e : E.getEntitiesOfClass(level(), EntityLivingBase.class, getBoundingBox().grow(PIT_RADIUS, 2, PIT_RADIUS),
                    e -> e != this && !(e instanceof EntityPlayer) && !(e instanceof Antlion))) drag(e);
        }
    }

    private void drag(EntityLivingBase e) {
        if (e instanceof EntityPlayer && (((EntityPlayer) (e)).isCreative() || ((EntityPlayer) (e)).isSpectator())) return;
        Vec3d d = position().subtract(E.position(e));
        double h = Math.sqrt(d.x * d.x + d.z * d.z);
        if (h > PIT_RADIUS || h < 0.6 || d.y > 0.5 || d.y < -3.5) return;
        double f = PULL * (0.5 + 0.5 * (1 - h / PIT_RADIUS));
        E.setDeltaMovement(e, E.getDeltaMovement(e).addVector(d.x / h * f, 0, d.z / h * f));
    }

    /** Dig a sand funnel around itself and settle at the bottom. */
    private void digPit() {
        dug = true;
        BlockPos c = blockPosition();
        if (level().getBlockState(c.down()).getMaterial() != net.minecraft.block.material.Material.SAND) return;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                double r = Math.sqrt(dx * dx + dz * dz);
                int depth = r < 1.3 ? 2 : r < 2.6 ? 1 : 0;
                for (int k = 1; k <= depth; k++) {
                    BlockPos p = c.add(dx, -k, dz);
                    IBlockState s = level().getBlockState(p);
                    if (s.getMaterial() == net.minecraft.block.material.Material.SAND && level().getBlockState(p.up()).getMaterial() == net.minecraft.block.material.Material.AIR) level().setBlockToAir(p);
                }
            }
        }
        moveTo(c.getX() + 0.5, c.getY() - 2, c.getZ() + 0.5);
        dataManager.set(PIT, true);
        playSound(SoundEvents.BLOCK_SAND_BREAK, 1.2f, 0.6f);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (bite > 0) bite--;
        if (!dug && onGround() && ticksExisted > 5) digPit();
        if (inPit() && level().getBlockState(blockPosition().down()).getMaterial() != net.minecraft.block.material.Material.SAND && !level().getBlockState(blockPosition().down()).getMaterial().isSolid())
            dataManager.set(PIT, false);   // its pit is gone
    }

    @Override
    protected RawAnimation baseAnimation(AnimationState<? extends Bug> state) {
        return inPit() ? BURIED : super.baseAnimation(state);
    }

    @Override
    public boolean isPushable() {
        return !inPit() && super.isPushable();
    }

    @Override
    public void addAdditionalSaveData(NBTTagCompound tag) {
        super.addAdditionalSaveData(tag);
        tag.setBoolean("Dug", dug);
        tag.setBoolean("Pit", inPit());
    }

    @Override
    public void readAdditionalSaveData(NBTTagCompound tag) {
        super.readAdditionalSaveData(tag);
        dug = tag.getBoolean("Dug");
        dataManager.set(PIT, tag.getBoolean("Pit"));
    }

    /** In its pit: never leaves, bites whatever the funnel drags into reach. */
    class PitGoal extends Goal {
        PitGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return inPit();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            getNavigation().stop();
            setDeltaMovement(0, getDeltaMovement().y, 0);
            if (bite > 0) return;
            EntityLivingBase t = getTarget();
            if (t == null || distanceTo(t) > REACH + 1) {
                t = E.getNearestPlayer(level(), getX(), getY(), getZ(), REACH + 1, EntitySelectors.CAN_AI_TARGET);
            }
            if (t != null && distanceTo(t) <= REACH + 0.6) {
                getLookControl().setLookAt(t, 60, 30);
                bite = BITE_COOLDOWN;
                if (doHurtTarget(t)) E.addEffect(t, new PotionEffect(MobEffects.SLOWNESS, 20, 3));
            }
        }
    }
}
