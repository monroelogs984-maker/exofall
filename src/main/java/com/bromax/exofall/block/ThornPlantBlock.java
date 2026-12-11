package com.bromax.exofall.block;

import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Snaretongue and Dunespine: slows whatever walks into it and nips it while it keeps moving,
 * like a sweet berry bush. Easy to see and easy to walk around.
 */
public class ThornPlantBlock extends AlienPlantBlock {
    public static final DamageSource THORNS = new DamageSource("exofall.thorns");

    public ThornPlantBlock() {
        super(SoundType.PLANT, 0);
    }

    @Override
    public void onEntityCollidedWithBlock(World world, BlockPos pos, IBlockState state, Entity entity) {
        if (!(entity instanceof EntityLivingBase)) return;
        entity.motionX *= 0.8;
        entity.motionZ *= 0.8;
        if (entity.motionY > 0) entity.motionY *= 0.75;
        if (world.isRemote) return;
        if (BlockUtil.moved(entity, 0.003)) entity.attackEntityFrom(THORNS, 1.0F);
    }
}
