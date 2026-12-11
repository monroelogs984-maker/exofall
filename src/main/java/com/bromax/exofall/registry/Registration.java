package com.bromax.exofall.registry;

import com.bromax.exofall.Exofall;
import com.bromax.exofall.block.NestBlockEntity;
import com.bromax.exofall.port.DeferredBlock;
import com.bromax.exofall.port.DeferredItem;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.oredict.OreDictionary;

/** Hands the ModBlocks/ModItems lists to Forge's registry events. */
public final class Registration {
    @SubscribeEvent
    public void blocks(RegistryEvent.Register<Block> event) {
        for (DeferredBlock<? extends Block> b : ModBlocks.BLOCKS.getEntries()) {
            b.get().setCreativeTab(ModCreativeTabs.MAIN);
            event.getRegistry().register(b.get());
        }
        GameRegistry.registerTileEntity(NestBlockEntity.class, new ResourceLocation(Exofall.MOD_ID, "nest"));
    }

    @SubscribeEvent
    public void items(RegistryEvent.Register<Item> event) {
        for (DeferredItem<? extends Item> i : ModItems.ITEMS.getEntries()) {
            i.get().setCreativeTab(ModCreativeTabs.MAIN);
            event.getRegistry().register(i.get());
        }
        oreDict();
    }

    /** The 1.20.1 item tags that other mods read, as ore dictionary names. */
    private static void oreDict() {
        for (WoodSet w : ModBlocks.WOODS) {
            for (DeferredBlock<?> log : new DeferredBlock<?>[]{w.log, w.wood, w.strippedLog, w.strippedWood}) {
                OreDictionary.registerOre("logWood", log.get());
            }
            OreDictionary.registerOre("plankWood", w.planks.get());
            OreDictionary.registerOre("slabWood", w.slab.get());
            OreDictionary.registerOre("stairWood", w.stairs.get());
            OreDictionary.registerOre("fenceWood", w.fence.get());
            OreDictionary.registerOre("fenceGateWood", w.fenceGate.get());
            if (w.leaves != null) OreDictionary.registerOre("treeLeaves", w.leaves.get());
        }
        for (DeferredBlock<?> s : new DeferredBlock<?>[]{ModBlocks.STILTREED_SAPLING, ModBlocks.COMBWOOD_SAPLING, ModBlocks.RIBWOOD_SAPLING,
                ModBlocks.VEILPINE_SAPLING, ModBlocks.CAPWOOD_SAPLING}) {
            OreDictionary.registerOre("treeSapling", s.get());
        }
        OreDictionary.registerOre("stone", new ItemStack(ModBlocks.CHITINSTONE.get()));
    }
}
