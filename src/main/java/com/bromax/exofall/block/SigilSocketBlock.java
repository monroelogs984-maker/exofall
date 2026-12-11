package com.bromax.exofall.block;

import com.bromax.exofall.entity.boss.Arenas;
import com.bromax.exofall.item.SigilItem;
import com.bromax.exofall.world.MeteorStyle;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.Random;

/**
 * Sits in the arena's door post, facing out. Using the matching meteor's sigil on it opens the Sigil Seal
 * and wakes the boss, which lies dormant in the arena until someone walks in. Unbreakable.
 */
public class SigilSocketBlock extends BlockHorizontal {
    private final MeteorStyle kind;

    /** One socket block per meteor kind (1.12.2 block metadata can't hold 4 facings x 5 kinds). */
    public SigilSocketBlock(MeteorStyle kind) {
        super(Material.ROCK);
        this.kind = kind;
        setBlockUnbreakable();
        setResistance(6000000.0F);
        setLightLevel(5 / 15.0F);
        setSoundType(SoundType.STONE);
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
    }

    public MeteorStyle kind() {
        return kind;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(FACING, EnumFacing.getHorizontal(meta & 3));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hx, float hy, float hz, int meta, EntityLivingBase placer) {
        return getDefaultState().withProperty(FACING, placer.getHorizontalFacing().getOpposite());
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                    EnumFacing side, float hx, float hy, float hz) {
        ItemStack stack = player.getHeldItem(hand);
        if (!(stack.getItem() instanceof SigilItem)) {
            if (!world.isRemote && hand == EnumHand.MAIN_HAND) {
                player.sendStatusMessage(new TextComponentTranslation("block.exofall.sigil_socket.hint", SigilItem.nameFor(kind)), true);
            }
            return true;
        }
        if (world.isRemote) return true;
        SigilItem sigil = (SigilItem) stack.getItem();
        if (sigil.style() != kind) {
            player.sendStatusMessage(new TextComponentTranslation("block.exofall.sigil_socket.wrong", SigilItem.nameFor(kind)), true);
            return false;
        }
        if (Arenas.awaken(world, pos, state, player)) {
            if (!player.capabilities.isCreativeMode) stack.shrink(1);
            return true;
        }
        return false;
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
