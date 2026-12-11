package com.bromax.exofall.item;

import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.List;

/** A pet treat (see entity/mob/pet/PetPair); the tooltip says which bugs it's for. */
public class TreatItem extends Item {
    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, World world, List<String> lines, ITooltipFlag flag) {
        lines.add(TextFormatting.GRAY + I18n.format(getUnlocalizedName() + ".desc"));
    }
}
