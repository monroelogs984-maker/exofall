package com.bromax.exofall.block;

import com.bromax.exofall.registry.ModBlocks;
import com.bromax.exofall.registry.WoodSet;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRotatedPillar;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundCategory;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.HashMap;
import java.util.Map;

/** Axe-stripping for the alien logs and wood (1.12.2 has no stripping of its own, so it's an axe right-click). */
public final class Stripping {
    private static Map<Block, Block> map;

    @SubscribeEvent
    public void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        ItemStack tool = event.getItemStack();
        if (tool.isEmpty() || !tool.getItem().getToolClasses(tool).contains("axe")) return;
        if (map == null) {
            Map<Block, Block> m = new HashMap<>();
            for (WoodSet w : ModBlocks.WOODS) {
                m.put(w.log.get(), w.strippedLog.get());
                m.put(w.wood.get(), w.strippedWood.get());
            }
            map = m;
        }
        IBlockState state = event.getWorld().getBlockState(event.getPos());
        Block to = map.get(state.getBlock());
        if (to == null) return;
        event.getWorld().playSound(event.getEntityPlayer(), event.getPos(), SoundEvents.BLOCK_WOOD_BREAK, SoundCategory.BLOCKS, 1.0F, 0.8F);
        if (!event.getWorld().isRemote) {
            event.getWorld().setBlockState(event.getPos(), to.getDefaultState().withProperty(BlockRotatedPillar.AXIS, state.getValue(BlockRotatedPillar.AXIS)), 11);
            tool.damageItem(1, event.getEntityPlayer());
        }
        event.getEntityPlayer().swingArm(event.getHand());
        event.setCanceled(true);
    }
}
