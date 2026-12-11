package com.bromax.exofall.registry;

import com.bromax.exofall.effect.BleedingEffect;
import com.bromax.exofall.effect.ExoPotion;
import com.bromax.exofall.port.Attributes;
import com.bromax.exofall.port.DeferredHolder;
import net.minecraft.potion.Potion;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class ModEffects {
    /** Serrated Longsword: 1 damage per second per stack (amplifier + 1 stacks, max 3). */
    public static final DeferredHolder<Potion, Potion> BLEEDING = new DeferredHolder<>("bleeding", new BleedingEffect());

    /** Quadblade of the Sands: -10% movement speed. */
    public static final DeferredHolder<Potion, Potion> SANDBOUND = new DeferredHolder<>("sandbound",
            new ExoPotion("sandbound", true, 0xC8A060)
                    .registerPotionAttributeModifier(Attributes.MOVEMENT_SPEED, "5e4a1c2e-3b8d-4f61-9a0e-7c2d51b0a301", -0.10, 2));

    /** Colony scent: soldier ants hunt you from far off. Washed off by water. Effect logic in entity/mob/colony/Scent. */
    public static final DeferredHolder<Potion, Potion> SCENTED = new DeferredHolder<>("scented", new ExoPotion("scented", true, 0xFF7A20));

    @SubscribeEvent
    public void register(RegistryEvent.Register<Potion> event) {
        event.getRegistry().registerAll(BLEEDING.get(), SANDBOUND.get(), SCENTED.get());
    }
}
