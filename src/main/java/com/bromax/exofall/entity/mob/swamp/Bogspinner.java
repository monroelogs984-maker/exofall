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
import com.bromax.exofall.entity.mob.SpitGlob;
import com.bromax.exofall.registry.ModBlocks;



/**
 * Swamp fishing spider. While nothing is around it strings Bogsilk Webs across nearby openings
 * (narrow gaps between blocks). In a fight it keeps 4-14 blocks off, rears up for 0.75 s (the tell:
 * it tips its abdomen and hisses), then spits a silk glob that leaves a web where it lands. Bites
 * anything caught in a web for +50%. The Leafcutter Charm walks straight through its webs.
 */
public class Bogspinner extends Bug implements IMob {
    private static final DataParameter<Boolean> WINDING = EntityDataManager.createKey(Bogspinner.class, DataSerializers.BOOLEAN);
    private static final RawAnimation WINDUP = RawAnimation.begin().thenPlayAndHold("attack.windup");
    private static final RawAnimation SHOOT = RawAnimation.begin().thenPlay("attack.shoot");
    private static final BugSounds SOUNDS = BugSounds.of(SoundEvents.ENTITY_SPIDER_AMBIENT, SoundEvents.ENTITY_SPIDER_HURT, SoundEvents.ENTITY_SPIDER_DEATH, SoundEvents.ENTITY_SPIDER_STEP, 0.8f);
    private static final ResourceLocation WEB_BITE = new ResourceLocation("exofall", "web_bite");

    static final int WINDUP_TICKS = 15, SHOT_COOLDOWN = 120, SPIN_EVERY = 400, MAX_WEBS = 3;

    private int spin = 100, shotCooldown = 40;

    public Bogspinner(World level) {
        super(level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attrs(50, 12, 2, 0.3);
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
        tasks.addTask(2, new WebShotGoal());
        tasks.addTask(3, new MeleeAttackGoal(this, 1.2, true));
        tasks.addTask(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        tasks.addTask(6, new LookAtPlayerGoal(this, EntityPlayer.class, 8));
        tasks.addTask(7, new RandomLookAroundGoal(this));
        targetTasks.addTask(1, new HurtByTargetGoal(this));
        targetTasks.addTask(2, new NearestAttackableTargetGoal<>(this, EntityPlayer.class, true));
    }

    /** Webs never stick their own spinner. */
    /** Spiders walk through webs: 1.12 only has the one web slow-down (setInWeb), so skip it entirely. */
    @Override
    public void setInWeb() {}

    @Override
    public boolean doHurtTarget(Entity target) {
        IAttributeInstance dmg = getAttribute(Attributes.ATTACK_DAMAGE);
        boolean webbed = level().getBlockState(E.blockPosition(target)).getBlock() instanceof net.minecraft.block.BlockWeb;
        if (webbed && dmg != null) com.bromax.exofall.port.Attr.replacePermanent(dmg, com.bromax.exofall.port.Attr.mod(WEB_BITE, 0.5, Attr.MULTIPLY_TOTAL));
        try {
            return super.doHurtTarget(target);
        } finally {
            if (dmg != null) com.bromax.exofall.port.Attr.remove(dmg, WEB_BITE);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (shotCooldown > 0) shotCooldown--;
        if (getTarget() == null && --spin <= 0) {
            spin = SPIN_EVERY + random.nextInt(200);
            spinWeb();
        }
    }

    /** String a web across a narrow gap near it (an air block with solid blocks on two opposite sides). */
    private void spinWeb() {
        BlockPos me = blockPosition();
        int near = 0;
        for (BlockPos p : BlockPos.getAllInBoxMutable(me.add(-6, -3, -6), me.add(6, 3, 6)))
            if (level().getBlockState(p).getBlock() == ModBlocks.BOGSILK_WEB.get() && ++near >= MAX_WEBS) return;
        for (int tries = 0; tries < 12; tries++) {
            BlockPos p = me.add(random.nextInt(7) - 3, random.nextInt(3), random.nextInt(7) - 3);
            if (level().getBlockState(p).getMaterial() != net.minecraft.block.material.Material.AIR || p.distanceSq(me) < 1.5 * 1.5) continue;
            if (gap(p, EnumFacing.EAST) || gap(p, EnumFacing.NORTH) || gap(p, EnumFacing.UP)) {
                level().setBlockState(p, ModBlocks.BOGSILK_WEB.get().getDefaultState());
                playSound(SoundEvents.BLOCK_CLOTH_PLACE, 0.6f, 1.4f);
                return;
            }
        }
    }

    private boolean gap(BlockPos p, EnumFacing d) {
        return level().getBlockState(p.offset(d)).getMaterial().isSolid() && level().getBlockState(p.offset(d.getOpposite())).getMaterial().isSolid();
    }

    @Override
    protected RawAnimation baseAnimation(AnimationState<? extends Bug> state) {
        return dataManager.get(WINDING) ? WINDUP : super.baseAnimation(state);
    }

    @Override
    protected void addTriggers(AnimationController<Bug> action) {
        action.triggerableAnim("shoot", SHOOT);
    }

    class WebShotGoal extends Goal {
        private int windup;

        WebShotGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase t = getTarget();
            if (t == null || !E.isAlive(t) || shotCooldown > 0) return false;
            double d = distanceTo(t);
            return d > 4 && d < 14 && hasLineOfSight(t);
        }

        @Override
        public boolean canContinueToUse() {
            return windup > 0 && getTarget() != null && E.isAlive(getTarget());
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
            playSound(SoundEvents.ENTITY_SPIDER_AMBIENT, 1.2f, 1.5f);
        }

        @Override
        public void stop() {
            windup = 0;
            dataManager.set(WINDING, false);
        }

        @Override
        public void tick() {
            EntityLivingBase t = getTarget();
            if (t == null) return;
            getLookControl().setLookAt(t, 30, 30);
            getNavigation().stop();
            if (--windup > 0) return;
            dataManager.set(WINDING, false);
            shotCooldown = SHOT_COOLDOWN;
            SpitGlob g = SpitGlob.silk(Bogspinner.this);
            double dx = E.getX(t) - getX(), dz = E.getZ(t) - getZ();
            double dy = E.getY(t, 0.3) - g.getY();
            g.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.12, dz, 1.1f, 3.0f);
            level().spawnEntity(g);
            triggerAnim("action", "shoot");
            playSound(SoundEvents.ENTITY_SPIDER_HURT, 0.8f, 1.8f);
        }
    }
}
