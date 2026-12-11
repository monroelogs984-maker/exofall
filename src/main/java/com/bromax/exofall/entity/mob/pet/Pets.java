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
import com.bromax.exofall.config.ExofallConfig;
import com.bromax.exofall.item.BugArmorItem;





/**
 * Taming and breeding for the eight {@link PetPair} bugs (most aren't vanilla animals, so this is done by hand):
 * <ul>
 *   <li>Feed a wild one its pair's treat: 1 in 3 tames it. Tamed bugs are passive (they never target players or other
 *       tamed bugs) and never despawn.</li>
 *   <li>Feed two tamed adults of one species: they find each other and make a tamed baby (half size, grows up in one
 *       Minecraft day). Then 5 minutes before they breed again.</li>
 * </ul>
 * Each entity calls {@link #interact} from mobInteract, {@link #tick} from its server tick, {@link #refuses} from
 * setTarget, and saves {@link PetState}. Baby size goes through {@code setBaby}.
 */
public final class Pets {
    private static int tameOdds() { return ExofallConfig.PET_TAME_ODDS; }
    private static int loveTicks() { return ExofallConfig.PET_LOVE_TICKS; }
    private static int cooldown() { return ExofallConfig.PET_BREED_COOLDOWN; }
    public static int growTicks() { return ExofallConfig.PET_GROW_TICKS; }

    public interface Breeder {
        /** Makes a baby of this mob's type (not yet in the world). */
        EntityLiving makeBaby(World level);
    }

    /** Right-click with a treat. Returns PASS when it isn't this pet's treat, so the mob's own interaction runs. */
    /** Grants one of Exofall's code-awarded advancements (criterion trigger "minecraft:impossible"). */
    public static void award(EntityPlayer player, String advancement, String criterion) {
        if (!(player instanceof EntityPlayerMP) || ((EntityPlayerMP) (player)).getServer() == null) return;
        net.minecraft.advancements.Advancement adv = ((EntityPlayerMP) player).getServer().getAdvancementManager().getAdvancement(com.bromax.exofall.Exofall.id(advancement));
        if (adv != null) ((EntityPlayerMP) player).getAdvancements().grantCriterion(adv, criterion);
    }

    /** Last player who fed this pet a treat, so a birth can credit them. */
    private static final java.util.Map<java.util.UUID, java.util.UUID> FEEDER = new java.util.concurrent.ConcurrentHashMap<>();

    public static InteractionResult interact(EntityLiving mob, Pet pet, EntityPlayer player, EnumHand hand, boolean baby) {
        PetPair pair = PetPair.of(E.getType(mob));
        ItemStack stack = player.getHeldItem(hand);
        if (pair == null) return InteractionResult.PASS;
        if (stack.getItem() != pair.treat()) return ownerInteract(mob, pet, player, hand);
        PetState st = pet.petState();
        if (mob.world.isRemote) return InteractionResult.SUCCESS;
        if (!st.tamed) {
            use(player, stack);
            if (E.getRandom(mob).nextInt(tameOdds()) == 0) {
                tame(mob, pet, player);
                award(player, "tame", "tamed");
                E.setTarget(mob, null);
                E.getNavigation(mob).stop();
                particles(mob, true);
            } else {
                particles(mob, false);
            }
            return InteractionResult.CONSUME;
        }
        if (baby) {   // treats speed a baby up, like vanilla animals
            use(player, stack);
            st.age = Math.min(0, st.age + growTicks() / 10);
            particles(mob, true);
            return InteractionResult.CONSUME;
        }
        if (st.love > 0 || st.cooldown > 0) return InteractionResult.PASS;
        use(player, stack);
        st.love = loveTicks();
        FEEDER.put(E.getUUID(mob), E.getUUID(player));
        particles(mob, true);
        return InteractionResult.CONSUME;
    }

    private static void use(EntityPlayer player, ItemStack stack) {
        if (!player.capabilities.isCreativeMode) stack.shrink(1);
    }

    /** Hearts on success, smoke on a failed taming try. */
    public static void particles(EntityLiving mob, boolean hearts) {
        if (!(E.level(mob) instanceof World)) return;
        E.sendParticles(((World) (E.level(mob))), hearts ? EnumParticleTypes.HEART : EnumParticleTypes.SMOKE_NORMAL, E.getX(mob), E.getY(mob) + E.getBbHeight(mob) * 0.8, E.getZ(mob),
                hearts ? 5 : 7, E.getBbWidth(mob) * 0.4, 0.3, E.getBbWidth(mob) * 0.4, 0.02);
    }

