package com.bromax.exofall.port;

import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.util.ResourceLocation;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** Attribute modifiers keyed by a ResourceLocation (as in 1.21), stored under a UUID made from it. */
public final class Attr {
    /** 1.12 operations: 0 add, 1 multiply base, 2 multiply total. */
    public static final int ADDITION = 0, MULTIPLY_BASE = 1, MULTIPLY_TOTAL = 2;

    public static UUID uuid(ResourceLocation id) {
        return UUID.nameUUIDFromBytes(id.toString().getBytes(StandardCharsets.UTF_8));
    }

    public static AttributeModifier mod(ResourceLocation id, double amount, int op) {
        return new AttributeModifier(uuid(id), id.toString(), amount, op);
    }

    public static void replacePermanent(IAttributeInstance inst, AttributeModifier m) {
        AttributeModifier old = inst.getModifier(m.getID());
        if (old != null) inst.removeModifier(old);
        inst.applyModifier(m);
    }

    public static void replaceTransient(IAttributeInstance inst, AttributeModifier m) {
        AttributeModifier old = inst.getModifier(m.getID());
        if (old != null) inst.removeModifier(old);
        inst.applyModifier(m.setSaved(false));
    }

    public static boolean has(IAttributeInstance inst, ResourceLocation id) {
        return inst.getModifier(uuid(id)) != null;
    }

    public static void remove(IAttributeInstance inst, ResourceLocation id) {
        inst.removeModifier(uuid(id));
    }

    private Attr() {}
}
