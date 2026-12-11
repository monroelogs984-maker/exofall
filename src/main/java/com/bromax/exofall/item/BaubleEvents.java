package com.bromax.exofall.item;

import baubles.api.BaublesApi;
import com.bromax.exofall.block.ThornPlantBlock;
import com.bromax.exofall.registry.ModItems;
import com.bromax.exofall.registry.ModTags;
import net.minecraft.block.material.Material;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Map;
import java.util.WeakHashMap;

/** Bauble perks that need events. */
public final class BaubleEvents {
    /** Players whose current swing is fully charged (set in AttackEntityEvent, read when the hit lands). */
    private static final Map<EntityPlayer, Long> CHARGED = new WeakHashMap<>();

    /** Baubles are a player inventory on 1.12.2: other entities never wear any. */
    public static boolean wearing(Entity e, Item item) {
        return e instanceof EntityPlayer && BaublesApi.isBaubleEquipped((EntityPlayer) e, item) >= 0;
    }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent event) {
        EntityPlayer p = event.player;
        if (event.phase == TickEvent.Phase.START) {
            // Leafcutter Charm: cobwebs don't slow you (cleared before this tick's move reads it)
            if (wearing(p, ModItems.LEAFCUTTER_CHARM.get())) ObfuscationReflectionHelper.setPrivateValue(Entity.class, p, false, "field_70134_J");
            return;
        }
        // Divebell Locket: breathe underwater
        if (p.isInsideOfMaterial(Material.WATER) && p.ticksExisted % 10 == 0 && wearing(p, ModItems.DIVEBELL_LOCKET.get())) p.setAir(300);
    }

    /** Ember Beetle Brooch: fire damage halved. Leafcutter Charm: thorn plants don't prick you. */
    @SubscribeEvent
    public void incoming(LivingHurtEvent event) {
        EntityLivingBase e = event.getEntityLiving();
        if (event.getSource().isFireDamage() && wearing(e, ModItems.EMBER_BEETLE_BROOCH.get())) event.setAmount(event.getAmount() * 0.5F);
        if (event.getSource() == ThornPlantBlock.THORNS && wearing(e, ModItems.LEAFCUTTER_CHARM.get())) event.setCanceled(true);
    }

    /** Leafcutter Charm: leaves, vines, webs and bushes break instantly. Divebell Locket: normal mining speed underwater. */
    @SubscribeEvent
    public void cut(PlayerEvent.BreakSpeed event) {
        EntityPlayer p = event.getEntityPlayer();
        if (ModTags.LEAFCUTTER_CUTTABLE.contains(event.getState().getBlock()) && wearing(p, ModItems.LEAFCUTTER_CHARM.get()))
            event.setNewSpeed(Math.max(event.getNewSpeed(), 1000F));
        if (p.isInsideOfMaterial(Material.WATER) && !EnchantmentHelper.getAquaAffinityModifier(p) && wearing(p, ModItems.DIVEBELL_LOCKET.get()))
            event.setNewSpeed(event.getNewSpeed() * 5F);
    }

    /** Stinger Fang Ring: remember fully charged swings. */
    @SubscribeEvent
    public void attack(AttackEntityEvent event) {
        EntityPlayer p = event.getEntityPlayer();
        if (!p.world.isRemote && p.getCooledAttackStrength(0.5F) >= 0.9F) CHARGED.put(p, p.world.getTotalWorldTime());
    }

    /** Stinger Fang Ring: a fully charged hit that lands poisons for 2 s. */
    @SubscribeEvent
    public void landed(LivingDamageEvent event) {
        if (!(event.getSource().getTrueSource() instanceof EntityPlayer) || event.getSource().getImmediateSource() != event.getSource().getTrueSource()) return;
        EntityPlayer p = (EntityPlayer) event.getSource().getTrueSource();
        Long at = CHARGED.remove(p);
        if (at == null || at != p.world.getTotalWorldTime() || event.getAmount() <= 0) return;
        if (wearing(p, ModItems.STINGER_FANG_RING.get())) event.getEntityLiving().addPotionEffect(new PotionEffect(MobEffects.POISON, 40, 0));
    }

    /** Nursemaid's Wax Charm: food restores 50% more hunger and saturation. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public void ate(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer) || event.getEntityLiving().world.isRemote) return;
        EntityPlayer p = (EntityPlayer) event.getEntityLiving();
        ItemStack stack = event.getItem();
        if (!(stack.getItem() instanceof ItemFood) || !wearing(p, ModItems.NURSEMAIDS_WAX_CHARM.get())) return;
        ItemFood food = (ItemFood) stack.getItem();
        int n = food.getHealAmount(stack);
        if (n <= 0) return;
        p.getFoodStats().addStats(Math.max(1, Math.round(n * 0.5F)), food.getSaturationModifier(stack));
    }
}
