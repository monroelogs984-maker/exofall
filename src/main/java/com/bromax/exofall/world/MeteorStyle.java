package com.bromax.exofall.world;

import net.minecraft.util.IStringSerializable;

/** The meteor kinds. Each owns an interior generator ({@link com.bromax.exofall.world.interior.Interiors}); shell and biome handling are shared. */
public enum MeteorStyle implements IStringSerializable {
    SWAMP("swamp"),
    HIVE("hive"),
    DESERT("desert"),
    RAINFOREST("rainforest"),
    COLONY("colony");

    private final String name;

    MeteorStyle(String name) {
        this.name = name;
    }

    public static MeteorStyle byName(String name) {
        for (MeteorStyle s : values()) if (s.name.equals(name)) return s;
        return SWAMP;
    }

    public String getSerializedName() {
        return name;
    }

    @Override
    public String getName() {
        return name;
    }
}
