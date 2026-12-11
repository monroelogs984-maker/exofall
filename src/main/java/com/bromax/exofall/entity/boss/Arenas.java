package com.bromax.exofall.entity.boss;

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
import com.bromax.exofall.block.SigilSocketBlock;
import com.bromax.exofall.registry.ModBlocks;
import com.bromax.exofall.registry.ModEntities;
import com.bromax.exofall.world.ArenaLayout;
import com.bromax.exofall.world.MeteorStyle;



/** Sigil socket logic: opening the seal and waking the boss. */
public final class Arenas {
    public static EntityType<? extends ExofallBoss> bossFor(MeteorStyle style) {
        switch (style) {
            case SWAMP: return ModEntities.TERROR_OF_THE_BOG.get();
            case HIVE: return ModEntities.WAXEN_QUEEN.get();
            case DESERT: return ModEntities.DOZEN_LEGGED_WRATH.get();
            case RAINFOREST: return ModEntities.APEX_MANTIS.get();
            case COLONY: return ModEntities.RED_MARSHAL.get();
            default: throw new IllegalStateException();
        }
    }

    /**
     * Wakes the boss of the arena whose socket is at {@code socket}: opens the seal and puts the boss, dormant,
     * at the arena centre. Fails (with a message) if a boss is already there.
     */
    public static boolean awaken(World level, BlockPos socket, IBlockState state, @Nullable EntityPlayer player) {
        EnumFacing door = state.getValue(SigilSocketBlock.FACING);
        MeteorStyle kind = ((SigilSocketBlock) state.getBlock()).kind();
        BlockPos centre = ArenaLayout.centreFromSocket(socket, door);
        if (!E.getEntitiesOfClass(level, ExofallBoss.class, ArenaLayout.bounds(centre).grow(8)).isEmpty()) {
            if (player != null) player.sendStatusMessage(new TextComponentTranslation("block.exofall.sigil_socket.awake"), true);
            return false;
        }
        EntityType<? extends ExofallBoss> type = bossFor(kind);
        ExofallBoss boss = type.create(level);
        if (boss == null) return false;
        float yaw = door.getHorizontalAngle();
        boss.moveTo(centre.getX() + 0.5, centre.getY(), centre.getZ() + 0.5, yaw, 0);
        boss.setRotationYawHead(yaw);
        boss.setRenderYawOffset(yaw);
        boss.onInitialSpawn(level.getDifficultyForLocation(centre), null);
        boss.setHome(centre, door, true);
        level.spawnEntity(boss);
        openSeal(level, centre, door);
        level.playSound(null, socket, SoundEvents.BLOCK_END_PORTAL_FRAME_FILL, SoundCategory.BLOCKS, 1.5f, 0.7f);
        level.playSound(null, socket, SoundEvents.BLOCK_END_PORTAL_FRAME_FILL, SoundCategory.BLOCKS, 1.5f, 0.5f);
        E.sendParticles(level, EnumParticleTypes.END_ROD, socket.getX() + 0.5, socket.getY() + 0.5, socket.getZ() + 0.5, 20, 0.4, 0.4, 0.4, 0.05);
        if (player != null) player.sendStatusMessage(new TextComponentTranslation("block.exofall.sigil_socket.opened"), true);
        return true;
    }

    public static void openSeal(World level, BlockPos centre, EnumFacing door) {
        boolean any = false;
        for (BlockPos p : ArenaLayout.seal(centre, door)) {
            if (level.getBlockState(p).getBlock() != ModBlocks.SIGIL_SEAL.get()) continue;
            level.setBlockState(p, Blocks.AIR.getDefaultState());
            E.sendParticles(level, EnumParticleTypes.PORTAL, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.3);
            any = true;
        }
        if (any) {
            BlockPos mid = centre.offset(door, ArenaLayout.SEAL_A).up(1);
            level.playSound(null, mid, SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.BLOCKS, 2f, 0.5f);
            level.playSound(null, mid, SoundEvents.BLOCK_IRON_DOOR_OPEN, SoundCategory.BLOCKS, 2f, 0.5f);
        }
    }

    private Arenas() {}
}
