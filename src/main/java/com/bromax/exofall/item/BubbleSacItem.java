package com.bromax.exofall.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;

/** Divebell Beetle air bubble. Placeholder use: pop it for 30 s of Water Breathing. */
public class BubbleSacItem extends Item {
    public BubbleSacItem() {
        setMaxStackSize(16);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        player.playSound(SoundEvents.ENTITY_GENERIC_SWIM, 1.0f, 1.6f);
        if (!world.isRemote) {
            player.addPotionEffect(new PotionEffect(MobEffects.WATER_BREATHING, 600, 0));
            if (!player.capabilities.isCreativeMode) stack.shrink(1);
            player.getCooldownTracker().setCooldown(this, 20);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }
}
