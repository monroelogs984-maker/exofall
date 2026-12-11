package com.bromax.exofall.entity.boss;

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
import net.minecraft.util.math.RayTraceResult;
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



/** A lobbed glob (bog mud, queen's wax): damage plus a lingering effect. Drawn as its item. */
public class BossGlob extends com.bromax.exofall.entity.ExoThrowable {
    /** 1.12.2 stand-ins for the 1.20 look items (mud, honeycomb). */
    public static final ItemStack MUD = new ItemStack(net.minecraft.init.Blocks.SOUL_SAND);
    public static final ItemStack HONEYCOMB = new ItemStack(net.minecraft.init.Blocks.STAINED_HARDENED_CLAY, 1, 1);

    private float damage = 6;
    @Nullable private Potion effect;
    private int effectTicks, effectAmp;

    public BossGlob(World level) {
        super(level);
    }

    public static BossGlob shoot(ExofallBoss owner, ItemStack look, float damage, @Nullable Potion effect, int ticks, int amp) {
        BossGlob g = new BossGlob(owner.world);
        g.setOwner(owner);
        g.setItem(look);
        g.damage = damage;
        g.effect = effect;
        g.effectTicks = ticks;
        g.effectAmp = amp;
        return g;
    }

    @Override
    protected ItemStack getDefaultItem() {
        return MUD;
    }

    @Override
    protected float getGravity() {
        return 0.04f;
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        return super.canHitEntity(e) && !(e instanceof Bug) && !(e instanceof WrathSegment);
    }

    @Override
    protected void onHitEntity(RayTraceResult hit) {
        Entity owner = getOwner();
        if (hit.entityHit instanceof EntityLivingBase) {
            EntityLivingBase t = (EntityLivingBase) hit.entityHit;
            t.attackEntityFrom(ExoDamage.mobProjectile(this, owner instanceof EntityLivingBase ? (EntityLivingBase) owner : null), damage);
            if (effect != null) t.addPotionEffect(new PotionEffect(effect, effectTicks, effectAmp));
        }
    }

    @Override
    protected void onHit(RayTraceResult result) {
        world.setEntityState(this, (byte) 3);
        discard();
    }

    @Override
    public void handleStatusUpdate(byte id) {
        if (id == 3) {
            com.bromax.exofall.port.Particle p = itemParticle(getItem());
            for (int i = 0; i < 10; i++) {
                p.add(world, posX, posY, posZ, (rand.nextDouble() - 0.5) * 0.3, rand.nextDouble() * 0.25, (rand.nextDouble() - 0.5) * 0.3);
            }
        } else {
            super.handleStatusUpdate(id);
        }
    }

    public static com.bromax.exofall.port.Particle itemParticle(ItemStack s) {
        return new com.bromax.exofall.port.Particle(EnumParticleTypes.ITEM_CRACK, Item.getIdFromItem(s.getItem()), s.getMetadata());
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (ticksExisted > 100 && !world.isRemote) discard();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setFloat("Damage", damage);
        if (effect != null) {
            tag.setString("Effect", String.valueOf(Potion.REGISTRY.getNameForObject(effect)));
            tag.setInteger("EffectTicks", effectTicks);
            tag.setInteger("EffectAmp", effectAmp);
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        damage = tag.getFloat("Damage");
        if (tag.hasKey("Effect")) {
            effect = Potion.getPotionFromResourceLocation(tag.getString("Effect"));
            effectTicks = tag.getInteger("EffectTicks");
            effectAmp = tag.getInteger("EffectAmp");
        }
    }
}
