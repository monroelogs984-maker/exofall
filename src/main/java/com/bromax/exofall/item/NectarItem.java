package com.bromax.exofall.item;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;

/** Cask Nectar: drunk, not eaten; a quick sweet drink with a short burst of Speed. Hands back the bottle. */
public class NectarItem extends ItemFood {
    public NectarItem() {
        super(6, 0.6F, false);
        setAlwaysEdible();
        setPotionEffect(new PotionEffect(MobEffects.SPEED, 600, 0), 1.0F);
        setMaxStackSize(16);
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase user) {
        boolean creative = user instanceof EntityPlayer && ((EntityPlayer) user).capabilities.isCreativeMode;
        ItemStack left = super.onItemUseFinish(stack, world, user);
        if (creative) return left;
        ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
        if (left.isEmpty()) return bottle;
        if (user instanceof EntityPlayer && !((EntityPlayer) user).inventory.addItemStackToInventory(bottle)) {
            ((EntityPlayer) user).dropItem(bottle, false);
        }
        return left;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.DRINK;
    }
}
