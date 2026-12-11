package com.bromax.exofall.port;

import com.bromax.exofall.Exofall;
import net.minecraft.block.Block;
import net.minecraft.item.Item;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/**
 * Keeps the 1.20.1 registration style on 1.12.2: {@code register(id, supplier)} builds the object at once,
 * names it, and remembers it; {@link com.bromax.exofall.registry.Registration} hands the lists to Forge's
 * registry events.
 */
public final class DeferredRegister {
    private DeferredRegister() {}

    public static Blocks createBlocks(String modid) {
        return new Blocks();
    }

    public static Items createItems(String modid) {
        return new Items();
    }

    public static final class Blocks {
        private final List<DeferredBlock<? extends Block>> entries = new ArrayList<>();

        public <T extends Block> DeferredBlock<T> register(String id, Supplier<T> sup) {
            T b = sup.get();
            b.setRegistryName(Exofall.MOD_ID, id);
            b.setUnlocalizedName(Exofall.MOD_ID + "." + id);
            DeferredBlock<T> holder = new DeferredBlock<>(id, b);
            entries.add(holder);
            return holder;
        }

        public List<DeferredBlock<? extends Block>> getEntries() {
            return Collections.unmodifiableList(entries);
        }
    }

    public static final class Items {
        private final List<DeferredItem<? extends Item>> entries = new ArrayList<>();

        public <T extends Item> DeferredItem<T> register(String id, Supplier<T> sup) {
            T i = sup.get();
            i.setRegistryName(Exofall.MOD_ID, id);
            if (i.getUnlocalizedName().equals("item.null")) i.setUnlocalizedName(Exofall.MOD_ID + "." + id);
            DeferredItem<T> holder = new DeferredItem<>(id, i);
            entries.add(holder);
            return holder;
        }

        public List<DeferredItem<? extends Item>> getEntries() {
            return Collections.unmodifiableList(entries);
        }
    }
}
