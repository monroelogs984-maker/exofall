package com.bromax.exofall.block;

import com.bromax.exofall.registry.ModTags;
import net.minecraft.block.BlockBush;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.Random;

/** Two-tall plant (Sapcane, Umbrella Fern) that only grows on meteor soil. States as 1.13+: half=lower|upper. */
public class AlienDoublePlantBlock extends BlockBush {
    public enum Half implements IStringSerializable {
        LOWER, UPPER;

        @Override
        public String getName() {
            return this == LOWER ? "lower" : "upper";
        }
    }

    public static final PropertyEnum<Half> HALF = PropertyEnum.create("half", Half.class);

    public AlienDoublePlantBlock() {
        super(Material.VINE);
        setSoundType(SoundType.PLANT);
        setDefaultState(blockState.getBaseState().withProperty(HALF, Half.LOWER));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, HALF);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(HALF, meta == 1 ? Half.UPPER : Half.LOWER);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(HALF).ordinal();
    }

    @Override
    protected boolean canSustainBush(IBlockState state) {
        return ModTags.ALIEN_SOIL.contains(state.getBlock());
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return super.canPlaceBlockAt(world, pos) && world.isAirBlock(pos.up());
    }

    @Override
    public boolean canBlockStay(World world, BlockPos pos, IBlockState state) {
        if (state.getBlock() != this) return super.canBlockStay(world, pos, state);
        if (state.getValue(HALF) == Half.UPPER) return world.getBlockState(pos.down()).getBlock() == this;
        IBlockState up = world.getBlockState(pos.up());
        return up.getBlock() == this && canSustainBush(world.getBlockState(pos.down()));
    }

    @Override
    protected void checkAndDropBlock(World world, BlockPos pos, IBlockState state) {
        if (canBlockStay(world, pos, state)) return;
        boolean upper = state.getValue(HALF) == Half.UPPER;
        BlockPos lower = upper ? pos.down() : pos;
        BlockPos top = upper ? pos : pos.up();
        if (!upper) dropBlockAsItem(world, pos, state, 0);
        if (world.getBlockState(top).getBlock() == this) world.setBlockState(top, Blocks.AIR.getDefaultState(), 2);
        if (world.getBlockState(lower).getBlock() == this) world.setBlockState(lower, Blocks.AIR.getDefaultState(), 3);
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
        world.setBlockState(pos.up(), getDefaultState().withProperty(HALF, Half.UPPER), 2);
    }

    /** Places both halves (worldgen). */
    public void placeAt(World world, BlockPos lower, int flags) {
        world.setBlockState(lower, getDefaultState(), flags);
        world.setBlockState(lower.up(), getDefaultState().withProperty(HALF, Half.UPPER), flags);
    }

    @Override
    public void onBlockHarvested(World world, BlockPos pos, IBlockState state, EntityPlayer player) {
        if (state.getValue(HALF) == Half.UPPER && world.getBlockState(pos.down()).getBlock() == this) {
            if (!player.capabilities.isCreativeMode) dropBlockAsItem(world, pos.down(), world.getBlockState(pos.down()), 0);
            world.setBlockToAir(pos.down());
        }
        super.onBlockHarvested(world, pos, state, player);
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return state.getValue(HALF) == Half.UPPER ? Items.AIR : Item.getItemFromBlock(this);
    }

    @Override
    public boolean isReplaceable(IBlockAccess world, BlockPos pos) {
        return false;
    }
}
