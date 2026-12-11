package com.bromax.exofall.block;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Random;

/** A Mortar Mason's quick wall: soft enough to dig through, and it crumbles by itself after a minute. */
public class MortarBlock extends Block {
    private static final int LIFE = 1200;

    public MortarBlock() {
        super(Material.GROUND, MapColor.BROWN);
        setHardness(0.6F);
        setSoundType(SoundType.GROUND);
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote) world.scheduleUpdate(pos, this, LIFE + world.rand.nextInt(100));
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        world.destroyBlock(pos, false);
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return Items.AIR;
    }
}
