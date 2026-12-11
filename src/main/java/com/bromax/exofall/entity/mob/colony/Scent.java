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
import com.bromax.exofall.Exofall;
import com.bromax.exofall.config.ExofallConfig;
import com.bromax.exofall.item.BaubleEvents;
import com.bromax.exofall.registry.ModEffects;
import com.bromax.exofall.registry.ModItems;



/**
 * The colony's scent trails. A marked player is hunted by soldier ants from far off and leaves a visible orange
 * trail. Water washes it off; the Mute Gland makes it fade several times faster and makes mobs lose you sooner.
 */
public final class Scent {
    /** Orange redstone dust (1.12 colours redstone particles sent with count 0 by their offsets). */
    public static void trail(World w, double x, double y, double z, int n, double spread) {
        java.util.Random r = w.rand;
        for (int i = 0; i < n; i++) {
            E.sendParticles(w, EnumParticleTypes.REDSTONE, x + (r.nextDouble() * 2 - 1) * spread, y, z + (r.nextDouble() * 2 - 1) * spread, 0, 1.0, 0.45, 0.1, 1.0);
        }
    }

    public static boolean marked(EntityLivingBase e) {
        return E.hasEffect(e, ModEffects.SCENTED.get());
    }

    public static void mark(EntityLivingBase e) {
        int ticks = ExofallConfig.SCENT_TICKS;
        if (BaubleEvents.wearing(e, ModItems.MUTE_GLAND.get())) ticks /= ExofallConfig.MUTE_SCENT_FACTOR;
        e.addPotionEffect(new PotionEffect(ModEffects.SCENTED.get(), Math.max(20, ticks), 0, false, false));
        E.level(e).playSound(null, E.blockPosition(e), SoundEvents.BLOCK_SLIME_STEP, SoundCategory.HOSTILE, 1.2f, 0.6f);
        if (e instanceof EntityPlayer) ((EntityPlayer) (e)).sendStatusMessage(new TextComponentTranslation("message.exofall.scented"), true);
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        EntityPlayer p = event.player;
        if (!(E.level(p) instanceof World) || !marked(p)) return;
        if (p.isInWater()) {
            E.removeEffect(p, ModEffects.SCENTED.get());
            E.sendParticles(((World) (E.level(p))), EnumParticleTypes.WATER_SPLASH, E.getX(p), E.getY(p) + 0.6, E.getZ(p), 30, 0.4, 0.4, 0.4, 0.1);
            ((World) (E.level(p))).playSound(null, E.blockPosition(p), SoundEvents.ITEM_BUCKET_EMPTY, SoundCategory.PLAYERS, 0.7f, 1.4f);
            p.sendStatusMessage(new TextComponentTranslation("message.exofall.scent_washed"), true);
            return;
        }
        if (p.ticksExisted % 6 == 0) trail(p.world, p.posX, p.posY + 0.1, p.posZ, 2, 0.2);
    }

    // Mute Gland sight: see item/ArmorEvents.visibility (skipped while marked)

    private Scent() {}
}