    /** Server tick: growing up, cooldowns, and looking for a mate while in the mood. */
    public static void tick(EntityLiving mob, Pet pet, Breeder breeder, Consumer<Boolean> setBaby) {
        if (!(E.level(mob) instanceof World)) return;
        PetState st = pet.petState();
        if (st.age < 0 && ++st.age == 0) setBaby.accept(false);
        if (st.cooldown > 0) st.cooldown--;
        if (st.love <= 0) return;
        st.love--;
        if (mob.ticksExisted % 10 == 0) particlesSoft(((World) (E.level(mob))), mob);
        EntityLiving mate = null;
        for (EntityLiving m : E.getEntitiesOfClass(((World) (E.level(mob))), EntityLiving.class, E.getBoundingBox(mob).grow(8), e -> e != mob && E.getType(e) == E.getType(mob))) {
            if (m instanceof Pet && ((Pet) (m)).petState().love > 0 && ((Pet) (m)).petState().tamed) { mate = m; break; }
        }
        if (mate == null) return;
        E.getNavigation(mob).moveTo(mate, 1.0);
        E.getLookControl(mob).setLookAt(mate);
        if (E.distanceTo(mob, mate) > 2.5 || E.getId(mob) > E.getId(mate)) return; // the lower id does the birth, once
        EntityLiving baby = breeder.makeBaby(((World) (E.level(mob))));
        if (baby == null) return;
        PetState bs = ((Pet) baby).petState();
        bs.tamed = true;
        bs.owner = pet.petState().owner;
        bs.age = -growTicks();
        E.setPersistenceRequired(baby);
        E.moveTo(baby, E.getX(mob), E.getY(mob), E.getZ(mob), E.getYRot(mob), 0);
        ((World) (E.level(mob))).spawnEntity(baby);
        if (baby instanceof BabySize) ((BabySize) (baby)).setBabySize(true);
        PetStats.apply(baby);
        for (EntityLiving parent : new EntityLiving[]{mob, mate}) {
            PetState ps = ((Pet) parent).petState();
            ps.love = 0;
            ps.cooldown = cooldown();
        }
        particles(mob, true);
        java.util.UUID who = FEEDER.remove(E.getUUID(mob));
        EntityPlayer p = who == null ? null : ((World) (E.level(mob))).getPlayerEntityByUUID(who);
        if (p != null) award(p, "breed", "bred");
        ((World) (E.level(mob))).spawnEntity(new EntityXPOrb(((World) (E.level(mob))), E.getX(mob), E.getY(mob), E.getZ(mob), 1 + E.getRandom(mob).nextInt(7)));
    }

    private static void particlesSoft(World level, EntityLiving mob) {
        E.sendParticles(level, EnumParticleTypes.HEART, E.getX(mob), E.getY(mob) + E.getBbHeight(mob), E.getZ(mob), 1, 0.2, 0.1, 0.2, 0);
    }

    /** A tamed pet won't target players, other tamed pets, or anything else its owner owns (wolves, cats...). */
    public static boolean refuses(Pet pet, EntityLivingBase target) {
        if (!pet.isTamedPet() || target == null) return false;
        if (target instanceof EntityPlayer || target instanceof Pet && ((Pet) (target)).isTamedPet()) return true;
        return ownerOf(target) != null && ownerOf(target).equals(pet.petState().owner);
    }

    // ---- owners

    /** Makes it a tamed pet of {@code player}: persistent, passive, tamed stats. */
    public static void tame(EntityLiving mob, Pet pet, EntityPlayer player) {
        PetState st = pet.petState();
        st.tamed = true;
        st.owner = E.getUUID(player);
        st.mode = PetState.Mode.FOLLOW;
        E.setPersistenceRequired(mob);
        PetStats.apply(mob);
    }

    @Nullable
    public static EntityPlayer owner(EntityLiving mob, Pet pet) {
        UUID id = pet.petState().owner;
        return id == null ? null : E.level(mob).getPlayerEntityByUUID(id);
    }

    /** Is {@code e} owned by the same player as this pet (the owner, one of the owner's pets, or a vanilla tamable)? */
    public static boolean sameSide(Pet pet, @Nullable Entity e) {
        UUID owner = pet.petState().owner;
        if (owner == null || e == null) return false;
        if (E.getUUID(e).equals(owner)) return true;
        if (e instanceof Pet && ((Pet) (e)).isTamedPet() && owner.equals(((Pet) (e)).petState().owner)) return true;
        return owner.equals(ownerOf(e));
    }

