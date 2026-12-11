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
import com.bromax.exofall.registry.ModBlocks;



/**
 * Neutral builder. Leaves you alone until hurt; then it throws up a mortar wall between you (3 wide, 2 high, at most
 * once every 8 s) and bites if you get round it. The walls can be dug through and crumble after a minute.
 */
public class MortarMason extends Bug {
    private static final BugSounds SOUNDS = BugSounds.of(null, SoundEvents.ENTITY_SILVERFISH_HURT, SoundEvents.ENTITY_SILVERFISH_DEATH, SoundEvents.ENTITY_SPIDER_STEP, 0.8f);
    static final int WALL_COOLDOWN = 160;
    private int cooldown;

    public MortarMason(World level) {
        super(level);
        this.xpReward = 6;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attrs(40, 8, 4, 0.26);
    }

    @Override
    protected BugSounds sounds() {
        return SOUNDS;
    }

    @Override
    protected void registerGoals() {
        tasks.addTask(0, new FloatGoal(this));
        tasks.addTask(2, new MeleeAttackGoal(this, 1.0, true));
        tasks.addTask(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        tasks.addTask(6, new LookAtPlayerGoal(this, EntityPlayer.class, 8));
        targetTasks.addTask(1, new HurtByTargetGoal(this));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (cooldown > 0) cooldown--;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && cooldown == 0 && isAlive() && source.getTrueSource() instanceof EntityLivingBase && level() instanceof World
                && distanceToSqr(((EntityLivingBase) (source.getTrueSource()))) > 2) {
            if (wall(((World) (level())), ((EntityLivingBase) (source.getTrueSource()))) > 0) {
                cooldown = WALL_COOLDOWN;
                triggerAnim("action", "build");
                playSound(SoundEvents.BLOCK_GRAVEL_PLACE, 1.5f, 0.7f);
            }
        }
        return hit;
    }

    /** A 3x2 wall one step toward the attacker. Never replaces anything solid or traps an entity inside. */
    public int wall(World level, EntityLivingBase from) {
        EnumFacing d = EnumFacing.getFacingFromVector((float) (E.getX(from) - getX()), 0f, (float) (E.getZ(from) - getZ()));
        if (d.getAxis().isVertical()) d = EnumFacing.NORTH;
        // the first row of blocks that doesn't overlap the mason's own (wide) body
        BlockPos base = new BlockPos(position().add(new Vec3d(d.getDirectionVec()).scale(getBbWidth() / 2 + 1.0)));
        IBlockState mortar = ModBlocks.ANT_MORTAR.get().getDefaultState();
        int placed = 0;
        for (int side = -1; side <= 1; side++) for (int up = 0; up < 2; up++) {
            BlockPos p = base.offset(d.rotateY(), side).up(up);
            if (!level.getBlockState(p).getBlock().isReplaceable(level, p) || !!level.getBlockState(p).getMaterial().isLiquid()) continue;
            if (!E.getEntitiesOfClass(level, EntityLivingBase.class, new AxisAlignedBB(p)).isEmpty()) continue;
            level.setBlockState(p, mortar);
            placed++;
        }
        return placed;
    }

    @Override
    protected void addTriggers(AnimationController<Bug> action) {
        action.triggerableAnim("build", RawAnimation.begin().thenPlay("attack.build"));
    }
}
