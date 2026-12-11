package com.bromax.exofall.registry;

import com.bromax.exofall.block.NestBlock;
import com.bromax.exofall.item.TreatItem;
import com.bromax.exofall.port.DeferredItem;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBush;
import net.minecraft.block.BlockLeaves;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.util.NonNullList;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** The Exofall creative tab: every item, sorted into groups. */
public final class ModCreativeTabs {
    public static final CreativeTabs MAIN = new CreativeTabs("exofall") {
        @Override
        public ItemStack getTabIconItem() {
            return new ItemStack(ModBlocks.SHELLROCK.get());
        }

        @Override
        public void displayAllRelevantItems(NonNullList<ItemStack> out) {
            List<DeferredItem<? extends Item>> items = new ArrayList<>(ModItems.ITEMS.getEntries());
            items.sort(Comparator.comparingInt(ModCreativeTabs::group));   // stable: keeps registration order inside a group
            for (DeferredItem<? extends Item> h : items) out.add(new ItemStack(h.get()));
            extras.forEach(e -> e.accept(out));
        }
    };

    /** Other things for the tab (spawn eggs), added by their registries. */
    public static final List<java.util.function.Consumer<NonNullList<ItemStack>>> extras = new ArrayList<>();

    /** Tab order: gear, crafting materials, treats and sigils, building blocks, plants, nests, warded blocks. */
    private static int group(DeferredItem<? extends Item> h) {
        String id = h.getId().getResourcePath();
        Item item = h.get();
        if (id.startsWith("warded_")) return 9;
        if (id.equals("crustbreaker") || item instanceof ItemSword) return 0;
        if (item instanceof ItemArmor) return 1;
        if (item instanceof com.bromax.exofall.item.BaubleMarker) return 2;
        if (item instanceof TreatItem || id.contains("sigil")) return 4;
        if (item instanceof ItemBlock || item instanceof net.minecraft.item.ItemDoor) {
            Block b = item instanceof ItemBlock ? ((ItemBlock) item).getBlock() : null;
            if (b instanceof NestBlock) return 7;
            if (b instanceof BlockBush || b instanceof BlockLeaves || b instanceof com.bromax.exofall.block.RoyalAmberBlock
                    || b instanceof com.bromax.exofall.block.HangingPlantBlock || id.contains("sapling")) return 6;
            return 5;
        }
        return 3; // drops, boats, bubble sac and other materials
    }

    private ModCreativeTabs() {}
}
