package com.bromax.exofall.port;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * 1.20 entity calls on 1.12 entities that are not Exofall's own (players, vanilla mobs): {@code target.getX()}
 * becomes {@code E.getX(target)}. Exofall's own bases (Bug, projectiles) have these as instance methods.
 */
public final class E {
    public static World level(Entity e) { return e.world; }
    public static double getX(Entity e) { return e.posX; }
    public static double getY(Entity e) { return e.posY; }
    public static double getZ(Entity e) { return e.posZ; }
    public static double getEyeY(Entity e) { return e.posY + e.getEyeHeight(); }
    public static double getY(Entity e, double fraction) { return e.posY + e.height * fraction; }
    public static Vec3d position(Entity e) { return new Vec3d(e.posX, e.posY, e.posZ); }
    public static Vec3d getEyePosition(Entity e) { return new Vec3d(e.posX, e.posY + e.getEyeHeight(), e.posZ); }
    public static BlockPos blockPosition(Entity e) { return new BlockPos(e); }
    public static Vec3d getDeltaMovement(Entity e) { return new Vec3d(e.motionX, e.motionY, e.motionZ); }
    public static void setDeltaMovement(Entity e, Vec3d v) { e.motionX = v.x; e.motionY = v.y; e.motionZ = v.z; e.velocityChanged = true; }
    public static void setDeltaMovement(Entity e, double x, double y, double z) { e.motionX = x; e.motionY = y; e.motionZ = z; e.velocityChanged = true; }
    public static void push(Entity e, double x, double y, double z) { e.motionX += x; e.motionY += y; e.motionZ += z; e.isAirBorne = true; e.velocityChanged = true; }
    public static double distanceToSqr(Entity e, Entity o) { return e.getDistanceSq(o); }
    public static double distanceToSqr(Entity e, Vec3d v) { return e.getDistanceSq(v.x, v.y, v.z); }
    public static double distanceToSqr(Entity e, double x, double y, double z) { return e.getDistanceSq(x, y, z); }
    public static double distanceToSqr(Vec3d a, Vec3d b) { return a.squareDistanceTo(b); }
    public static float distanceTo(Entity e, Entity o) { return e.getDistance(o); }
    public static AxisAlignedBB getBoundingBox(Entity e) { return e.getEntityBoundingBox(); }
    public static float getBbWidth(Entity e) { return e.width; }
    public static float getBbHeight(Entity e) { return e.height; }
    public static boolean isAlive(Entity e) { return e.isEntityAlive(); }
    public static void discard(Entity e) { e.setDead(); }
    public static boolean hurt(Entity e, DamageSource s, float amount) { return e.attackEntityFrom(s, amount); }
    public static float getYRot(Entity e) { return e.rotationYaw; }
    public static float getXRot(Entity e) { return e.rotationPitch; }
    public static void setYRot(Entity e, float yaw) { e.rotationYaw = yaw; }
    public static int getId(Entity e) { return e.getEntityId(); }
    public static UUID getUUID(Entity e) { return e.getUniqueID(); }
    public static boolean onGround(Entity e) { return e.onGround; }
    public static boolean isSpectator(Entity e) { return e instanceof EntityPlayer && ((EntityPlayer) e).isSpectator(); }
    public static boolean isCreative(Entity e) { return e instanceof EntityPlayer && ((EntityPlayer) e).isCreative(); }
    public static boolean isPushable(Entity e) { return e.canBePushed(); }
    public static boolean isInvulnerableTo(Entity e, DamageSource s) { return e.isEntityInvulnerable(s); }
    public static boolean addEffect(EntityLivingBase e, PotionEffect p) { e.addPotionEffect(p); return true; }
    public static boolean hasEffect(EntityLivingBase e, Potion p) { return e.isPotionActive(p); }
    public static void removeEffect(EntityLivingBase e, Potion p) { e.removePotionEffect(p); }
    @Nullable public static EntityLivingBase getTarget(EntityLiving e) { return e.getAttackTarget(); }
    public static void setTarget(EntityLiving e, @Nullable EntityLivingBase t) { e.setAttackTarget(t); }
    public static boolean hasLineOfSight(EntityLivingBase e, Entity o) { return e.canEntityBeSeen(o); }
    public static void moveTo(Entity e, double x, double y, double z, float yaw, float pitch) { e.setLocationAndAngles(x, y, z, yaw, pitch); }
    public static void moveTo(Entity e, double x, double y, double z) { e.setPosition(x, y, z); }
    public static void setPos(Entity e, double x, double y, double z) { e.setPosition(x, y, z); }
    public static void teleportTo(Entity e, double x, double y, double z) { e.setPositionAndUpdate(x, y, z); }

