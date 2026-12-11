package com.bromax.exofall.port.anim;

import software.bernie.geckolib3.core.builder.AnimationBuilder;

/** GeckoLib 4's RawAnimation shape over a GeckoLib 3 AnimationBuilder (built once, so GL3 sees the same chain). */
public final class RawAnimation {
    private final AnimationBuilder builder = new AnimationBuilder();
    private boolean hold, once;

    private RawAnimation() {}

    public static RawAnimation begin() {
        return new RawAnimation();
    }

    public RawAnimation thenLoop(String name) {
        builder.loop(name);
        return this;
    }

    public RawAnimation thenPlay(String name) {
        builder.playOnce(name);
        once = true;
        return this;
    }

    public RawAnimation thenPlayAndHold(String name) {
        builder.playAndHold(name);
        hold = true;
        return this;
    }

    AnimationBuilder builder() {
        return builder;
    }

    /** Ends by itself (play, not loop or hold). */
    boolean finite() {
        return once && !hold;
    }
}
