package com.bromax.exofall.port.anim;

import com.bromax.exofall.network.ExoNet;
import net.minecraft.entity.Entity;
import software.bernie.geckolib3.core.IAnimatable;
import software.bernie.geckolib3.core.manager.AnimationData;
import software.bernie.geckolib3.core.manager.AnimationFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * GeckoLib 4's GeoEntity shape for GeckoLib 3: implement {@link #registerControllers(ControllerRegistrar)} and
 * {@link #getAnimatableInstanceCache()}; {@link #triggerAnim} works from either side (the server sends it to
 * everyone tracking the entity).
 */
public interface GeoEntity extends IAnimatable {
    /** Controllers by owner, for triggers (client side). */
    Map<Object, Map<String, AnimationController<?>>> CONTROLLERS = new WeakHashMap<>();

    void registerControllers(ControllerRegistrar controllers);

    AnimationFactory getAnimatableInstanceCache();

    @Override
    default void registerControllers(AnimationData data) {
        Map<String, AnimationController<?>> byName = new HashMap<>();
        synchronized (CONTROLLERS) {
            CONTROLLERS.put(this, byName);
        }
        registerControllers(new ControllerRegistrar(data, byName));
    }

    @Override
    default AnimationFactory getFactory() {
        return getAnimatableInstanceCache();
    }

    default void triggerAnim(String controller, String key) {
        Entity self = (Entity) this;
        if (self.world.isRemote) applyTrigger(controller, key);
        else ExoNet.sendTrigger(self, controller, key);
    }

    default void applyTrigger(String controller, String key) {
        Map<String, AnimationController<?>> byName;
        synchronized (CONTROLLERS) {
            byName = CONTROLLERS.get(this);
        }
        AnimationController<?> c = byName == null ? null : byName.get(controller);
        if (c != null) c.trigger(key);
    }

    static AnimationFactory createInstanceCache(GeoEntity self) {
        return new AnimationFactory(self);
    }
}
