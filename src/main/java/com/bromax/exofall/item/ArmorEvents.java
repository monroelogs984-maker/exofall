package com.bromax.exofall.item;

import com.bromax.exofall.config.ExofallConfig;
import com.bromax.exofall.entity.boss.ExofallBoss;
import com.bromax.exofall.entity.mob.pet.Pet;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingSetAttackTargetEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.UUID;

/** Armour set perks (values in the config, "gear.armour"). */
public final class ArmorEvents {
    private static final UUID HONEY_SPEED_ID = UUID.fromString("b51d2a8f-7e3c-4d10-8f2a-6c9e0d4b3301");

    static boolean isBoss(Entity e) {
        return e instanceof ExofallBoss || !e.isNonBoss() || e instanceof EntityDragon || e instanceof EntityWither;
    }

    /**
     * Mireweave: mobs notice you at a shorter range. 1.12.2 has no visibility event, so a mob that picks the wearer
     * from farther than its cut range drops the target again (unless the wearer hit it).
     */
    @SubscribeEvent
    public void visibility(LivingSetAttackTargetEvent event) {
        if (!(event.getEntityLiving() instanceof EntityLiving) || event.getTarget() == null) return;
        EntityLiving looker = (EntityLiving) event.getEntityLiving();
        if (isBoss(looker) || looker.getRevengeTarget() == event.getTarget()) return;
        int n = ExofallArmorItem.worn(event.getTarget(), ArmorSet.MIREWEAVE);
        int mute = !com.bromax.exofall.entity.mob.colony.Scent.marked(event.getTarget()) && com.bromax.exofall.item.BaubleEvents.wearing(event.getTarget(), com.bromax.exofall.registry.ModItems.MUTE_GLAND.get()) ? 1 : 0;
        if (n == 0 && mute == 0) return;
        IAttributeInstance range = looker.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE);
        double r = (range == null ? 16 : range.getAttributeValue()) * (1 - ExofallConfig.MIRE_SIGHT * n) * (mute == 1 ? ExofallConfig.MUTE_SIGHT : 1);
        if (looker.getDistanceSq(event.getTarget()) > r * r) looker.setAttackTarget(null);
    }

    @SubscribeEvent
    public void damage(LivingHurtEvent event) {
        EntityLivingBase target = event.getEntityLiving();
        DamageSource src = event.getSource();
        if (src.isProjectile()) {
            int n = ExofallArmorItem.worn(target, ArmorSet.REINFORCED_CARAPACE);
            if (n > 0) event.setAmount(event.getAmount() * (float) (1 - ExofallConfig.CARAPACE_BLOCK * n));
        }
        if (src.getTrueSource() instanceof EntityPlayer && src.getTrueSource() != target) {
            EntityPlayer wearer = (EntityPlayer) src.getTrueSource();
            int n = ExofallArmorItem.worn(wearer, ArmorSet.MARCHPLATE);
            if (n > 0) event.setAmount(event.getAmount() * (float) (1 + ExofallConfig.MARCH_PER_PIECE * n * allies(wearer)));
        }
        if (src.getTrueSource() instanceof EntityLivingBase && src.getImmediateSource() == src.getTrueSource()
                && target instanceof EntityLiving && !isBoss(target) && ((EntityLiving) target).getAttackTarget() != src.getTrueSource()) {
            int n = ExofallArmorItem.worn((EntityLivingBase) src.getTrueSource(), ArmorSet.MIREWEAVE);
            if (n > 0) event.setAmount(event.getAmount() * (float) (1 + ExofallConfig.MIRE_AMBUSH * n));
        }
    }

    /** Marchplate: other players and the wearer's own tamed bugs within 12 blocks, up to the configured cap. */
    public static int allies(EntityPlayer p) {
        int n = p.world.getEntitiesWithinAABB(EntityLivingBase.class, p.getEntityBoundingBox().grow(12), e -> e != p && e.isEntityAlive()
                && (e instanceof EntityPlayer ? !((EntityPlayer) e).isSpectator()
                : e instanceof Pet && ((Pet) e).isTamedPet() && p.getUniqueID().equals(((Pet) e).petState().owner))).size();
        return Math.min(n, ExofallConfig.MARCH_MAX_ALLIES);
    }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        EntityPlayer p = event.player;
        if (p.world.isRemote || p.ticksExisted % 10 != 0) return;
        honey(p);
        // "full_set" advancement: 1.12 advancement triggers can't see worn armour, so it is awarded here
        if (p.ticksExisted % 40 == 0) {
            for (ArmorSet s : ArmorSet.values()) {
                if (ExofallArmorItem.worn(p, s) == 4) com.bromax.exofall.entity.mob.pet.Pets.award(p, "full_set", s.id);
            }
        }
    }

    /** Applies or removes the Crystallized Honey full-set bonus. */
    public static void honey(EntityLivingBase p) {
        boolean full = ExofallArmorItem.worn(p, ArmorSet.CRYSTALLIZED_HONEY) == 4;
        IAttributeInstance speed = p.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED);
        if (speed != null) {
            AttributeModifier cur = speed.getModifier(HONEY_SPEED_ID);
            if (full && (cur == null || cur.getAmount() != ExofallConfig.HONEY_SPEED)) {
                if (cur != null) speed.removeModifier(cur);
                speed.applyModifier(new AttributeModifier(HONEY_SPEED_ID, "Crystallized Honey set", ExofallConfig.HONEY_SPEED, 1).setSaved(false));
            } else if (!full && cur != null) {
                speed.removeModifier(cur);
            }
        }
        if (full && ExofallConfig.HONEY_REGEN) {
            PotionEffect cur = p.getActivePotionEffect(MobEffects.REGENERATION);
            // ticks down from 80 through 50, where Regeneration I heals, before it's topped up again
            if (cur == null || cur.getAmplifier() == 0 && cur.getDuration() < 25) {
                p.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 80, 0, true, false));
            }
        }
    }
}
