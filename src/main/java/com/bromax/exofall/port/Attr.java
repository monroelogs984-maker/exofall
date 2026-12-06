package com.bromax.exofall.port;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * 1.20.1 attribute modifiers are keyed by UUID, not ResourceLocation. These helpers keep the 1.21.1 branch's
 * ResourceLocation ids and derive a stable UUID from each one.
 */
public final class Attr {
    public static UUID uuid(ResourceLocation id) {
        return UUID.nameUUIDFromBytes(id.toString().getBytes(StandardCharsets.UTF_8));
    }

    public static AttributeModifier mod(ResourceLocation id, double amount, AttributeModifier.Operation op) {
        return new AttributeModifier(uuid(id), id.toString(), amount, op);
    }

    /** NeoForge's addOrReplacePermanentModifier. */
    public static void replacePermanent(AttributeInstance inst, AttributeModifier m) {
        inst.removeModifier(m.getId());
        inst.addPermanentModifier(m);
    }

    /** NeoForge's addOrUpdateTransientModifier. */
    public static void replaceTransient(AttributeInstance inst, AttributeModifier m) {
        inst.removeModifier(m.getId());
        inst.addTransientModifier(m);
    }

    public static boolean has(AttributeInstance inst, ResourceLocation id) {
        return inst.getModifier(uuid(id)) != null;
    }

    public static void remove(AttributeInstance inst, ResourceLocation id) {
        inst.removeModifier(uuid(id));
    }

    private Attr() {}
}
