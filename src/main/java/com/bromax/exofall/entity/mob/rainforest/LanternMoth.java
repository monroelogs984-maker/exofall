package com.bromax.exofall.entity.mob.rainforest;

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
import com.bromax.exofall.entity.mob.BugSounds;
import com.bromax.exofall.entity.mob.FlyingBug;



/** Harmless glowing moth. Flies to any player holding a light (torch, lantern, glowing block) and circles it, shedding glow dust. */
public class LanternMoth extends FlyingBug {
    private static final BugSounds SOUNDS = new BugSounds(null, SoundEvents.ENTITY_BAT_HURT, SoundEvents.ENTITY_BAT_DEATH, null, 1.4f, 0.5f);

    public LanternMoth(World level) {
        super(level);
        this.xpReward = 1;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return flyingAttrs(8, 0, 0, 0.5);
    }

    static boolean isLight(ItemStack stack) {
        return stack.getItem() instanceof net.minecraft.item.ItemBlock && ((net.minecraft.item.ItemBlock) (stack.getItem())).getBlock().getDefaultState().getLightValue() > 0;
    }

    static boolean holdsLight(EntityPlayer p) {
        return isLight(p.getHeldItemMainhand()) || isLight(p.getHeldItemOffhand());
    }

    @Override
    protected BugSounds sounds() {
        return SOUNDS;
    }

    @Override
    protected void registerGoals() {
        tasks.addTask(2, new SeekLightGoal());
        tasks.addTask(6, new WaterAvoidingRandomFlyingGoal(this, 1.0));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (ticksExisted % 15 == 0 && level() instanceof World) {
            E.sendParticles(((World) (level())), EnumParticleTypes.SPELL_INSTANT, getX(), getY() + 0.4, getZ(), 1, 0.3, 0.2, 0.3, 0);
        }
    }

    class SeekLightGoal extends Goal {
        @Nullable private EntityPlayer player;
        private float angle;
        private int searchDelay;

        SeekLightGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (--searchDelay > 0) return false;
            searchDelay = 5;
            player = E.getNearestPlayer(level(), getX(), getY(), getZ(), 24,
                    e -> EntitySelectors.NOT_SPECTATING.apply(e) && e instanceof EntityPlayer && holdsLight(((EntityPlayer) (e))));
            return player != null;
        }

        @Override
        public boolean canContinueToUse() {
            return player != null && E.isAlive(player) && holdsLight(player) && distanceToSqr(player) < 32 * 32;
        }

        @Override
        public void start() {
            angle = random.nextFloat() * 6.28f;
        }

        @Override
        public void tick() {
            if (player == null) return;
            angle += 0.24f;   // ticked every other tick
            Vec3d c = E.getEyePosition(player);
            getMoveControl().setWantedPosition(c.x + Math.cos(angle) * 2.5, c.y + Math.sin(angle * 0.7) * 0.6, c.z + Math.sin(angle) * 2.5, 1.0);
        }
    }
}
