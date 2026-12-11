package com.bromax.exofall.entity.mob.pet;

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
import com.bromax.exofall.registry.ModEntities;



/** What a tamed bug does (Glenn, 2026-11-13): five fighters with their own style, three helpers that never fight. */
public enum PetRole {
    /** Telegraphed dive (its wild attack). */
    GLASSWING(true),
    /** Poison sting. */
    COMBWASP(true),
    /** Tank: front shield, pulls monsters off its owner. */
    SHIELDBACK(true),
    /** Ambush: big first hit on every new target. */
    MANTIS(true),
    /** Heals the owner and the owner's pets. */
    NURSEMAID(false),
    /** Digs up swamp loot. */
    MUDGRUB(false),
    /** Senses ores, digs up gold. */
    GOLDEN_SCARAB(false),
    /** Carries 27 slots for its owner (see CaskAnt). */
    CASK_ANT(false);

    public final boolean fighter;

    PetRole(boolean fighter) {
        this.fighter = fighter;
    }

    public static PetRole of(EntityType<?> t) {
        if (t == ModEntities.GLASSWING.get()) return GLASSWING;
        if (t == ModEntities.COMBWASP.get()) return COMBWASP;
        if (t == ModEntities.SHIELDBACK.get() || t == ModEntities.GATEHEAD.get()) return SHIELDBACK;
        if (t == ModEntities.CASK_ANT.get()) return CASK_ANT;
        if (t == ModEntities.REEDMANTIS.get() || t == ModEntities.BLOOMMANTIS.get()) return MANTIS;
        if (t == ModEntities.NURSEMAID.get()) return NURSEMAID;
        if (t == ModEntities.MUDGRUB.get()) return MUDGRUB;
        if (t == ModEntities.GOLDEN_SCARAB.get()) return GOLDEN_SCARAB;
        return null;
    }
}
