package com.bromax.exofall.item;

import com.bromax.exofall.registry.ModItems;
import com.bromax.exofall.world.MeteorStyle;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.List;

/** Opens one meteor's boss arena: used on that arena's Sigil Socket. */
public class SigilItem extends Item {
    private final MeteorStyle style;

    public SigilItem(MeteorStyle style) {
        this.style = style;
        setMaxStackSize(1);
    }

    public MeteorStyle style() {
        return style;
    }

    public static ITextComponent nameFor(MeteorStyle style) {
        return new TextComponentTranslation(ModItems.SIGILS.get(style).get().getUnlocalizedName() + ".name");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, World world, List<String> lines, ITooltipFlag flag) {
        lines.add(TextFormatting.GRAY + net.minecraft.client.resources.I18n.format("item.exofall.sigil.tooltip"));
    }

    @Override
    public boolean hasEffect(ItemStack stack) {
        return true;
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.RARE;
    }
}
