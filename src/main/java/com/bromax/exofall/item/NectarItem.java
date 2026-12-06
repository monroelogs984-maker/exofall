package com.bromax.exofall.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;

/** Cask Nectar: drunk, not eaten. */
public class NectarItem extends Item {
    public NectarItem(Properties props) {
        super(props);
    }

    /** Hands back the glass bottle (1.20.1 food has no "converts to"). */
    @Override
    public ItemStack finishUsingItem(ItemStack stack, net.minecraft.world.level.Level level, net.minecraft.world.entity.LivingEntity user) {
        boolean creative = user instanceof net.minecraft.world.entity.player.Player p && p.getAbilities().instabuild;
        ItemStack left = super.finishUsingItem(stack, level, user);
        if (creative) return left;
        ItemStack bottle = new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE);
        if (left.isEmpty()) return bottle;
        if (user instanceof net.minecraft.world.entity.player.Player p && !p.getInventory().add(bottle)) p.drop(bottle, false);
        return left;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }
}
