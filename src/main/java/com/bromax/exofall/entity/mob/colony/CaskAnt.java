package com.bromax.exofall.entity.mob.colony;

import com.bromax.exofall.entity.mob.Bug;
import com.bromax.exofall.entity.mob.BugSounds;
import com.bromax.exofall.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;

/**
 * Passive living larder: hangs from ceilings with a belly full of nectar. A glass bottle takes a Cask Nectar (it
 * refills in 5 minutes). Tamed, it comes down and carries 27 slots for its owner (sneak + empty hand).
 */
public class CaskAnt extends Bug {
    private static final EntityDataAccessor<Boolean> HANGING = SynchedEntityData.defineId(CaskAnt.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> FULL = SynchedEntityData.defineId(CaskAnt.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation CLING = RawAnimation.begin().thenLoop("misc.cling");
    private static final BugSounds SOUNDS = BugSounds.of(null, SoundEvents.HONEY_BLOCK_HIT, SoundEvents.HONEY_BLOCK_BREAK, SoundEvents.SPIDER_STEP, 0.9f);
    static final int REFILL = 6000, MAX_CEILING = 20;

    private final SimpleContainer pack = new SimpleContainer(27);
    private int refill;

    public CaskAnt(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 4;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attrs(30, 1, 2, 0.2);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(HANGING, false);
        this.entityData.define(FULL, true);
    }

    public boolean hanging() {
        return entityData.get(HANGING);
    }

    private void setHanging(boolean h) {
        entityData.set(HANGING, h);
        setNoGravity(h);
    }

    public SimpleContainer pack() {
        return pack;
    }

    @Override
    protected BugSounds sounds() {
        return SOUNDS;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new PanicGoal(this, 1.3));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7) {
            @Override public boolean canUse() { return !hanging() && super.canUse(); }
        });
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data, @org.jetbrains.annotations.Nullable net.minecraft.nbt.CompoundTag tag) {
        SpawnGroupData d = super.finalizeSpawn(level, difficulty, reason, data, tag);
        BlockPos p = blockPosition();
        for (int i = 1; i <= MAX_CEILING; i++) {
            BlockPos q = p.above(i);
            BlockState s = level.getBlockState(q);
            if (s.isFaceSturdy(level, q, Direction.DOWN)) {
                if (i >= 3) {
                    moveTo(getX(), q.getY() - getBbHeight(), getZ());
                    setHanging(true);
                }
                break;
            }
            if (!s.getCollisionShape(level, q).isEmpty()) break;
        }
        return d;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (refill > 0 && --refill == 0) entityData.set(FULL, true);
        if (hanging()) {
            setDeltaMovement(Vec3.ZERO);
            if (isTamedPet() || !level().getBlockState(BlockPos.containing(getX(), getBoundingBox().maxY + 0.1, getZ())).isSolid()) setHanging(false);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && hanging() && !level().isClientSide) setHanging(false);
        return hit;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Items.GLASS_BOTTLE) && entityData.get(FULL) && !isBaby()) {
            if (!level().isClientSide) {
                entityData.set(FULL, false);
                refill = REFILL;
                playSound(SoundEvents.BOTTLE_FILL, 1.0f, 0.8f);
                player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, new ItemStack(ModItems.CASK_NECTAR.get())));
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (isTamedPet() && held.isEmpty() && player.isShiftKeyDown() && hand == InteractionHand.MAIN_HAND
                && (petState().owner == null || petState().owner.equals(player.getUUID()))) {
            if (!level().isClientSide) {
                player.openMenu(new SimpleMenuProvider((id, inv, p) -> new ChestMenu(net.minecraft.world.inventory.MenuType.GENERIC_9x3, id, inv, pack, 3) {
                    @Override public boolean stillValid(Player who) { return CaskAnt.this.isAlive() && who.distanceToSqr(CaskAnt.this) < 64; }
                }, Component.translatable("container.exofall.cask_ant", getDisplayName())));
                playSound(SoundEvents.BUNDLE_INSERT, 1.0f, 0.8f);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        for (int i = 0; i < pack.getContainerSize(); i++) {
            ItemStack s = pack.removeItemNoUpdate(i);
            if (!s.isEmpty()) spawnAtLocation(s);
        }
    }

    @Override
    protected RawAnimation baseAnimation(AnimationState<? extends Bug> state) {
        return hanging() ? CLING : super.baseAnimation(state);
    }

    public boolean full() {
        return entityData.get(FULL);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Hanging", hanging());
        tag.putInt("Refill", refill);
        NonNullList<ItemStack> items = NonNullList.withSize(pack.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < items.size(); i++) items.set(i, pack.getItem(i));
        CompoundTag t = new CompoundTag();
        ContainerHelper.saveAllItems(t, items);
        tag.put("Pack", t);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setHanging(tag.getBoolean("Hanging"));
        refill = tag.getInt("Refill");
        entityData.set(FULL, refill == 0);
        NonNullList<ItemStack> items = NonNullList.withSize(pack.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag.getCompound("Pack"), items);
        for (int i = 0; i < items.size(); i++) pack.setItem(i, items.get(i));
    }
}
