package com.bromax.exofall.port;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;

import javax.annotation.Nullable;

/** 1.20's damageSources() factory names. */
public final class ExoDamage {
    public static DamageSource mobAttack(EntityLivingBase mob) { return DamageSource.causeMobDamage(mob); }
    public static DamageSource playerAttack(EntityPlayer p) { return DamageSource.causePlayerDamage(p); }
    public static DamageSource thrown(Entity projectile, @Nullable Entity owner) { return DamageSource.causeThrownDamage(projectile, owner); }
    public static DamageSource mobProjectile(Entity projectile, @Nullable EntityLivingBase owner) { return new EntityDamageSourceIndirect("mob", projectile, owner).setProjectile(); }
    public static DamageSource indirectMagic(Entity source, @Nullable Entity owner) { return DamageSource.causeIndirectMagicDamage(source, owner); }
    public static DamageSource magic() { return DamageSource.MAGIC; }
    public static DamageSource generic() { return DamageSource.GENERIC; }
    public static DamageSource fall() { return DamageSource.FALL; }
    public static DamageSource drown() { return DamageSource.DROWN; }
    public static DamageSource inWall() { return DamageSource.IN_WALL; }
    public static DamageSource cactus() { return DamageSource.CACTUS; }
    public static DamageSource wither() { return DamageSource.WITHER; }
    public static DamageSource fellOutOfWorld() { return DamageSource.OUT_OF_WORLD; }
    public static DamageSource sting(EntityLivingBase mob) { return DamageSource.causeMobDamage(mob); }
    public static DamageSource explosion(@Nullable Entity source, @Nullable Entity owner) {
        return owner instanceof EntityLivingBase ? DamageSource.causeExplosionDamage((EntityLivingBase) owner) : DamageSource.causeExplosionDamage((EntityLivingBase) null);
    }

    private ExoDamage() {}
}
