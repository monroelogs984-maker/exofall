package com.bromax.exofall.entity.mob.pet;

import net.minecraft.inventory.EntityEquipmentSlot;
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
import com.bromax.exofall.entity.mob.AmbushMantis;
import com.bromax.exofall.item.ArmorSet;



/** Pet combat rules that hang off events: friendly fire, the mantis first strike, bug armour perks, golems, death notice. */
public final class PetEvents {
    private static final ResourceLocation ANCIENTSTONE_KB = Exofall.id("ancientstone_bug_armour");

    private static boolean tamed(Entity e) {
        return e instanceof Pet && ((Pet) (e)).isTamedPet() && PetPair.of(E.getType(e)) != null;
    }

    @SubscribeEvent
    public static void onDamage(LivingHurtEvent event) {
        EntityLivingBase victim = event.getEntityLiving();
        DamageSource src = event.getSource();
        Entity attacker = src.getTrueSource();
        if (src.canHarmInCreative()) return;
        // friendly fire: an owner and their pets can't hurt each other
        if (!ExofallConfig.PET_OWNER_FRIENDLY_FIRE && attacker != null && attacker != victim) {
            if (tamed(victim) && Pets.sameSide((Pet) victim, attacker) || tamed(attacker) && Pets.sameSide((Pet) attacker, victim)) {
                event.setCanceled(true);
                return;
            }
        }
        // mantis pets: the first hit on each new target is an ambush strike
        if (attacker instanceof AmbushMantis && tamed(((AmbushMantis) (attacker))) && src.getImmediateSource() == ((AmbushMantis) (attacker))) {
            PetState st = ((AmbushMantis) (attacker)).petState();
            if (st.lastStruck != E.getId(victim)) {
                st.lastStruck = E.getId(victim);
                event.setAmount(event.getAmount() * (float) ExofallConfig.PET_AMBUSH_MULTIPLIER);
                if (((AmbushMantis) (attacker)).level() instanceof World)
                    E.sendParticles(((World) (((AmbushMantis) (attacker)).level())), EnumParticleTypes.CRIT, E.getX(victim), E.getY(victim) + E.getBbHeight(victim) * 0.6, E.getZ(victim), 12, 0.3, 0.3, 0.3, 0.2);
            }
        }
        // Marchplate bug armour: hits harder while the owner is close
        if (attacker instanceof EntityLiving && tamed(((EntityLiving) (attacker))) && PetGoals.armour(((EntityLiving) (attacker))) == ArmorSet.MARCHPLATE) {
            EntityPlayer owner = Pets.owner(((EntityLiving) (attacker)), (Pet) ((EntityLiving) (attacker)));
            if (owner != null && E.distanceToSqr(((EntityLiving) (attacker)), owner) < 12 * 12) event.setAmount(event.getAmount() * (float) ExofallConfig.PET_MARCH_DAMAGE);
        }
        // Reinforced Carapace bug armour: projectile resistance
        if (tamed(victim) && victim instanceof EntityLiving && PetGoals.armour(((EntityLiving) (victim))) == ArmorSet.REINFORCED_CARAPACE && src.isProjectile()) {
            event.setAmount(event.getAmount() * (float) ExofallConfig.PET_CARAPACE_PROJECTILE);
        }
    }

    @SubscribeEvent
    public static void onTarget(LivingSetAttackTargetEvent event) {
        EntityLivingBase t = event.getTarget();
        if (t == null || !tamed(t) || !(t instanceof EntityLiving)) return;
        EntityLivingBase hunter = event.getEntityLiving();
        // iron and snow golems hunt IMob mobs: not someone's ((EntityLiving) (t))
        if (hunter instanceof net.minecraft.entity.monster.EntityGolem) {
            ((EntityLiving) hunter).setAttackTarget(null);   // 1.12: the target event can't be cancelled; re-fires with null
            return;
        }
        // Mireweave bug armour: hard to spot, unless it hit you
        if (PetGoals.armour(((EntityLiving) (t))) == ArmorSet.MIREWEAVE && hunter instanceof EntityLiving && ((EntityLiving) (hunter)).getRevengeTarget() != t) {
            IAttributeInstance range = E.getAttribute(((EntityLiving) (hunter)), Attributes.FOLLOW_RANGE);
            double r = (range == null ? 16 : range.getAttributeValue()) * ExofallConfig.PET_MIREWEAVE_DETECTION;
            if (hunter.getDistanceSq(t) > r * r) ((EntityLiving) hunter).setAttackTarget(null);
        }
    }

    @SubscribeEvent
    public static void onEquip(LivingEquipmentChangeEvent event) {
        if (event.getSlot() != EntityEquipmentSlot.CHEST || !(event.getEntity() instanceof EntityLiving) || PetPair.of(E.getType(((EntityLiving) (event.getEntity())))) == null) return;
        IAttributeInstance kb = E.getAttribute(((EntityLiving) (event.getEntity())), Attributes.KNOCKBACK_RESISTANCE);
        if (kb == null) return;
        com.bromax.exofall.port.Attr.remove(kb, ANCIENTSTONE_KB);
        if (PetGoals.armour(((EntityLiving) (event.getEntity()))) == ArmorSet.ANCIENTSTONE)
            Attr.replaceTransient(kb, Attr.mod(ANCIENTSTONE_KB, ExofallConfig.PET_ANCIENTSTONE_KNOCKBACK, Attr.ADDITION));
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        EntityLivingBase e = event.getEntityLiving();
        if (!tamed(e) || e.world.isRemote || !ExofallConfig.PET_DEATH_MESSAGE) return;
        EntityPlayer owner = Pets.owner((EntityLiving) e, (Pet) e);
        if (owner != null) owner.sendMessage(new TextComponentTranslation("pet.exofall.died", e.getCombatTracker().getDeathMessage()));
    }

    private PetEvents() {}
}
