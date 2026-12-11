package com.bromax.exofall;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

/** Screens: 0 = Shellrock Crafting Table. */
public class GuiHandler implements IGuiHandler {
    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == 0) return new com.bromax.exofall.crafting.ContainerShellrockTable(player.inventory, world, new net.minecraft.util.math.BlockPos(x, y, z));
        return null;
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == 0) return new com.bromax.exofall.client.gui.GuiShellrockTable(player.inventory, world, new net.minecraft.util.math.BlockPos(x, y, z));
        return null;
    }
}
