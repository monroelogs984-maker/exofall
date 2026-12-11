package com.bromax.exofall.client.render;

import com.bromax.exofall.Exofall;
import net.minecraft.util.ResourceLocation;
import software.bernie.geckolib3.core.IAnimatable;
import software.bernie.geckolib3.model.AnimatedGeoModel;

/** GeckoLib 4's DefaultedEntityGeoModel layout: geo/entity/&lt;name&gt;.geo.json, textures/entity/&lt;name&gt;.png, animations/entity/&lt;name&gt;.animation.json. */
public class ExoGeoModel<T extends IAnimatable> extends AnimatedGeoModel<T> {
    final String name;
    private final ResourceLocation model, texture, animation;
    final ResourceLocation glowmask;

    public ExoGeoModel(String name) {
        this.name = name;
        model = Exofall.id("geo/entity/" + name + ".geo.json");
        texture = Exofall.id("textures/entity/" + name + ".png");
        animation = Exofall.id("animations/entity/" + name + ".animation.json");
        glowmask = Exofall.id("textures/entity/" + name + "_glowmask.png");
    }

    @Override public ResourceLocation getModelLocation(T object) { return model; }
    @Override public ResourceLocation getTextureLocation(T object) { return texture; }
    @Override public ResourceLocation getAnimationFileLocation(T animatable) { return animation; }
}
