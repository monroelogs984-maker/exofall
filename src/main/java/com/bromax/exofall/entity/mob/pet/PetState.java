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





/** Per-entity pet data. Baby-ness lives in each entity's synced data (it changes the size), the rest is server-only. */
public final class PetState {
    /** What a tamed pet does when it isn't fighting or working: cycled by right-clicking it with an empty hand. */
    public enum Mode { FOLLOW, STAY, WANDER;
        public Mode next() { return values()[(ordinal() + 1) % values().length]; }
    }

    public boolean tamed;
    /** The player who tamed it (or bred it). Null for pets tamed before 1.1: the next player to right-click it claims it. */
    @Nullable public UUID owner;
    public Mode mode = Mode.FOLLOW;
    /** Negative while a baby: counts up to 0, then it's grown. */
    public int age;
    /** Ticks left in the mood to breed. */
    public int love;
    /** Ticks before it can breed again. */
    public int cooldown;
    /** Ticks until a helper's next find (Mudgrub dig, Golden Scarab ore sense / nugget). */
    public int jobTimer = -1, nuggetTimer = -1;
    /** Mantis pets: the last target they hit, so only the first strike on each new target gets the ambush bonus. Not saved. */
    public int lastStruck = -1;

    public void save(NBTTagCompound tag) {
        NBTTagCompound t = new NBTTagCompound();
        t.setBoolean("Tamed", tamed);
        if (owner != null) t.setUniqueId("Owner", owner);
        t.setString("Mode", mode.name());
        t.setInteger("Age", age);
        t.setInteger("Cooldown", cooldown);
        t.setInteger("Job", jobTimer);
        t.setInteger("Nugget", nuggetTimer);
        tag.setTag("ExofallPet", t);
    }

    public void load(NBTTagCompound tag) {
        NBTTagCompound t = tag.getCompoundTag("ExofallPet");
        tamed = t.getBoolean("Tamed");
        owner = t.hasUniqueId("Owner") ? t.getUniqueId("Owner") : null;
        try {
            mode = t.hasKey("Mode") ? Mode.valueOf(t.getString("Mode")) : Mode.FOLLOW;
        } catch (IllegalArgumentException e) {
            mode = Mode.FOLLOW;
        }
        age = t.getInteger("Age");
        cooldown = t.getInteger("Cooldown");
        jobTimer = t.hasKey("Job") ? t.getInteger("Job") : -1;
        nuggetTimer = t.hasKey("Nugget") ? t.getInteger("Nugget") : -1;
    }
}
