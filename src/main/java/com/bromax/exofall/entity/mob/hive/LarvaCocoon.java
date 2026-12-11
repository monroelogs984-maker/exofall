package com.bromax.exofall.entity.mob.hive;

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
import com.bromax.exofall.entity.mob.HiveMob;
import com.bromax.exofall.registry.ModEntities;



/**
 * A wax-silk cocoon stuck to the hive floor. While a player is within 24 blocks it ripens (2 min)
 * and twitches faster; then it hatches a Combwasp (or, 1 in 5, a Stinger), unless 8 or more hive
 * fighters are already nearby. Break it before then.
 */
public class LarvaCocoon extends Bug implements IMob, HiveMob {
    private static final DataParameter<Integer> RIPENESS = EntityDataManager.createKey(LarvaCocoon.class, DataSerializers.VARINT);
    private static final RawAnimation SHAKE = RawAnimation.begin().thenPlay("misc.shake");
    private static final BugSounds SOUNDS = new BugSounds(null, SoundEvents.BLOCK_SLIME_HIT, SoundEvents.BLOCK_SLIME_BREAK, null, 0.9f, 1f);

    static final int HATCH_TICKS = 2400, CROWDED = 8;

    public LarvaCocoon(World level) {
        super(level);
        this.xpReward = 2;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attrs(30, 0, 2, 0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.dataManager.register(RIPENESS, 0);
    }

    /** Sets how ripe the cocoon is (0..1); the Waxen Queen lays nearly ripe ones. */
    public void setRipeness(float f) {
        dataManager.set(RIPENESS, (int) (MathHelper.clamp(f, 0f, 1f) * HATCH_TICKS));
    }

    public float ripeness() {
        return dataManager.get(RIPENESS) / (float) HATCH_TICKS;
    }

    @Override
    public boolean defendsHive() {
        return false;
    }

    @Override
    protected BugSounds sounds() {
        return SOUNDS;
    }

    @Override
    protected void registerGoals() {}

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void collideWithEntity(Entity entity) {}

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (ticksExisted % 20 != 0 || !(level() instanceof World)) return;
        if (!((World) (level())).isAnyPlayerWithinRangeAt(getX(), getY(), getZ(), 24)) return;
        int r = dataManager.get(RIPENESS) + 20;
        if (r >= HATCH_TICKS) {
            int fighters = E.getEntitiesOfClass(((World) (level())), EntityLiving.class, getBoundingBox().grow(16), e -> e instanceof HiveMob && ((HiveMob) (e)).defendsHive()).size();
            if (fighters >= CROWDED) {
                r = HATCH_TICKS - 600;
            } else {
                hatch(((World) (level())));
                return;
            }
        }
        dataManager.set(RIPENESS, r);
        if (r > HATCH_TICKS * 0.75 && random.nextInt(3) == 0) triggerAnim("action", "shake");
    }

    private void hatch(World sl) {
        EntityType<? extends EntityLiving> kind = random.nextInt(5) == 0 ? ModEntities.STINGER.get() : ModEntities.COMBWASP.get();
        EntityLiving young = kind.create(sl);
        if (young != null) {
            E.moveTo(young, getX(), getY() + 0.5, getZ(), random.nextFloat() * 360, 0);
            young.onInitialSpawn(sl.getDifficultyForLocation(blockPosition()), null);
            sl.spawnEntity(young);
        }
        E.sendParticles(sl, com.bromax.exofall.entity.boss.BossGlob.itemParticle(com.bromax.exofall.entity.boss.BossGlob.HONEYCOMB), getX(), getY() + 0.7, getZ(), 24, 0.3, 0.4, 0.3, 0.08);
        playSound(SoundEvents.ENTITY_CHICKEN_EGG, 1.0f, 0.8f);
        discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt) {
            triggerAnim("action", "shake");
            HiveMob.alarm(this, source);
        }
        return hurt;
    }

    @Override
    protected double animationSpeed() {
        return 1 + ripeness() * 2.5;
    }

    @Override
    protected void addTriggers(AnimationController<Bug> action) {
        action.triggerableAnim("shake", SHAKE);
    }

    @Override
    public void addAdditionalSaveData(NBTTagCompound tag) {
        super.addAdditionalSaveData(tag);
        tag.setInteger("Ripeness", dataManager.get(RIPENESS));
    }

    @Override
    public void readAdditionalSaveData(NBTTagCompound tag) {
        super.readAdditionalSaveData(tag);
        dataManager.set(RIPENESS, tag.getInteger("Ripeness"));
    }
}
