package com.bromax.exofall.entity.boss;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Sigil socket logic: opening the seal and waking the boss. (Bosses are ported in a later step.) */
public final class Arenas {
    public static boolean awaken(World world, BlockPos socket, IBlockState state, EntityPlayer player) {
        return false;
    }

    private Arenas() {}
}
