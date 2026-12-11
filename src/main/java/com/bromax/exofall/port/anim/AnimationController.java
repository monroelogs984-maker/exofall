package com.bromax.exofall.port.anim;

import software.bernie.geckolib3.core.IAnimatable;
import software.bernie.geckolib3.core.event.predicate.AnimationEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * GeckoLib 4's AnimationController shape (handler + triggerable one-shots + speed handler) over a GeckoLib 3
 * controller. A triggered animation overrides the handler until it ends (or, for a held one, until the next
 * trigger or {@link #stopTriggered()}).
 */
public final class AnimationController<T extends GeoEntity> {
    public interface Handler<T extends GeoEntity> {
        PlayState handle(AnimationState<T> state);
    }

    private final T animatable;
    private final String name;
    private final Handler<T> handler;
    private final Map<String, RawAnimation> triggers = new HashMap<>();
    private Function<T, Double> speed;
    private final software.bernie.geckolib3.core.controller.AnimationController<IAnimatable> gl3;
    private RawAnimation triggered;
    private boolean triggerStart;

    public AnimationController(T animatable, String name, int transitionTicks, Handler<T> handler) {
        this.animatable = animatable;
        this.name = name;
        this.handler = handler;
        this.gl3 = new software.bernie.geckolib3.core.controller.AnimationController<IAnimatable>(animatable, name, transitionTicks, this::predicate);
    }

    public AnimationController<T> triggerableAnim(String key, RawAnimation anim) {
        triggers.put(key, anim);
        return this;
    }

    public AnimationController<T> setAnimationSpeedHandler(Function<T, Double> speed) {
        this.speed = speed;
        return this;
    }

    public String getName() {
        return name;
    }

    software.bernie.geckolib3.core.controller.AnimationController<IAnimatable> gl3() {
        return gl3;
    }

    /** Client side: start the one-shot registered under {@code key}. */
    public void trigger(String key) {
        RawAnimation a = triggers.get(key);
        if (a == null) return;
        triggered = a;
        triggerStart = true;
    }

    public void stopTriggered() {
        triggered = null;
    }

    private <E extends IAnimatable> software.bernie.geckolib3.core.PlayState predicate(AnimationEvent<E> event) {
        if (speed != null) gl3.setAnimationSpeed(speed.apply(animatable));
        if (triggered != null) {
            if (triggerStart) {
                triggerStart = false;
                gl3.markNeedsReload();
                gl3.setAnimation(triggered.builder());
                return software.bernie.geckolib3.core.PlayState.CONTINUE;
            }
            if (!triggered.finite() || gl3.getAnimationState() != software.bernie.geckolib3.core.AnimationState.Stopped) {
                return software.bernie.geckolib3.core.PlayState.CONTINUE;
            }
            triggered = null;
            gl3.markNeedsReload();
        }
        PlayState ps = handler.handle(new AnimationState<>(event, this));
        return ps == PlayState.CONTINUE ? software.bernie.geckolib3.core.PlayState.CONTINUE : software.bernie.geckolib3.core.PlayState.STOP;
    }
}
