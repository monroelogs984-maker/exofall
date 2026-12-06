package com.bromax.exofall.port;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;

/**
 * 1.20.1 stand-in for NeoForge's DeferredHolder, so registry code stays close to the 1.21.1 branch.
 * Unlike NeoForge's it is NOT a Holder: pass {@link #get()} where vanilla 1.20.1 wants the object itself.
 */
public class DeferredHolder<R, T extends R> implements Supplier<T> {
    protected final RegistryObject<T> object;

    public DeferredHolder(RegistryObject<T> object) {
        this.object = object;
    }

    @Override
    public T get() {
        return object.get();
    }

    public T value() {
        return object.get();
    }

    public ResourceLocation getId() {
        return object.getId();
    }

    @SuppressWarnings("unchecked")
    public ResourceKey<R> getKey() {
        return (ResourceKey<R>) object.getKey();
    }

    public boolean isBound() {
        return object.isPresent();
    }

    public RegistryObject<T> raw() {
        return object;
    }
}
