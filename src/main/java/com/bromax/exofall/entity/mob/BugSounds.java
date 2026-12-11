package com.bromax.exofall.entity.mob;

import net.minecraft.util.SoundEvent;

import javax.annotation.Nullable;

public final class BugSounds {
    @Nullable private final SoundEvent ambient, hurt, death, step;
    private final float pitch, volume;

    public BugSounds(@Nullable SoundEvent ambient, @Nullable SoundEvent hurt, @Nullable SoundEvent death,
                     @Nullable SoundEvent step, float pitch, float volume) {
        this.ambient = ambient; this.hurt = hurt; this.death = death; this.step = step; this.pitch = pitch; this.volume = volume;
    }

    public static BugSounds of(SoundEvent ambient, SoundEvent hurt, SoundEvent death, SoundEvent step, float pitch) {
        return new BugSounds(ambient, hurt, death, step, pitch, 1.0f);
    }

    @Nullable public SoundEvent ambient() { return ambient; }
    @Nullable public SoundEvent hurt() { return hurt; }
    @Nullable public SoundEvent death() { return death; }
    @Nullable public SoundEvent step() { return step; }
    public float pitch() { return pitch; }
    public float volume() { return volume; }
}
