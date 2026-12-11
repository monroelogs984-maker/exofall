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
import com.bromax.exofall.entity.mob.FlyingBug;
import com.bromax.exofall.entity.mob.HiveMob;



/**
 * Hive healer. Never attacks; keeps away from players and flies to the most hurt hive mob (or
 * cocoon) within 16 blocks, feeding it wax: +3 health a second with sparkles and a slurp. Kill her
 * first. Visible by the glowing wax drop she carries.
 */
public class Nursemaid extends FlyingBug implements IMob, HiveMob {
    private static final RawAnimation TEND = RawAnimation.begin().thenPlay("attack.tend");
    private static final BugSounds SOUNDS = new BugSounds(SoundEvents.ENTITY_PARROT_FLY, SoundEvents.ENTITY_PARROT_HURT, SoundEvents.ENTITY_PARROT_DEATH, null, 1.1f, 0.6f);

    static final float HEAL = 5;
    static final double RANGE = 16;

    public Nursemaid(World level) {
        super(level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return flyingAttrs(34, 0, 0, 0.6);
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
    protected void registerGoals() {
        tasks.addTask(1, new AvoidEntityGoal<>(this, EntityPlayer.class, e -> !isTamedPet(), 6, 1.0, 1.4, EntitySelectors.CAN_AI_TARGET::test));
        tasks.addTask(2, new TendGoal());
        tasks.addTask(6, new WaterAvoidingRandomFlyingGoal(this, 1.0));
    }

    @Override
    protected void addTriggers(AnimationController<Bug> action) {
        action.triggerableAnim("tend", TEND);
    }

    class TendGoal extends Goal implements com.bromax.exofall.entity.mob.pet.WildOnly {
        @Nullable private EntityLivingBase patient;
        private int ticks, searchDelay;

        TendGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--searchDelay > 0) return false;   // goals are polled every other tick, so count calls
            searchDelay = 10;
            patient = E.getEntitiesOfClass(level(), EntityLivingBase.class, getBoundingBox().grow(RANGE),
                            e -> e instanceof HiveMob && e != Nursemaid.this && E.isAlive(e) && e.getHealth() < e.getMaxHealth())
                    .stream().min(Comparator.comparingDouble(e -> e.getHealth() / e.getMaxHealth())).orElse(null);
            return patient != null;
        }

        @Override
        public boolean canContinueToUse() {
            return patient != null && E.isAlive(patient) && patient.getHealth() < patient.getMaxHealth() && ticks < 400;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void tick() {
            if (patient == null) return;
            ticks++;
            getLookControl().setLookAt(patient, 30, 30);
            if (distanceTo(patient) > 2.5) {
                getMoveControl().setWantedPosition(E.getX(patient), E.getY(patient) + E.getBbHeight(patient) + 0.8, E.getZ(patient), 1.0);
            } else if (ticks % 10 == 0 && level() instanceof World) {
                patient.heal(HEAL);
                triggerAnim("action", "tend");
                playSound(SoundEvents.ENTITY_GENERIC_DRINK, 0.8f, 1.3f);
                E.sendParticles(((World) (level())), EnumParticleTypes.VILLAGER_HAPPY, E.getX(patient), E.getY(patient) + E.getBbHeight(patient) * 0.6, E.getZ(patient),
                        6, 0.4, 0.4, 0.4, 0);
            }
        }
    }
}