    public static EntityType<?> getType(Entity e) { return EntityType.of(e.getClass()); }
    public static java.util.Random getRandom(Entity e) { return e instanceof EntityLivingBase ? ((EntityLivingBase) e).getRNG() : e.world.rand; }
    public static boolean isBaby(EntityLivingBase e) { return e.isChild(); }
    public static net.minecraft.block.state.IBlockState getBlockStateOn(Entity e) { return e.world.getBlockState(new BlockPos(e.posX, e.posY - 0.2, e.posZ)); }
    public static net.minecraft.entity.item.EntityItem spawnAtLocation(Entity e, net.minecraft.item.ItemStack s) { return e.entityDropItem(s, 0f); }
    public static Vec3d getLookAngle(Entity e) { return e.getLookVec(); }
    public static com.bromax.exofall.port.ai.Navigation getNavigation(EntityLiving e) { return new com.bromax.exofall.port.ai.Navigation(e.getNavigator()); }
    public static com.bromax.exofall.port.ai.LookControl getLookControl(EntityLiving e) { return new com.bromax.exofall.port.ai.LookControl(e.getLookHelper()); }
    public static com.bromax.exofall.port.ai.MoveControl getMoveControl(EntityLiving e) { return new com.bromax.exofall.port.ai.MoveControl(e.getMoveHelper()); }
    public static void setPersistenceRequired(EntityLiving e) { e.enablePersistence(); }
    public static boolean canAttack(EntityLivingBase e, EntityLivingBase t) { return t != null && t.isEntityAlive() && !(t instanceof EntityPlayer && (((EntityPlayer) t).isCreative() || ((EntityPlayer) t).isSpectator())); }
    @Nullable public static net.minecraft.entity.ai.attributes.IAttributeInstance getAttribute(EntityLivingBase e, net.minecraft.entity.ai.attributes.IAttribute a) { return e.getEntityAttribute(a); }
    public static double getAttributeValue(EntityLivingBase e, net.minecraft.entity.ai.attributes.IAttribute a) { return e.getEntityAttribute(a).getAttributeValue(); }
    public static float getYHeadRot(EntityLivingBase e) { return e.rotationYawHead; }

    public static <T extends Entity> List<T> getEntitiesOfClass(World w, Class<T> cls, AxisAlignedBB box, Predicate<? super T> filter) {
        return w.getEntitiesWithinAABB(cls, box, t -> filter.test(t));
    }

    public static <T extends Entity> List<T> getEntitiesOfClass(World w, Class<T> cls, AxisAlignedBB box) {
        return w.getEntitiesWithinAABB(cls, box);
    }

    @Nullable
    public static EntityPlayer getNearestPlayer(World w, Entity e, double range) {
        return w.getClosestPlayerToEntity(e, range);
    }

    @Nullable
    public static EntityPlayer getNearestPlayer(World w, double x, double y, double z, double range, @Nullable Predicate<Entity> filter) {
        return w.getClosestPlayer(x, y, z, range, filter == null ? e -> true : e -> filter.test(e));
    }

