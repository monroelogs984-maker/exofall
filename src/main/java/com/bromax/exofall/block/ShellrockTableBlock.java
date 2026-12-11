package com.bromax.exofall.block;

import com.bromax.exofall.Exofall;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Shellrock Crafting Table: opens the 5x5 grid. */
public class ShellrockTableBlock extends Block {
    public static final int GUI_ID = 0;

    public ShellrockTableBlock() {
        super(Material.ROCK, MapColor.WHITE_STAINED_HARDENED_CLAY);
        setHardness(5.0F);
        setResistance(1200.0F);
        setSoundType(SoundType.STONE);
        setHarvestLevel("pickaxe", 0);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                    EnumFacing side, float hx, float hy, float hz) {
        if (!world.isRemote) player.openGui(Exofall.instance, GUI_ID, world, pos.getX(), pos.getY(), pos.getZ());
        return true;
    }
}
