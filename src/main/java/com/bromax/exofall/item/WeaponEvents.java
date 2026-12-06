package com.bromax.exofall.item;

import com.bromax.exofall.Exofall;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.entity.living.LivingDamageEvent;

@EventBusSubscriber(modid = Exofall.MOD_ID)
public final class WeaponEvents {
    /** Royal Grandhammer lifesteal: heal for a share of the melee damage that actually landed. */
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        if (event.getSource().getDirectEntity() != attacker) return;
        ItemStack held = attacker.getMainHandItem();
        if (held.getItem() instanceof ExofallWeaponItem w && w.kind == ExofallWeaponItem.Kind.GRANDHAMMER
                && event.getAmount() > 0) {
            attacker.heal(event.getAmount() * com.bromax.exofall.config.ExofallConfig.GRANDHAMMER_LIFESTEAL.get().floatValue());
        }
    }

    private WeaponEvents() {}
}
