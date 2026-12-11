package com.bromax.exofall.world;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.storage.WorldSavedData;

import java.util.HashMap;
import java.util.Map;

/**
 * Every meteor-grid cell decided so far in this world: the meteor in it, or "none". Saved with the world
 * (data/exofall_meteors.dat), so a decision never changes once any part of the meteor has generated.
 */
public class MeteorStore extends WorldSavedData {
    public static final String NAME = "exofall_meteors";

    private final Map<Long, MeteorPiece> meteors = new HashMap<>();
    private final Map<Long, Boolean> decided = new HashMap<>();

    public MeteorStore(String name) {
        super(name);
    }

    public MeteorStore() {
        this(NAME);
    }

    public static MeteorStore get(World world) {
        MeteorStore s = (MeteorStore) world.getPerWorldStorage().getOrLoadData(MeteorStore.class, NAME);
        if (s == null) {
            s = new MeteorStore();
            world.getPerWorldStorage().setData(NAME, s);
        }
        return s;
    }

    static long key(int cellX, int cellZ) {
        return ((long) cellX << 32) ^ (cellZ & 0xFFFFFFFFL);
    }

    public boolean isDecided(long key) {
        return decided.containsKey(key);
    }

    /** The meteor in the cell, or null if the cell has none (or isn't decided yet). */
    public MeteorPiece get(long key) {
        return meteors.get(key);
    }

    public void put(long key, MeteorPiece meteor) {
        decided.put(key, meteor != null);
        if (meteor != null) meteors.put(key, meteor);
        markDirty();
    }

    public Iterable<MeteorPiece> all() {
        return meteors.values();
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        decided.clear();
        meteors.clear();
        NBTTagList list = tag.getTagList("Cells", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound c = list.getCompoundTagAt(i);
            long key = c.getLong("Key");
            if (c.getBoolean("Meteor")) {
                MeteorPiece m = new MeteorPiece(new BlockPos(c.getInteger("CX"), c.getInteger("CY"), c.getInteger("CZ")),
                        c.getInteger("R"), c.getLong("Seed"), MeteorStyle.byName(c.getString("Style")));
                meteors.put(key, m);
                decided.put(key, true);
            } else {
                decided.put(key, false);
            }
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        for (Map.Entry<Long, Boolean> e : decided.entrySet()) {
            NBTTagCompound c = new NBTTagCompound();
            c.setLong("Key", e.getKey());
            c.setBoolean("Meteor", e.getValue());
            MeteorPiece m = meteors.get(e.getKey());
            if (m != null) {
                c.setInteger("CX", m.centre().getX());
                c.setInteger("CY", m.centre().getY());
                c.setInteger("CZ", m.centre().getZ());
                c.setInteger("R", m.radius());
                c.setLong("Seed", m.seed());
                c.setString("Style", m.style().getSerializedName());
            }
            list.appendTag(c);
        }
        tag.setTag("Cells", list);
        return tag;
    }
}
