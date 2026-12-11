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
import com.bromax.exofall.registry.ModItems;



/**
 * Passive living larder: hangs from ceilings with a belly full of nectar. A glass bottle takes a Cask Nectar (it
 * refills in 5 minutes). Tamed, it comes down and carries 27 slots for its owner (sneak + empty hand).
 */
public class CaskAnt extends Bug {
    private static final DataParameter<Boolean> HANGING = EntityDataManager.createKey(CaskAnt.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> FULL = EntityDataManager.createKey(CaskAnt.class, DataSerializers.BOOLEAN);
    private static final RawAnimation CLING = RawAnimation.begin().thenLoop("misc.cling");
    private static final BugSounds SOUNDS = BugSounds.of(null, SoundEvents.BLOCK_SLIME_HIT, SoundEvents.BLOCK_SLIME_BREAK, SoundEvents.ENTITY_SPIDER_STEP, 0.9f);
    static final int REFILL = 6000, MAX_CEILING = 20;

    /** Pack chest; the title is the lang key container.exofall.cask_ant (translated client-side). */
    private final InventoryBasic pack = new InventoryBasic("container.exofall.cask_ant", false, 27) {
        @Override
        public boolean isUsableByPlayer(EntityPlayer who) {
            return CaskAnt.this.isEntityAlive() && who.getDistanceSq(CaskAnt.this) < 64;
        }
    };
    private int refill;

    public CaskAnt(World level) {
        super(level);
        this.xpReward = 4;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attrs(30, 1, 2, 0.2);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.dataManager.register(HANGING, false);
        this.dataManager.register(FULL, true);
    }

    public boolean hanging() {
        return dataManager.get(HANGING);
    }

    private void setHanging(boolean h) {
        dataManager.set(HANGING, h);
        setNoGravity(h);
    }

    public InventoryBasic pack() {
        return pack;
    }

    @Override
    protected BugSounds sounds() {
        return SOUNDS;
    }

    @Override
    protected void registerGoals() {
        tasks.addTask(0, new FloatGoal(this));
        tasks.addTask(2, new PanicGoal(this, 1.3));
        tasks.addTask(5, new WaterAvoidingRandomStrollGoal(this, 0.7) {
            @Override public boolean canUse() { return !hanging() && super.canUse(); }
        });
        tasks.addTask(7, new RandomLookAroundGoal(this));
    }

    @Override
    public IEntityLivingData finalizeSpawn(DifficultyInstance difficulty, @Nullable IEntityLivingData data) {
        IEntityLivingData d = super.finalizeSpawn(difficulty, data);
        BlockPos p = blockPosition();
        for (int i = 1; i <= MAX_CEILING; i++) {
            BlockPos q = p.up(i);
            IBlockState s = world.getBlockState(q);
            if (s.isSideSolid(world, q, EnumFacing.DOWN)) {
                if (i >= 3) {
                    moveTo(getX(), q.getY() - getBbHeight(), getZ());
                    setHanging(true);
                }
                break;
            }
            if (E.hasCollision(s, world, q)) break;
        }
        return d;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (refill > 0 && --refill == 0) dataManager.set(FULL, true);
        if (hanging()) {
            setDeltaMovement(Vec3d.ZERO);
            if (isTamedPet() || !level().getBlockState(new BlockPos(getX(), getBoundingBox().maxY + 0.1, getZ())).getMaterial().isSolid()) setHanging(false);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && hanging() && !world.isRemote) setHanging(false);
        return hit;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public InteractionResult mobInteract(EntityPlayer player, EnumHand hand) {
        ItemStack held = player.getHeldItem(hand);
        if (held.getItem() == Items.GLASS_BOTTLE && dataManager.get(FULL) && !isBaby()) {
            if (!world.isRemote) {
                dataManager.set(FULL, false);
                refill = REFILL;
                playSound(SoundEvents.ITEM_BOTTLE_FILL, 1.0f, 0.8f);
                ItemStack nectar = new ItemStack(ModItems.CASK_NECTAR.get());
                if (!player.capabilities.isCreativeMode) held.shrink(1);
                if (held.isEmpty()) player.setHeldItem(hand, nectar);
                else if (!player.inventory.addItemStackToInventory(nectar)) player.dropItem(nectar, false);
            }
            return InteractionResult.sidedSuccess(world.isRemote);
        }
        if (isTamedPet() && held.isEmpty() && player.isSneaking() && hand == EnumHand.MAIN_HAND
                && (petState().owner == null || petState().owner.equals(E.getUUID(player)))) {
            if (!world.isRemote) {
                player.displayGUIChest(pack);
                playSound(SoundEvents.ENTITY_ITEM_PICKUP, 1.0f, 0.8f);
            }
            return InteractionResult.sidedSuccess(world.isRemote);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected void dropEquipment(boolean recentlyHit, int looting) {
        super.dropEquipment(recentlyHit, looting);
        for (int i = 0; i < pack.getSizeInventory(); i++) {
            ItemStack s = pack.removeStackFromSlot(i);
            if (!s.isEmpty()) entityDropItem(s, 0f);
        }
    }

    @Override
    protected RawAnimation baseAnimation(AnimationState<? extends Bug> state) {
        return hanging() ? CLING : super.baseAnimation(state);
    }

    public boolean full() {
        return dataManager.get(FULL);
    }

    @Override
    public void addAdditionalSaveData(NBTTagCompound tag) {
        super.addAdditionalSaveData(tag);
        tag.setBoolean("Hanging", hanging());
        tag.setInteger("Refill", refill);
        NonNullList<ItemStack> items = NonNullList.withSize(pack.getSizeInventory(), ItemStack.EMPTY);
        for (int i = 0; i < items.size(); i++) items.set(i, pack.getStackInSlot(i));
        NBTTagCompound t = new NBTTagCompound();
        net.minecraft.inventory.ItemStackHelper.saveAllItems(t, items);
        tag.setTag("Pack", t);
    }

    @Override
    public void readAdditionalSaveData(NBTTagCompound tag) {
        super.readAdditionalSaveData(tag);
        setHanging(tag.getBoolean("Hanging"));
        refill = tag.getInteger("Refill");
        dataManager.set(FULL, refill == 0);
        NonNullList<ItemStack> items = NonNullList.withSize(pack.getSizeInventory(), ItemStack.EMPTY);
        net.minecraft.inventory.ItemStackHelper.loadAllItems(tag.getCompoundTag("Pack"), items);
        for (int i = 0; i < items.size(); i++) pack.setInventorySlotContents(i, items.get(i));
    }
}
