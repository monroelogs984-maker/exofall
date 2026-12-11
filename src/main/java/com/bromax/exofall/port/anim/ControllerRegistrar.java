package com.bromax.exofall.port.anim;

import software.bernie.geckolib3.core.manager.AnimationData;

import java.util.Map;

/** GeckoLib 4's ControllerRegistrar over GeckoLib 3's AnimationData. */
public final class ControllerRegistrar {
    private final AnimationData data;
    private final Map<String, AnimationController<?>> byName;

    ControllerRegistrar(AnimationData data, Map<String, AnimationController<?>> byName) {
        this.data = data;
        this.byName = byName;
    }

    public ControllerRegistrar add(AnimationController<?> controller) {
        data.addAnimationController(controller.gl3());
        byName.put(controller.getName(), controller);
        return this;
    }
}
