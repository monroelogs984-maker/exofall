package com.bromax.exofall.block.shape;

import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Places an {@link ExoSlab}; using it on a half slab of the same kind fills it to a double slab. */
public class ExoSlabItem extends ItemBlock {
    public ExoSlabItem(ExoSlab slab) {
        super(slab);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        ItemStack stack = player.getHeldItem(hand);
        if (stack.isEmpty() || !player.canPlayerEdit(pos.offset(facing), facing, stack)) return EnumActionResult.FAIL;
        // the clicked slab itself
        if (tryFill(world, pos, facing, stack, player, true)) return EnumActionResult.SUCCESS;
        // the half slab in the cell the new slab would go into
        if (tryFill(world, pos.offset(facing), facing, stack, player, false)) return EnumActionResult.SUCCESS;
        return super.onItemUse(player, world, pos, hand, facing, hitX, hitY, hitZ);
    }

    private boolean tryFill(World world, BlockPos pos, EnumFacing facing, ItemStack stack, EntityPlayer player, boolean clicked) {
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() != block) return false;
        ExoSlab.Type t = state.getValue(ExoSlab.TYPE);
        if (t == ExoSlab.Type.DOUBLE) return false;
        if (clicked && !(t == ExoSlab.Type.BOTTOM && facing == EnumFacing.UP || t == ExoSlab.Type.TOP && facing == EnumFacing.DOWN)) return false;
        IBlockState full = state.withProperty(ExoSlab.TYPE, ExoSlab.Type.DOUBLE);
        if (world.checkNoEntityCollision(full.getCollisionBoundingBox(world, pos).offset(pos)) && world.setBlockState(pos, full, 11)) {
            SoundType s = block.getSoundType(full, world, pos, player);
            world.playSound(player, pos, s.getPlaceSound(), SoundCategory.BLOCKS, (s.getVolume() + 1.0F) / 2.0F, s.getPitch() * 0.8F);
            stack.shrink(1);
            return true;
        }
        return false;
    }

    @Override
    public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side, EntityPlayer player, ItemStack stack) {
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() == block && state.getValue(ExoSlab.TYPE) != ExoSlab.Type.DOUBLE) return true;
        IBlockState next = world.getBlockState(pos.offset(side));
        if (next.getBlock() == block && next.getValue(ExoSlab.TYPE) != ExoSlab.Type.DOUBLE) return true;
        return super.canPlaceBlockOnSide(world, pos, side, player, stack);
    }
}
