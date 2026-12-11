package com.bromax.exofall.config;

import com.bromax.exofall.Exofall;
import com.bromax.exofall.entity.boss.ExofallBoss;
import com.bromax.exofall.entity.mob.pet.Pet;
import com.bromax.exofall.port.Attr;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * The config's mob and boss multipliers. Health: a permanent max-health modifier, refreshed every time the mob loads
 * (so a config change reaches mobs already in the world). Damage: every hit whose attacker is an Exofall mob is scaled,
 * which also covers attacks that don't use the attack-damage attribute. Tamed pets are skipped (they have their own
 * multipliers).
 */
public final class MobScaling {
    public static final ResourceLocation HEALTH = Exofall.id("config_health");

    private static boolean exofall(Entity e) {
        ResourceLocation id = EntityList.getKey(e);
        return id != null && id.getResourceDomain().equals(Exofall.MOD_ID);
    }

    private static boolean tamed(Entity e) {
        return e instanceof Pet && ((Pet) e).isTamedPet();
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || !(event.getEntity() instanceof EntityLiving)) return;
        EntityLiving mob = (EntityLiving) event.getEntity();
        if (!exofall(mob) || tamed(mob)) return;
        IAttributeInstance hp = mob.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH);
        if (hp == null) return;
        double mult = mob instanceof ExofallBoss ? ExofallConfig.BOSS_HEALTH_MULTIPLIER : ExofallConfig.MOB_HEALTH_MULTIPLIER;
        boolean fresh = !Attr.has(hp, HEALTH);
        if (mult == 1.0) {
            Attr.remove(hp, HEALTH);
        } else {
            Attr.replacePermanent(hp, Attr.mod(HEALTH, mult - 1.0, Attr.MULTIPLY_BASE));
            if (fresh && mob.ticksExisted == 0) mob.setHealth(mob.getMaxHealth());   // newly spawned: start full
        }
        if (mob.getHealth() > mob.getMaxHealth()) mob.setHealth(mob.getMaxHealth());
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDamage(LivingHurtEvent event) {
        Entity src = event.getSource().getTrueSource();
        if (!(src instanceof EntityLivingBase) || !exofall(src) || tamed(src)) return;
        double mult = src instanceof ExofallBoss ? ExofallConfig.BOSS_DAMAGE_MULTIPLIER : ExofallConfig.MOB_DAMAGE_MULTIPLIER;
        if (mult != 1.0) event.setAmount((float) (event.getAmount() * mult));
    }

    private MobScaling() {}
}
