package com.bromax.exofall.client;

import com.bromax.exofall.CommonProxy;
import com.bromax.exofall.block.shape.ExoDoor;
import com.bromax.exofall.block.shape.ExoFenceGate;
import com.bromax.exofall.block.shape.ExoLeaves;
import com.bromax.exofall.port.DeferredBlock;
import com.bromax.exofall.port.DeferredItem;
import com.bromax.exofall.registry.ModBlocks;
import com.bromax.exofall.registry.ModItems;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockLeaves;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.statemap.StateMap;
import net.minecraft.item.Item;
import net.minecraft.world.ColorizerGrass;
import net.minecraft.world.biome.BiomeColorHelper;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public class ClientProxy extends CommonProxy {
    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new com.bromax.exofall.client.render.ExoItemModels());
        com.bromax.exofall.client.render.MobRenderers.register();
        MinecraftForge.EVENT_BUS.register(BossCinematic.class);
        com.bromax.exofall.client.dev.DevHarness.initIfRequested();
    }

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        // The warded moss stand-in is grass: tint it like grass
        Block moss = ModBlocks.warded("moss_block");
        Minecraft.getMinecraft().getBlockColors().registerBlockColorHandler((state, world, pos, tint) ->
                world != null && pos != null ? BiomeColorHelper.getGrassColorAtPos(world, pos) : ColorizerGrass.getGrassColor(0.5, 1.0), moss);
        Minecraft.getMinecraft().getItemColors().registerItemColorHandler((stack, tint) -> ColorizerGrass.getGrassColor(0.5, 1.0), moss);
    }

    @SubscribeEvent
    public void onModels(ModelRegistryEvent event) {
        for (DeferredBlock<? extends Block> h : ModBlocks.BLOCKS.getEntries()) {
            Block b = h.get();
            if (b instanceof ExoLeaves) ModelLoader.setCustomStateMapper(b, new StateMap.Builder().ignore(BlockLeaves.CHECK_DECAY, BlockLeaves.DECAYABLE).build());
            else if (b instanceof ExoFenceGate) ModelLoader.setCustomStateMapper(b, new StateMap.Builder().ignore(BlockFenceGate.POWERED).build());
            else if (b instanceof ExoDoor) ModelLoader.setCustomStateMapper(b, new StateMap.Builder().ignore(BlockDoor.POWERED).build());
        }
        for (DeferredItem<? extends Item> h : ModItems.ITEMS.getEntries()) {
            Item item = h.get();
            ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
        }
        com.bromax.exofall.client.render.ExoItemModels.registerVariants();
    }
}
