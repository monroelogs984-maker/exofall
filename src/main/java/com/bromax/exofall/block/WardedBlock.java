package com.bromax.exofall.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

import java.util.Random;

/**
 * Unbreakable twin of an arena block. Looks like the block it copies, but can't be mined, blown up, pushed or
 * griefed by withers, and mobs never spawn on it. See ModBlocks.WARDED.
 */
public class WardedBlock extends Block {
    private final boolean seeThrough, leafy;

    public WardedBlock(IBlockState source) {
        super(source.getMaterial(), source.getMapColor(null, null));
        this.leafy = source.getMaterial() == net.minecraft.block.material.Material.LEAVES;
        this.seeThrough = leafy || !source.isOpaqueCube();
        setBlockUnbreakable();
        setResistance(6000000.0F);
        setSoundType(source.getBlock().getSoundType());
        setLightLevel(source.getLightValue() / 15.0F);
        if (seeThrough) setLightOpacity(0);
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return !seeThrough;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return !seeThrough;
    }

    @Override
    public BlockRenderLayer getBlockLayer() {
        return leafy ? BlockRenderLayer.CUTOUT_MIPPED : seeThrough ? BlockRenderLayer.TRANSLUCENT : BlockRenderLayer.SOLID;
    }

    @Override
    public boolean shouldSideBeRendered(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        if (seeThrough && !leafy && world.getBlockState(pos.offset(side)).getBlock() == this) return false;
        return super.shouldSideBeRendered(state, world, pos, side);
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
    public boolean canCreatureSpawn(IBlockState state, IBlockAccess world, BlockPos pos, EntityLiving.SpawnPlacementType type) {
        return false;
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return Items.AIR;
    }
}
