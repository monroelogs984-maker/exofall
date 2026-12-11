package com.bromax.exofall.block;

import net.minecraft.block.BlockWeb;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Random;

/** A Bogspinner's web: works like a cobweb, then sags away after 30 s (so spiders don't fill the world with webs). */
public class BogsilkWebBlock extends BlockWeb {
    public static final int LIFETIME = 600;

    public BogsilkWebBlock() {
        setLightOpacity(1);
        setHardness(4.0F);
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote) world.scheduleUpdate(pos, this, LIFETIME);
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        world.setBlockToAir(pos);
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return Items.AIR;
    }

    @Override
    public boolean canSilkHarvest(World world, BlockPos pos, IBlockState state, net.minecraft.entity.player.EntityPlayer player) {
        return false;
    }
}
