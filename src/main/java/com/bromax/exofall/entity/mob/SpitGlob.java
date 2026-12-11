package com.bromax.exofall.entity.mob;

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
import net.minecraft.util.math.RayTraceResult;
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
import com.bromax.exofall.registry.ModBlocks;
import com.bromax.exofall.registry.ModEntities;



/**
 * A spat glob, drawn as its item. Silk (Bogspinner, cobweb look): 2 damage and a Bogsilk Web where
 * it lands. Propolis (Propolis Spitter, honey-block look): 4 damage, Slowness II 3 s, and a splash
 * of sticky resin puddles on the floor around the hit.
 */
public class SpitGlob extends com.bromax.exofall.entity.ExoThrowable {
    private static final ItemStack SILK = new ItemStack(net.minecraft.init.Blocks.WEB);
    /** Stand-in for the honey block look. */
    private static final ItemStack PROPOLIS = new ItemStack(net.minecraft.init.Blocks.STAINED_GLASS, 1, 1);

    public SpitGlob(World level) {
        super(level);
    }

    public static SpitGlob silk(EntityLivingBase owner) {
        return make(owner, SILK);
    }

    public static SpitGlob propolis(EntityLivingBase owner) {
        return make(owner, PROPOLIS);
    }

    private static SpitGlob make(EntityLivingBase owner, ItemStack look) {
        SpitGlob g = new SpitGlob(owner.world);
        g.setOwner(owner);
        g.setItem(look);
        g.setPosition(owner.posX, owner.posY + owner.getEyeHeight() - 0.2, owner.posZ);
        return g;
    }

    public boolean isPropolis() {
        return getItem().getItem() == PROPOLIS.getItem();
    }

    @Override
    protected ItemStack getDefaultItem() {
        return SILK;
    }

    @Override
    protected float getGravity() {
        return 0.03f;
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        return super.canHitEntity(e) && !(e instanceof Bug);
    }

    @Override
    protected void onHitEntity(RayTraceResult hit) {
        Entity owner = getOwner();
        if (hit.entityHit instanceof EntityLivingBase) {
            EntityLivingBase t = (EntityLivingBase) hit.entityHit;
            t.attackEntityFrom(ExoDamage.mobProjectile(this, owner instanceof EntityLivingBase ? (EntityLivingBase) owner : null), isPropolis() ? 12 : 6);
            if (isPropolis()) t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 1));
        }
    }

    @Override
    protected void onHit(RayTraceResult result) {
        BlockPos at = result.typeOfHit == RayTraceResult.Type.BLOCK ? result.getBlockPos().offset(result.sideHit)
                : result.entityHit != null ? new BlockPos(result.entityHit) : new BlockPos(result.hitVec);
        if (isPropolis()) {
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++)
                    if ((dx == 0 && dz == 0) || rand.nextFloat() < 0.55f) puddle(world, at.add(dx, 0, dz));
            playSound(SoundEvents.BLOCK_SLIME_BREAK, 1.0f, 0.8f);
        } else {
            IBlockState s = world.getBlockState(at);
            if (s.getBlock().isReplaceable(world, at) && !s.getMaterial().isLiquid()) world.setBlockState(at, ModBlocks.BOGSILK_WEB.get().getDefaultState());
            playSound(SoundEvents.BLOCK_CLOTH_PLACE, 1.0f, 1.3f);
        }
        com.bromax.exofall.entity.boss.BossGlob.itemParticle(getItem()).send(world, posX, posY, posZ, 12, 0.2, 0.2, 0.2, 0.08);
        discard();
    }

    /** Drop the puddle onto the first floor within 2 blocks below. */
    private static void puddle(World sl, BlockPos p) {
        for (int i = 0; i < 3; i++, p = p.down()) {
            IBlockState s = sl.getBlockState(p);
            if (!s.getBlock().isReplaceable(sl, p) || s.getMaterial().isLiquid()) {
                if (i == 0) return;
                continue;
            }
            if (ModBlocks.PROPOLIS.get().canPlaceBlockAt(sl, p)) {
                sl.setBlockState(p, ModBlocks.PROPOLIS.get().getDefaultState());
                return;
            }
        }
    }
}
