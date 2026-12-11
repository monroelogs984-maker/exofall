package com.bromax.exofall.client.gui;

import com.bromax.exofall.Exofall;
import com.bromax.exofall.crafting.ContainerShellrockTable;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class GuiShellrockTable extends GuiContainer {
    private static final ResourceLocation BG = Exofall.id("textures/gui/container/shellrock_crafting_table.png");

    public GuiShellrockTable(InventoryPlayer inv, World world, BlockPos pos) {
        super(new ContainerShellrockTable(inv, world, pos));
        xSize = 176;
        ySize = 206;
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawDefaultBackground();
        super.drawScreen(mx, my, pt);
        renderHoveredToolTip(mx, my);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mx, int my) {
        fontRenderer.drawString(I18n.format("tile.exofall.shellrock_crafting_table.name"), 8, 6, 0x404040);
        fontRenderer.drawString(I18n.format("container.inventory"), 8, ContainerShellrockTable.INV_Y - 11, 0x404040);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float pt, int mx, int my) {
        GlStateManager.color(1, 1, 1, 1);
        mc.getTextureManager().bindTexture(BG);
        drawTexturedModalRect(guiLeft, guiTop, 0, 0, xSize, ySize);
    }
}
