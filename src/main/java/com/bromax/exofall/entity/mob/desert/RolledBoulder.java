package com.bromax.exofall.entity.mob.desert;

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
import com.bromax.exofall.registry.ModEntities;



/** A packed sand-dung ball shoved by a Roller. Rolls straight, falls off edges, shatters on walls or on a hit. */
public class RolledBoulder extends Entity implements GeoEntity {
    private static final RawAnimation ROLL = RawAnimation.begin().thenLoop("misc.idle");
    static final double SPEED = 0.55;
    static final float DAMAGE = 24;
    static final int LIFETIME = 100;

    private final AnimationFactory cache = GeoEntity.createInstanceCache(this);
    private Vec3d dir = Vec3d.ZERO;
    @Nullable private UUID ownerId;
    private int age;

    public RolledBoulder(World level) {
        super(level);
        setSize(0.75F, 0.75F);
    }

    public RolledBoulder(World level, EntityLivingBase owner, Vec3d dir) {
        this(level);
        this.ownerId = owner.getUniqueID();
        this.dir = dir;
        rotationYaw = (float) (MathHelper.atan2(dir.z, dir.x) * (180.0 / Math.PI)) - 90f;
    }

    @Override
    protected void entityInit() {}

    @Nullable
    private EntityLivingBase owner() {
        if (ownerId == null || !(world instanceof net.minecraft.world.WorldServer)) return null;
        Entity e = ((net.minecraft.world.WorldServer) world).getEntityFromUuid(ownerId);
        return e instanceof EntityLivingBase ? (EntityLivingBase) e : null;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (world.isRemote) return;
        motionX = dir.x * SPEED;
        motionY = onGround ? -0.04 : motionY - 0.08;
        motionZ = dir.z * SPEED;
        move(MoverType.SELF, motionX, motionY, motionZ);
        for (EntityLivingBase e : E.getEntitiesOfClass(world, EntityLivingBase.class, getEntityBoundingBox().grow(0.1),
                e -> e.isEntityAlive() && !(e instanceof Roller) && !(e instanceof EntityPlayer && ((EntityPlayer) e).isSpectator()))) {
            EntityLivingBase owner = owner();
            e.attackEntityFrom(ExoDamage.mobProjectile(this, owner), DAMAGE);
            e.knockBack(this, 0.9F, -dir.x, -dir.z);
            shatter();
            return;
        }
        if (collidedHorizontally || ++age > LIFETIME) shatter();
    }

    private void shatter() {
        Particle.block(Palette.PACKED_MUD).send(world, posX, posY + 0.4, posZ, 30, 0.35, 0.35, 0.35, 0.1);
        playSound(SoundEvents.BLOCK_GRAVEL_BREAK, 1.2f, 0.7f);
        setDead();
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (!world.isRemote && !isDead) shatter();
        return true;
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        dir = new Vec3d(tag.getDouble("DirX"), 0, tag.getDouble("DirZ"));
        age = tag.getInteger("Age");
        if (tag.hasUniqueId("Owner")) ownerId = tag.getUniqueId("Owner");
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        tag.setDouble("DirX", dir.x);
        tag.setDouble("DirZ", dir.z);
        tag.setInteger("Age", age);
        if (ownerId != null) tag.setUniqueId("Owner", ownerId);
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 0, state -> state.setAndContinue(ROLL)));
    }

    @Override
    public AnimationFactory getAnimatableInstanceCache() {
        return cache;
    }
}