    /**
     * The owner's right-click without a treat: bug armour puts it on (adults only), shears take it off, an empty hand
     * cycles Follow / Stay / Wander. An ownerless tamed pet (tamed before owners existed) is claimed by whoever clicks it.
     */
    public static InteractionResult ownerInteract(EntityLiving mob, Pet pet, EntityPlayer player, EnumHand hand) {
        PetState st = pet.petState();
        if (!st.tamed) return InteractionResult.PASS;
        ItemStack stack = player.getHeldItem(hand);
        boolean armour = stack.getItem() instanceof BugArmorItem, shears = stack.getItem() == Items.SHEARS;
        if (!armour && !shears && !stack.isEmpty()) return InteractionResult.PASS;
        if (st.owner != null && !st.owner.equals(E.getUUID(player))) {
            if (stack.isEmpty() && hand == EnumHand.MAIN_HAND && !mob.world.isRemote)
                player.sendStatusMessage(new TextComponentTranslation("pet.exofall.not_yours", mob.getDisplayName()), true);
            return stack.isEmpty() ? InteractionResult.sidedSuccess(mob.world.isRemote) : InteractionResult.PASS;
        }
        if (mob.world.isRemote) return InteractionResult.SUCCESS;
        if (st.owner == null) st.owner = E.getUUID(player);
        if (armour) {
            if (E.isBaby(mob)) {
                player.sendStatusMessage(new TextComponentTranslation("pet.exofall.too_young"), true);
                return InteractionResult.CONSUME;
            }
            ItemStack old = mob.getItemStackFromSlot(EntityEquipmentSlot.CHEST);
            mob.setItemStackToSlot(EntityEquipmentSlot.CHEST, E.copyWithCount(stack, 1));
            mob.setDropChance(EntityEquipmentSlot.CHEST, 2.0F);
            if (!player.capabilities.isCreativeMode) stack.shrink(1);
            if (!old.isEmpty() && !player.inventory.addItemStackToInventory(old)) E.spawnAtLocation(mob, old);
            E.playSound(mob, ((BugArmorItem) mob.getItemStackFromSlot(EntityEquipmentSlot.CHEST).getItem()).getEquipSound(), SoundCategory.NEUTRAL, 1.0f, 1.0f);
            return InteractionResult.CONSUME;
        }
        if (shears) {
            ItemStack old = mob.getItemStackFromSlot(EntityEquipmentSlot.CHEST);
            if (old.isEmpty()) return InteractionResult.PASS;
            mob.setItemStackToSlot(EntityEquipmentSlot.CHEST, ItemStack.EMPTY);
            if (!player.inventory.addItemStackToInventory(old)) E.spawnAtLocation(mob, old);
            E.playSound(mob, SoundEvents.ENTITY_SHEEP_SHEAR, SoundCategory.NEUTRAL, 1.0f, 1.0f);
            stack.damageItem(1, player);
            return InteractionResult.CONSUME;
        }
        if (hand != EnumHand.MAIN_HAND) return InteractionResult.PASS;
        setMode(mob, st, st.mode.next());
        player.sendStatusMessage(new TextComponentTranslation("pet.exofall.mode." + st.mode.name().toLowerCase(java.util.Locale.ROOT),
                mob.getDisplayName(), (int) Math.ceil(mob.getHealth()), (int) Math.ceil(mob.getMaxHealth())), true);
        return InteractionResult.CONSUME;
    }

    public static void setMode(EntityLiving mob, PetState st, PetState.Mode mode) {
        st.mode = mode;
        if (mode == PetState.Mode.STAY) {
            E.setTarget(mob, null);
            E.getNavigation(mob).stop();
        }
    }

    /** Implemented by pets whose baby size is synced data. */
    public interface BabySize {
        void setBabySize(boolean baby);
    }

    /** 1.20 OwnableEntity: vanilla tameables and Exofall pets. */
    @Nullable
    public static java.util.UUID ownerOf(@Nullable Entity e) {
        if (e instanceof net.minecraft.entity.IEntityOwnable) return ((net.minecraft.entity.IEntityOwnable) e).getOwnerId();
        if (e instanceof Pet && ((Pet) e).isTamedPet()) return ((Pet) e).petState().owner;
        return null;
    }

    private Pets() {}
}
