package com.bromax.exofall.port;

import net.minecraft.block.Block;

/** A block made at class load and registered in the block registry event. Keeps the 1.20.1 code's {@code .get()} calls. */
public final class DeferredBlock<T extends Block> extends DeferredHolder<Block, T> {
    DeferredBlock(String id, T value) {
        super(id, value);
    }
}
