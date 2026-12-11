package com.bromax.exofall.block;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

import java.util.Random;

/** Sigil Seal: fills the arena door until the sigil opens it; closes again behind the players while the boss fight lasts. */
public class SealBlock extends Block {
    public SealBlock() {
        super(Material.ROCK, MapColor.PURPLE);
        setBlockUnbreakable();
        setResistance(6000000.0F);
        setLightLevel(9 / 15.0F);
        setSoundType(SoundType.GLASS);
    }

    @Override
    public EnumPushReaction getMobilityFlag(IBlockState state) {
        return EnumPushReaction.BLOCK;
    }

    @Override
    public boolean canEntityDestroy(IBlockState state, IBlockAccess world, BlockPos pos, Entity entity) {
        return false;
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return Items.AIR;
    }
}
