package com.bromax.exofall.world.interior;

import com.bromax.exofall.registry.*;
import com.bromax.exofall.block.*;
import com.bromax.exofall.world.*;
import net.minecraft.block.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import java.util.*;
import com.bromax.exofall.registry.ModBlocks;



/** Small helpers shared by the interiors. */
final class Interiors {
    /** Scan distance for ceilings: floor sits ~23 blocks under the centre, the shell top up to ~90 above. */
    static final int CEILING_SCAN = 160;
    /** Surface layers keep their meteor's material; anything deeper is Chitinstone. */
    static final int SURFACE_DEPTH = 3;

    static IBlockState chitinstone() {
        return ModBlocks.CHITINSTONE.get().getDefaultState();
    }

    static IBlockState glowmarl() {
        return ModBlocks.GLOWMARL.get().getDefaultState();
    }

    static IBlockState lower(AlienDoublePlantBlock b) {
        return b.getDefaultState().withProperty(AlienDoublePlantBlock.HALF, AlienDoublePlantBlock.Half.LOWER);
    }

    static IBlockState upper(AlienDoublePlantBlock b) {
        return b.getDefaultState().withProperty(AlienDoublePlantBlock.HALF, AlienDoublePlantBlock.Half.UPPER);
    }

    private Interiors() {}
}
