package com.bromax.exofall.world;

import net.minecraft.block.BlockColored;
import net.minecraft.block.BlockDirt;
import net.minecraft.block.BlockSandStone;
import net.minecraft.block.BlockStone;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;

/**
 * 1.12.2 stand-ins for the 1.17+ blocks the 1.20.1 generator builds with. Every generator goes through
 * these, so a stand-in is changed in one place (or swapped for an Exofall block later).
 */
public final class Palette {
    private static IBlockState clay(EnumDyeColor c) {
        return Blocks.STAINED_HARDENED_CLAY.getDefaultState().withProperty(BlockColored.COLOR, c);
    }

    public static final IBlockState AIR = Blocks.AIR.getDefaultState();
    public static final IBlockState WATER = Blocks.WATER.getDefaultState();
    public static final IBlockState STONE = Blocks.STONE.getDefaultState();
    public static final IBlockState COARSE_DIRT = Blocks.DIRT.getDefaultState().withProperty(BlockDirt.VARIANT, BlockDirt.DirtType.COARSE_DIRT);
    public static final IBlockState PODZOL = Blocks.DIRT.getDefaultState().withProperty(BlockDirt.VARIANT, BlockDirt.DirtType.PODZOL);
    public static final IBlockState SMOOTH_SANDSTONE = Blocks.SANDSTONE.getDefaultState().withProperty(BlockSandStone.TYPE, BlockSandStone.EnumType.SMOOTH);
    public static final IBlockState RED_SAND = Blocks.SAND.getStateFromMeta(1);
    public static final IBlockState TERRACOTTA = Blocks.HARDENED_CLAY.getDefaultState();
    public static final IBlockState BROWN_TERRACOTTA = clay(EnumDyeColor.BROWN);
    public static final IBlockState RED_TERRACOTTA = clay(EnumDyeColor.RED);
    public static final IBlockState MOSSY_STONE_BRICKS = Blocks.STONEBRICK.getStateFromMeta(1);

    // ---- stand-ins for blocks 1.12.2 doesn't have
    /** mud: dark, soft swamp floor */
    public static final IBlockState MUD = Blocks.SOUL_SAND.getDefaultState();
    /** packed mud */
    public static final IBlockState PACKED_MUD = clay(EnumDyeColor.BROWN);
    /** mud bricks */
    public static final IBlockState MUD_BRICKS = Blocks.BRICK_BLOCK.getDefaultState();
    /** honeycomb block */
    public static final IBlockState HONEYCOMB_BLOCK = clay(EnumDyeColor.ORANGE);
    /** honey block (see-through orange) */
    public static final IBlockState HONEY_BLOCK = Blocks.STAINED_GLASS.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.ORANGE);
    /** moss block */
    public static final IBlockState MOSS_BLOCK = Blocks.GRASS.getDefaultState();
    /** rooted dirt */
    public static final IBlockState ROOTED_DIRT = COARSE_DIRT;
    /** shroomlight and the froglights */
    public static final IBlockState SHROOMLIGHT = Blocks.GLOWSTONE.getDefaultState();
    public static final IBlockState OCHRE_FROGLIGHT = Blocks.GLOWSTONE.getDefaultState();
    public static final IBlockState VERDANT_FROGLIGHT = Blocks.SEA_LANTERN.getDefaultState();
    public static final IBlockState PEARLESCENT_FROGLIGHT = Blocks.SEA_LANTERN.getDefaultState();
    /** tuff */
    public static final IBlockState TUFF = Blocks.STONE.getDefaultState().withProperty(BlockStone.VARIANT, BlockStone.EnumType.ANDESITE);
    /** cobbled deepslate */
    public static final IBlockState COBBLED_DEEPSLATE = Blocks.COBBLESTONE.getDefaultState();
    /** calcite */
    public static final IBlockState CALCITE = Blocks.STONE.getDefaultState().withProperty(BlockStone.VARIANT, BlockStone.EnumType.DIORITE);
    /** bee nest (a rare lump in the hive comb) */
    public static final IBlockState BEE_NEST = Blocks.HAY_BLOCK.getDefaultState();
    /** lantern (hanging light) */
    public static final IBlockState LANTERN = Blocks.GLOWSTONE.getDefaultState();

    private Palette() {}
}
