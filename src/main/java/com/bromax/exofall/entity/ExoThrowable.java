package com.bromax.exofall.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import javax.annotation.Nullable;

/**
 * 1.20's ThrowableItemProjectile shape over 1.12's EntityThrowable: a synced display item, owner, gravity, an entity
 * filter, and onHitEntity / onHitBlock / onHit instead of one onImpact.
 */
public abstract class ExoThrowable extends EntityThrowable {
    private static final DataParameter<ItemStack> ITEM = EntityDataManager.createKey(ExoThrowable.class, DataSerializers.ITEM_STACK);

    protected ExoThrowable(World world) {
        super(world);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataManager.register(ITEM, ItemStack.EMPTY);
    }

    protected abstract ItemStack getDefaultItem();

    public ItemStack getItem() {
        ItemStack s = dataManager.get(ITEM);
        return s.isEmpty() ? getDefaultItem() : s;
    }

    public void setItem(ItemStack s) {
        dataManager.set(ITEM, s.copy());
    }

    public void setOwner(EntityLivingBase owner) {
        this.thrower = owner;
    }

    @Nullable
    public Entity getOwner() {
        return getThrower();
    }

    protected float getGravity() {
        return 0.03f;
    }

    @Override
    protected final float getGravityVelocity() {
        return getGravity();
    }

    protected boolean canHitEntity(Entity e) {
        return e != getThrower() || ticksExisted >= 5;
    }

    @Override
    protected final void onImpact(RayTraceResult result) {
        if (result.typeOfHit == RayTraceResult.Type.ENTITY && (result.entityHit == null || !canHitEntity(result.entityHit))) return;
        if (world.isRemote) return;
        if (result.typeOfHit == RayTraceResult.Type.ENTITY) onHitEntity(result);
        onHit(result);
    }

    protected void onHitEntity(RayTraceResult hit) {}

    protected void onHit(RayTraceResult result) {}

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        if (!dataManager.get(ITEM).isEmpty()) tag.setTag("Item", dataManager.get(ITEM).writeToNBT(new NBTTagCompound()));
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        if (tag.hasKey("Item")) setItem(new ItemStack(tag.getCompoundTag("Item")));
    }

    public double getX() { return posX; }
    public double getY() { return posY; }
    public double getZ() { return posZ; }
    public Vec3d position() { return new Vec3d(posX, posY, posZ); }
    public void discard() { setDead(); }
}
