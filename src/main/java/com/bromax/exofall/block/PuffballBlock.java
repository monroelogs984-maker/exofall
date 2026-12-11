package com.bromax.exofall.block;

import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** A puffball that bursts spores over whatever tramples it: a short slow. Sneaking past is safe. */
public class PuffballBlock extends AlienPlantBlock {
    public PuffballBlock() {
        super(SoundType.CLOTH, 0);
    }

    @Override
    public void onEntityCollidedWithBlock(World world, BlockPos pos, IBlockState state, Entity entity) {
        if (!(world instanceof WorldServer) || BlockUtil.isExofallMob(entity) || entity.isSneaking()) return;
        if (!(entity instanceof EntityLivingBase)) return;
        EntityLivingBase living = (EntityLivingBase) entity;
        if (living.isPotionActive(MobEffects.SLOWNESS)) return;
        living.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 40, 0));
        ((WorldServer) world).spawnParticle(EnumParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 30, 0.35, 0.4, 0.35, 0.02);
        world.playSound(null, pos, SoundEvents.BLOCK_CLOTH_BREAK, SoundCategory.BLOCKS, 0.9F, 0.6F);
    }
}
