package com.bromax.exofall.block;

import com.bromax.exofall.registry.ModBlocks;
import com.bromax.exofall.world.MeteorStyle;
import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.Random;

/**
 * A meteor's bug nest: a lump riddled with holes that keeps letting out that meteor's bugs while a player is near
 * (see {@link NestBlockEntity}). Found in the Warrens and in the shacks above them. Breaking it drops experience.
 */
public class NestBlock extends Block implements ITileEntityProvider {
    private final MeteorStyle style;

    public NestBlock(MeteorStyle style, Material mat, MapColor color, SoundType sound) {
        super(mat, color);
        this.style = style;
        setHardness(4.0F);
        setResistance(6.0F);
        setSoundType(sound);
        setHarvestLevel(mat == Material.WOOD ? "axe" : mat == Material.SAND || mat == Material.GROUND ? "shovel" : "pickaxe", 0);
    }

    public MeteorStyle style() {
        return style;
    }

    public static IBlockState forStyle(MeteorStyle style) {
        return ModBlocks.NESTS.get(style).get().getDefaultState();
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new NestBlockEntity();
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return Items.AIR;
    }

    @Override
    public int getExpDrop(IBlockState state, IBlockAccess world, BlockPos pos, int fortune) {
        Random r = world instanceof World ? ((World) world).rand : new Random();
        return 15 + r.nextInt(15) + r.nextInt(15);
    }

    /** Something always stirring in the holes. */
    @Override
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random r) {
        if (r.nextInt(3) != 0) return;
        EnumParticleTypes p;
        switch (style) {
            case SWAMP: p = EnumParticleTypes.TOWN_AURA; break;
            case HIVE: p = EnumParticleTypes.DRIP_LAVA; break;
            case RAINFOREST: p = EnumParticleTypes.SPELL_MOB_AMBIENT; break;
            default: p = EnumParticleTypes.SUSPENDED_DEPTH; break;
        }
        double x = pos.getX() + r.nextDouble(), y = pos.getY() + (style == MeteorStyle.HIVE ? 0.05 : 0.6 + r.nextDouble() * 0.5),
                z = pos.getZ() + r.nextDouble();
        world.spawnParticle(p, x, y, z, 0, 0.02, 0);
        if (r.nextInt(4) == 0) world.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 0, 0.03, 0);
    }
}
