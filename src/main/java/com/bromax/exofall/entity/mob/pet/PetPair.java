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
import com.bromax.exofall.registry.ModItems;




/**
 * The four breeding pairs, one per meteor (Glenn, 2026-11-12). Only these eight bugs can be tamed and bred. Each pair
 * shares one treat: it tames either parent and puts tamed adults in the mood. (Hybrids were scrapped, 2026-11-13.)
 */
public enum PetPair {
    SWAMP(ModEntities.GLASSWING::get, ModEntities.MUDGRUB::get, () -> ModItems.SAPCANE_CANDY.get()),
    HIVE(ModEntities.COMBWASP::get, ModEntities.NURSEMAID::get, () -> ModItems.NECTAR_DROP.get()),
    DESERT(ModEntities.GOLDEN_SCARAB::get, ModEntities.SHIELDBACK::get, () -> ModItems.DUNE_PELLET.get()),
    RAINFOREST(ModEntities.BLOOMMANTIS::get, ModEntities.REEDMANTIS::get, () -> ModItems.MISTCAP_MORSEL.get()),
    COLONY(ModEntities.CASK_ANT::get, ModEntities.GATEHEAD::get, () -> ModItems.FUNGUS_CAKE.get());

    private final Supplier<EntityType<?>> a, b;
    private final Supplier<Item> treat;

    PetPair(Supplier<EntityType<?>> a, Supplier<EntityType<?>> b, Supplier<Item> treat) {
        this.a = a;
        this.b = b;
        this.treat = treat;
    }

    public Item treat() {
        return treat.get();
    }

    public boolean has(EntityType<?> t) {
        return t == a.get() || t == b.get();
    }

    public static PetPair of(EntityType<?> t) {
        for (PetPair p : values()) if (p.has(t)) return p;
        return null;
    }
}
