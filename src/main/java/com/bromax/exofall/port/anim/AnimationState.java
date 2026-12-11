package com.bromax.exofall.port.anim;

import software.bernie.geckolib3.core.event.predicate.AnimationEvent;

/** GeckoLib 4's AnimationState over a GeckoLib 3 AnimationEvent. */
public final class AnimationState<T extends GeoEntity> {
    private final AnimationEvent<?> event;
    private final AnimationController<T> controller;

    AnimationState(AnimationEvent<?> event, AnimationController<T> controller) {
        this.event = event;
        this.controller = controller;
    }

    @SuppressWarnings("unchecked")
    public T getAnimatable() {
        return (T) event.getAnimatable();
    }

    public boolean isMoving() {
        return event.isMoving();
    }

    public float getPartialTick() {
        return event.getPartialTick();
    }

    public PlayState setAndContinue(RawAnimation anim) {
        controller.gl3().setAnimation(anim.builder());
        return PlayState.CONTINUE;
    }

    public AnimationController<T> getController() {
        return controller;
    }
}