    public static boolean addEffect(EntityLivingBase e, PotionEffect p, @Nullable Entity source) { e.addPotionEffect(p); return true; }
    public static void setPos(Entity e, Vec3d v) { e.setPosition(v.x, v.y, v.z); }

    public static int sendParticles(World w, Particle p, double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
        p.send(w, x, y, z, count, dx, dy, dz, speed);
        return count;
    }

    @Nullable
    public static <T extends Entity> T nearest(List<T> list, Entity from) {
        T best = null;
        double bd = Double.MAX_VALUE;
        for (T e : list) {
            double d = e.getDistanceSq(from);
            if (d < bd) { bd = d; best = e; }
        }
        return best;
    }

    public static net.minecraft.item.ItemStack copyWithCount(net.minecraft.item.ItemStack s, int n) {
        net.minecraft.item.ItemStack c = s.copy();
        c.setCount(n);
        return c;
    }

    /** Level.playSound(null, entity, ...): heard by everyone near the entity. */
    public static void playSound(Entity e, net.minecraft.util.SoundEvent sound, net.minecraft.util.SoundCategory cat, float vol, float pitch) {
        e.world.playSound(null, e.posX, e.posY, e.posZ, sound, cat, vol, pitch);
    }

    /** The block as an item stack (meta included), for ore-dictionary checks and names. */
    public static net.minecraft.item.ItemStack asStack(net.minecraft.block.state.IBlockState s) {
        net.minecraft.item.Item item = net.minecraft.item.Item.getItemFromBlock(s.getBlock());
        if (item == net.minecraft.init.Items.AIR) return net.minecraft.item.ItemStack.EMPTY;
        return new net.minecraft.item.ItemStack(item, 1, s.getBlock().damageDropped(s));
    }

    /** 1.20 #forge:ores stand-in: the first "ore*" ore-dictionary name of the block, or null. */
    @Nullable
    public static String oreName(net.minecraft.block.state.IBlockState s) {
        if (s.getMaterial() == net.minecraft.block.material.Material.AIR) return null;
        net.minecraft.item.ItemStack st = asStack(s);
        if (st.isEmpty()) return null;
        for (int id : net.minecraftforge.oredict.OreDictionary.getOreIDs(st)) {
            String n = net.minecraftforge.oredict.OreDictionary.getOreName(id);
            if (n.startsWith("ore")) return n;
        }
        return null;
    }

    /** A block's name, translated on the client. */
    public static net.minecraft.util.text.ITextComponent blockName(net.minecraft.block.state.IBlockState s) {
        net.minecraft.item.ItemStack st = asStack(s);
        return new net.minecraft.util.text.TextComponentTranslation(st.isEmpty() ? s.getBlock().getUnlocalizedName() + ".name" : st.getUnlocalizedName() + ".name");
    }

    /** 1.20 "collision shape not empty". */
    public static boolean hasCollision(net.minecraft.block.state.IBlockState s, net.minecraft.world.IBlockAccess w, BlockPos p) {
        AxisAlignedBB bb = s.getCollisionBoundingBox(w, p);
        return bb != null && bb != net.minecraft.block.Block.NULL_AABB;
    }

    /** Smoke that drives off Bloodgnats: 1.12.2 has no campfires, so fire and lit furnaces count. */
    public static boolean isSmoky(net.minecraft.block.state.IBlockState s) {
        return s.getBlock() == net.minecraft.init.Blocks.FIRE || s.getBlock() == net.minecraft.init.Blocks.LIT_FURNACE;
    }

    /** ServerLevel.sendParticles; no-op on the client. */
    public static int sendParticles(World w, EnumParticleTypes type, double x, double y, double z, int count,
                                    double dx, double dy, double dz, double speed, int... args) {
        if (w instanceof WorldServer) ((WorldServer) w).spawnParticle(type, x, y, z, count, dx, dy, dz, speed, args);
        return count;
    }

    public static boolean addFreshEntity(World w, Entity e) {
        return w.spawnEntity(e);
    }

    private E() {}
}
