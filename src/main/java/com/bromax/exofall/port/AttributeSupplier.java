package com.bromax.exofall.port;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.IAttribute;
import net.minecraft.entity.ai.attributes.IAttributeInstance;

import java.util.LinkedHashMap;
import java.util.Map;

/** 1.20's attribute builder: collected per entity class, applied in applyEntityAttributes. */
public final class AttributeSupplier {
    public static final class Builder {
        private final Map<IAttribute, Double> values = new LinkedHashMap<>();

        public Builder add(IAttribute attribute, double value) {
            values.put(attribute, value);
            return this;
        }

        public Builder add(IAttribute attribute) {
            values.putIfAbsent(attribute, attribute.getDefaultValue());
            return this;
        }

        public Builder build() {
            return this;
        }

        public void applyTo(EntityLivingBase e) {
            for (Map.Entry<IAttribute, Double> v : values.entrySet()) {
                IAttributeInstance i = e.getEntityAttribute(v.getKey());
                if (i == null) i = e.getAttributeMap().registerAttribute(v.getKey());
                i.setBaseValue(v.getValue());
            }
        }
    }

    private AttributeSupplier() {}
}
