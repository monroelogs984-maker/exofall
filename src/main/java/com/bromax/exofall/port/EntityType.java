package com.bromax.exofall.port;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/** Stand-in for 1.20's EntityType: one instance per entity class, so {@code ==} comparisons keep working. */
public final class EntityType<T extends Entity> {
    private static final Map<Class<?>, EntityType<?>> BY_CLASS = new HashMap<>();

    public final Class<T> cls;
    public final ResourceLocation id;
    @Nullable public final EnumCreatureType category;

    public EntityType(Class<T> cls, ResourceLocation id, @Nullable EnumCreatureType category) {
        this.cls = cls;
        this.id = id;
        this.category = category;
        BY_CLASS.put(cls, this);
    }

    @Nullable
    @SuppressWarnings("unchecked")
    public static <E extends Entity> EntityType<E> of(Class<E> cls) {
        return (EntityType<E>) BY_CLASS.get(cls);
    }

    /** DeferredHolder style: the type itself. */
    public EntityType<T> get() {
        return this;
    }

    @Nullable
    public T create(World world) {
        Entity e = EntityList.newEntity(cls, world);
        return cls.isInstance(e) ? cls.cast(e) : null;
    }

    public String getDescriptionId() {
        return "entity." + id.getResourceDomain() + "." + id.getResourcePath() + ".name";
    }

    @Override
    public String toString() {
        return id.toString();
    }
}
