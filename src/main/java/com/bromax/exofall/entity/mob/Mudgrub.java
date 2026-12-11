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
import com.bromax.exofall.registry.ModTags;



/**
 * Swamp meteor prey: a slow, harmless larva that rummages in the mud. Glasswings and Bloodgnats
 * hunt it. Players can breed it with Sapcane (what it is farmed for is not decided yet).
 */
public class Mudgrub extends EntityAnimal implements GeoEntity, com.bromax.exofall.entity.mob.pet.Pet {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("misc.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("move.walk");

    private final AnimationFactory cache = GeoEntity.createInstanceCache(this);
    private final com.bromax.exofall.entity.mob.pet.PetState petState = new com.bromax.exofall.entity.mob.pet.PetState();

    public Mudgrub(World level) {
        super(level);
        setSize(1.0F, 0.9F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Bug.createMobAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.MOVEMENT_SPEED, 0.15);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        createAttributes().applyTo(this);
    }

    @Override
    public float getEyeHeight() {
        return isChild() ? 0.3F : 0.6F;
    }

    private static Item sapcane() {
        return Item.getItemFromBlock(ModBlocks.SAPCANE.get());
    }

    /** Spawns on meteor soil, mud or moss at any light level (meteor interiors are dim), never under open sky. */
    @Override
    public boolean getCanSpawnHere() {
        BlockPos p = new BlockPos(posX, getEntityBoundingBox().minY, posZ);
        if (world.getBiome(p) instanceof com.bromax.exofall.registry.ModBiomes.MeteorBiome && world.canSeeSky(p)) return false;
        IBlockState below = world.getBlockState(p.down());
        return ModTags.ALIEN_SOIL.contains(below.getBlock()) || below == Palette.MUD || below == Palette.MOSS_BLOCK || below.getBlock() == Blocks.GRASS;
    }

    @Override
    public boolean isCreatureType(EnumCreatureType type, boolean forSpawnCount) {
        if (petState.tamed && forSpawnCount) return false;
        return type == EnumCreatureType.CREATURE;
    }

    @Override
    protected void initEntityAI() {
        tasks.addTask(0, new FloatGoal(this));
        tasks.addTask(1, new PanicGoal(this, 1.6));
        tasks.addTask(2, new net.minecraft.entity.ai.EntityAIMate(this, 1.0));
        tasks.addTask(3, new TemptGoal(this, 1.1, sapcane(), false));
        tasks.addTask(4, new net.minecraft.entity.ai.EntityAIFollowParent(this, 1.1));
        tasks.addTask(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        tasks.addTask(6, new LookAtPlayerGoal(this, EntityPlayer.class, 6));
        tasks.addTask(7, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return stack.getItem() == sapcane() || stack.getItem() == com.bromax.exofall.registry.ModItems.SAPCANE_CANDY.get();
    }

    // ---- pet: already passive and breedable (vanilla animal breeding); the treat tames it, tamed grubs dig (pet.PetGoals)

    @Override
    public com.bromax.exofall.entity.mob.pet.PetState petState() {
        return petState;
    }

    @Override
    public boolean processInteract(EntityPlayer player, EnumHand hand) {
        InteractionResult r = petState.tamed ? com.bromax.exofall.entity.mob.pet.Pets.ownerInteract(this, this, player, hand)
                : com.bromax.exofall.entity.mob.pet.Pets.interact(this, this, player, hand, isChild());
        if (r != InteractionResult.PASS) return r.consumesAction();
        return super.processInteract(player, hand);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        petState.save(tag);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        petState.load(tag);
    }

    @Override
    protected boolean canDespawn() {
        return !petState.tamed && super.canDespawn();
    }

    @Nullable
    @Override
    public EntityAgeable createChild(EntityAgeable other) {
        Mudgrub baby = new Mudgrub(world);
        if (petState.tamed && other instanceof Mudgrub && ((Mudgrub) other).petState.tamed) {
            baby.petState.tamed = true;
            baby.petState.owner = petState.owner;
            baby.enablePersistence();
        }
        return baby;
    }

    @Override
    protected float getSoundPitch() {
        return 0.6f + rand.nextFloat() * 0.15f;
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_SILVERFISH_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.ENTITY_SILVERFISH_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_SILVERFISH_DEATH; }

    @Override
    protected void playStepSound(BlockPos pos, net.minecraft.block.Block block) {
        playSound(SoundEvents.ENTITY_SMALL_SLIME_SQUISH, 0.15f, 1.2f);
    }

    @Override
    public int getTalkInterval() {
        return 200;
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5,
                state -> state.setAndContinue(state.isMoving() ? WALK : IDLE)));
    }

    @Override
    public AnimationFactory getAnimatableInstanceCache() {
        return cache;
    }
}
