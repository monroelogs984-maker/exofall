package com.bromax.exofall.effect;

import com.bromax.exofall.Exofall;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** An Exofall effect: its icon is textures/mob_effect/<id>.png (18x18), as on 1.20.1. */
public class ExoPotion extends Potion {
    private final ResourceLocation icon;

    public ExoPotion(String id, boolean bad, int colour) {
        super(bad, colour);
        setRegistryName(Exofall.MOD_ID, id);
        setPotionName("effect." + Exofall.MOD_ID + "." + id);
        this.icon = new ResourceLocation(Exofall.MOD_ID, "textures/mob_effect/" + id + ".png");
    }

    @Override
    public boolean hasStatusIcon() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(int x, int y, PotionEffect effect, Minecraft mc) {
        mc.getTextureManager().bindTexture(icon);
        Gui.drawModalRectWithCustomSizedTexture(x + 6, y + 7, 0, 0, 18, 18, 18, 18);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderHUDEffect(int x, int y, PotionEffect effect, Minecraft mc, float alpha) {
        mc.getTextureManager().bindTexture(icon);
        net.minecraft.client.renderer.GlStateManager.color(1, 1, 1, alpha);
        Gui.drawModalRectWithCustomSizedTexture(x + 3, y + 3, 0, 0, 18, 18, 18, 18);
    }
}
