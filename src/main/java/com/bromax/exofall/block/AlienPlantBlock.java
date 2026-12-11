package com.bromax.exofall.block;

import com.bromax.exofall.registry.ModTags;
import net.minecraft.block.BlockBush;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

/** A small plant that only grows on meteor soil ({@link ModTags#ALIEN_SOIL}). */
public class AlienPlantBlock extends BlockBush {
    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(0.125, 0, 0.125, 0.875, 0.8125, 0.875);

    public AlienPlantBlock(SoundType sound, int light) {
        super(Material.PLANTS);
        setSoundType(sound);
        setLightLevel(light / 15.0F);
    }

    @Override
    protected boolean canSustainBush(IBlockState state) {
        return ModTags.ALIEN_SOIL.contains(state.getBlock());
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
    }

    @Override
    public boolean isReplaceable(IBlockAccess world, BlockPos pos) {
        return false;
    }

    /** Nectar Bells and Rattlegrass also drop their tree's sapling (8%), unless cut with shears or Silk Touch. */
    @Override
    public void getDrops(net.minecraft.util.NonNullList<net.minecraft.item.ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        super.getDrops(drops, world, pos, state, fortune);
        String sapling = "nectar_bell".equals(getRegistryName().getResourcePath()) ? "combwood_sapling"
                : "rattlegrass".equals(getRegistryName().getResourcePath()) ? "ribwood_sapling" : null;
        if (sapling == null) return;
        net.minecraft.entity.player.EntityPlayer p = harvesters.get();
        if (p != null) {
            net.minecraft.item.ItemStack tool = p.getHeldItemMainhand();
            if (tool.getItem() instanceof net.minecraft.item.ItemShears
                    || net.minecraft.enchantment.EnchantmentHelper.getEnchantmentLevel(net.minecraft.init.Enchantments.SILK_TOUCH, tool) > 0) return;
        }
        java.util.Random r = world instanceof net.minecraft.world.World ? ((net.minecraft.world.World) world).rand : RANDOM;
        net.minecraft.block.Block b = net.minecraft.block.Block.getBlockFromName("exofall:" + sapling);
        if (b != null && r.nextFloat() < 0.08f) drops.add(new net.minecraft.item.ItemStack(b));
    }
}
