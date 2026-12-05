package com.bromax.exofall.block;

import com.bromax.exofall.entity.mob.Bug;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;

/** A puffball that bursts spores over whatever tramples it: a short slow. Sneaking past is safe. */
public class PuffballBlock extends AlienPlantBlock {
    public static final MapCodec<PuffballBlock> CODEC = simpleCodec(PuffballBlock::new);

    public PuffballBlock(Properties props) {
        super(props);
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!(level instanceof ServerLevel server) || entity instanceof Bug || entity.isSteppingCarefully()) return;
        if (!(entity instanceof LivingEntity living) || living.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) return;
        living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0));
        server.sendParticles(ParticleTypes.WHITE_ASH, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 30, 0.35, 0.4, 0.35, 0.02);
        level.playSound(null, pos, SoundEvents.FUNGUS_BREAK, SoundSource.BLOCKS, 0.9F, 0.6F);
    }
}
