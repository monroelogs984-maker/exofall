package com.bromax.exofall.port;

import net.minecraft.item.Item;

public final class DeferredItem<T extends Item> extends DeferredHolder<Item, T> {
    DeferredItem(String id, T value) {
        super(id, value);
    }
}
