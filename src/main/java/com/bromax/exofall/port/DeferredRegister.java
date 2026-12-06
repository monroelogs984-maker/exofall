package com.bromax.exofall.port;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/** 1.20.1 stand-in for NeoForge's DeferredRegister (and its Blocks/Items flavours), backed by Forge's. */
public class DeferredRegister<R> {
    protected final net.minecraftforge.registries.DeferredRegister<R> forge;
    protected final List<DeferredHolder<R, ? extends R>> entries = new ArrayList<>();

    protected DeferredRegister(ResourceKey<? extends Registry<R>> key, String modId) {
        this.forge = net.minecraftforge.registries.DeferredRegister.create(key, modId);
    }

    public static <R> DeferredRegister<R> create(ResourceKey<? extends Registry<R>> key, String modId) {
        return new DeferredRegister<>(key, modId);
    }

    public static Blocks createBlocks(String modId) {
        return new Blocks(modId);
    }

    public static Items createItems(String modId) {
        return new Items(modId);
    }

    public <T extends R> DeferredHolder<R, T> register(String name, Supplier<? extends T> sup) {
        DeferredHolder<R, T> h = new DeferredHolder<>(forge.register(name, sup));
        entries.add(h);
        return h;
    }

    public Collection<DeferredHolder<R, ? extends R>> getEntries() {
        return Collections.unmodifiableList(entries);
    }

    public void register(IEventBus bus) {
        forge.register(bus);
    }

    public static final class Blocks extends DeferredRegister<Block> {
        private Blocks(String modId) {
            super(net.minecraft.core.registries.Registries.BLOCK, modId);
        }

        @Override
        public <T extends Block> DeferredBlock<T> register(String name, Supplier<? extends T> sup) {
            RegistryObject<T> ro = forge.register(name, sup);
            DeferredBlock<T> h = new DeferredBlock<>(ro);
            entries.add(h);
            return h;
        }

        public <T extends Block> DeferredBlock<T> registerBlock(String name, Function<BlockBehaviour.Properties, ? extends T> f, BlockBehaviour.Properties props) {
            return register(name, () -> f.apply(props));
        }
    }

    public static final class Items extends DeferredRegister<Item> {
        private Items(String modId) {
            super(net.minecraft.core.registries.Registries.ITEM, modId);
        }

        @Override
        public <T extends Item> DeferredItem<T> register(String name, Supplier<? extends T> sup) {
            RegistryObject<T> ro = forge.register(name, sup);
            DeferredItem<T> h = new DeferredItem<>(ro);
            entries.add(h);
            return h;
        }

        public DeferredItem<Item> registerSimpleItem(String name, Item.Properties props) {
            return register(name, () -> new Item(props));
        }

        public DeferredItem<Item> registerSimpleItem(String name) {
            return registerSimpleItem(name, new Item.Properties());
        }

        public DeferredItem<BlockItem> registerSimpleBlockItem(String name, Supplier<? extends Block> block, Item.Properties props) {
            return register(name, () -> new BlockItem(block.get(), props));
        }

        public DeferredItem<BlockItem> registerSimpleBlockItem(String name, Supplier<? extends Block> block) {
            return registerSimpleBlockItem(name, block, new Item.Properties());
        }

        public DeferredItem<BlockItem> registerSimpleBlockItem(DeferredBlock<?> block) {
            return registerSimpleBlockItem(block.getId().getPath(), block);
        }
    }
}
