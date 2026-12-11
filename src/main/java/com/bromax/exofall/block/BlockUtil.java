package com.bromax.exofall.block;

import com.bromax.exofall.Exofall;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.util.ResourceLocation;

final class BlockUtil {
    /** Exofall's own mobs (the meteor's bugs ignore their own plants). */
    static boolean isExofallMob(Entity e) {
        ResourceLocation id = EntityList.getKey(e);
        return id != null && Exofall.MOD_ID.equals(id.getResourceDomain());
    }

    /** Moved horizontally this tick (players and mobs alike). */
    static boolean moved(Entity e, double min) {
        return Math.abs(e.posX - e.lastTickPosX) + Math.abs(e.posZ - e.lastTickPosZ) > min;
    }

    private BlockUtil() {}
}
