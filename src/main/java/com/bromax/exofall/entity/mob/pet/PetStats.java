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
import com.bromax.exofall.Exofall;
import com.bromax.exofall.config.ExofallConfig;



/**
 * Tamed bugs are tougher than wild ones: max health and (fighters) melee damage times the config multipliers. Permanent
 * modifiers, so the extra health survives a reload (health is read after attributes); re-applied on every load, so a
 * config change takes effect.
 */
public final class PetStats {
    public static final ResourceLocation HEALTH = Exofall.id("pet_health"), DAMAGE = Exofall.id("pet_damage");

    public static void apply(EntityLiving mob) {
        if (!(mob instanceof Pet) || !((Pet) (mob)).isTamedPet()) return;
        IAttributeInstance hp = E.getAttribute(mob, Attributes.MAX_HEALTH);
        boolean fresh = hp != null && !com.bromax.exofall.port.Attr.has(hp, HEALTH);
        set(hp, HEALTH, ExofallConfig.PET_HEALTH_MULTIPLIER);
        PetRole role = PetRole.of(E.getType(mob));
        if (role != null && role.fighter) set(E.getAttribute(mob, Attributes.ATTACK_DAMAGE), DAMAGE, ExofallConfig.PET_DAMAGE_MULTIPLIER);
        if (hp != null) com.bromax.exofall.port.Attr.remove(hp, com.bromax.exofall.config.MobScaling.HEALTH);   // pets use the pet multiplier, not the meteor-mob one
        if (fresh) mob.setHealth(mob.getMaxHealth());
        else if (mob.getHealth() > mob.getMaxHealth()) mob.setHealth(mob.getMaxHealth());
    }

    private static void set(IAttributeInstance attr, ResourceLocation id, double multiplier) {
        if (attr == null) return;
        com.bromax.exofall.port.Attr.replacePermanent(attr, com.bromax.exofall.port.Attr.mod(id, multiplier - 1.0, Attr.MULTIPLY_BASE));
    }

    private PetStats() {}
}
