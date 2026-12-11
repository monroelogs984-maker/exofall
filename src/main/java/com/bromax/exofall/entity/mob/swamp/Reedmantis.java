package com.bromax.exofall.entity.mob.swamp;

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
import com.bromax.exofall.entity.mob.AmbushMantis;
import com.bromax.exofall.entity.mob.BugSounds;
import com.bromax.exofall.entity.mob.Mudgrub;
import com.bromax.exofall.registry.ModBlocks;



/** Swamp meteor mantis: hides in Sapcane; the reeds rustle and shed bits before it lunges. Eats Mudgrubs. */
public class Reedmantis extends AmbushMantis {
    private static final BugSounds SOUNDS = BugSounds.of(null, SoundEvents.ENTITY_SILVERFISH_HURT, SoundEvents.ENTITY_SILVERFISH_DEATH,
            SoundEvents.ENTITY_SPIDER_STEP, 0.8f);

    public Reedmantis(World level) {
        super(level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attrs(60, 18, 4, 0.3);
    }

    @Override
    protected BugSounds sounds() {
        return SOUNDS;
    }

    @Override
    protected boolean isCover(IBlockState state) {
        return state.getBlock() == ModBlocks.SAPCANE.get();
    }

    @Override
    protected void tell(World level, BlockPos at) {
        E.sendParticles(level, Particle.block(ModBlocks.SAPCANE.get().getDefaultState()),
                getX(), getY() + 1.2, getZ(), 18, 0.5, 0.7, 0.5, 0.05);
        level.playSound(null, at, SoundEvents.BLOCK_WOOD_BUTTON_CLICK_OFF, SoundCategory.HOSTILE, 1.2f, 0.7f);
        level.playSound(null, at, SoundEvents.BLOCK_GRASS_BREAK, SoundCategory.HOSTILE, 1.0f, 0.8f);
    }

    @Override
    protected boolean isPrey(EntityLivingBase e) {
        return e instanceof Mudgrub;
    }
}
