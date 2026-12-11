package com.bromax.exofall.port;

import com.bromax.exofall.Exofall;
import net.minecraft.util.ResourceLocation;

import java.util.function.Supplier;

/** A registry object created up front (1.12.2 has no lazy registration). */
public class DeferredHolder<R, T extends R> implements Supplier<T> {
    private final ResourceLocation id;
    private final T value;

    public DeferredHolder(String id, T value) {
        this.id = new ResourceLocation(Exofall.MOD_ID, id);
        this.value = value;
    }

    @Override
    public T get() {
        return value;
    }

    public ResourceLocation getId() {
        return id;
    }
}
