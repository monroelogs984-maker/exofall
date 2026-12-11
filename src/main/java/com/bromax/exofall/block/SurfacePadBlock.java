package com.bromax.exofall.block;

import net.minecraft.block.BlockLilyPad;
import net.minecraft.block.SoundType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/**
 * Floats on water like a lily pad. Driftmoss is just a carpet; a Bladderpad pops when stepped on,
 * puffing a slowing gas around it, then is gone.
 */
public class SurfacePadBlock extends BlockLilyPad {
    private final boolean bursts;

    public SurfacePadBlock(boolean bursts) {
        this.bursts = bursts;
        setSoundType(SoundType.PLANT);
    }

    @Override
    public void onEntityWalk(World world, BlockPos pos, Entity entity) {
        if (!bursts || world.isRemote || !(entity instanceof EntityLivingBase)) return;
        world.setBlockToAir(pos);
        world.playSound(null, pos, SoundEvents.ENTITY_GENERIC_EXTINGUISH_FIRE, SoundCategory.BLOCKS, 1.0F, 0.8F);
        for (EntityLivingBase e : world.getEntitiesWithinAABB(EntityLivingBase.class, new AxisAlignedBB(pos).grow(2.5))) {
            e.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 80, 1));
        }
        ((WorldServer) world).spawnParticle(EnumParticleTypes.SPELL_MOB_AMBIENT, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 40, 1.2, 0.5, 1.2, 0.01);
    }
}
