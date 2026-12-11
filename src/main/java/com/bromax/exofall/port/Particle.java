package com.bromax.exofall.port;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.World;

/** A particle with its 1.12 arguments (1.20's ParticleOptions): block dust carries the state id. */
public final class Particle {
    public final EnumParticleTypes type;
    public final int[] args;

    public Particle(EnumParticleTypes type, int... args) {
        this.type = type;
        this.args = args;
    }

    public static Particle of(EnumParticleTypes type) {
        return new Particle(type);
    }

    public static Particle block(IBlockState state) {
        return new Particle(EnumParticleTypes.BLOCK_CRACK, Block.getStateId(state));
    }

    public static Particle dust(IBlockState state) {
        return new Particle(EnumParticleTypes.FALLING_DUST, Block.getStateId(state));
    }

    /** ServerLevel.sendParticles. */
    public void send(World w, double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
        E.sendParticles(w, type, x, y, z, count, dx, dy, dz, speed, args);
    }

    /** Level.addParticle (client). */
    public void add(World w, double x, double y, double z, double vx, double vy, double vz) {
        w.spawnParticle(type, x, y, z, vx, vy, vz, args);
    }
}
