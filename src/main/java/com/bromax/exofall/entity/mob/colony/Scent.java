package com.bromax.exofall.entity.mob.colony;

import com.bromax.exofall.Exofall;
import com.bromax.exofall.config.ExofallConfig;
import com.bromax.exofall.item.BaubleEvents;
import com.bromax.exofall.registry.ModEffects;
import com.bromax.exofall.registry.ModItems;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.TickEvent;
import org.joml.Vector3f;

/**
 * The colony's scent trails. A marked player is hunted by soldier ants from far off and leaves a visible orange
 * trail. Water washes it off; the Mute Gland makes it fade several times faster and makes mobs lose you sooner.
 */
@EventBusSubscriber(modid = Exofall.MOD_ID)
public final class Scent {
    public static final DustParticleOptions TRAIL = new DustParticleOptions(new Vector3f(1.0f, 0.45f, 0.1f), 1.1f);

    public static boolean marked(LivingEntity e) {
        return e.hasEffect(ModEffects.SCENTED.get());
    }

    public static void mark(LivingEntity e) {
        int ticks = ExofallConfig.SCENT_TICKS.get();
        if (BaubleEvents.wearing(e, ModItems.MUTE_GLAND.get())) ticks /= ExofallConfig.MUTE_SCENT_FACTOR.get();
        e.addEffect(new MobEffectInstance(ModEffects.SCENTED.get(), Math.max(20, ticks), 0, false, false, true));
        e.level().playSound(null, e.blockPosition(), SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.HOSTILE, 1.2f, 0.6f);
        if (e instanceof Player p) p.displayClientMessage(Component.translatable("message.exofall.scented"), true);
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Player p = event.player;
        if (!(p.level() instanceof ServerLevel level) || !marked(p)) return;
        if (p.isInWater()) {
            p.removeEffect(ModEffects.SCENTED.get());
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.SPLASH, p.getX(), p.getY() + 0.6, p.getZ(), 30, 0.4, 0.4, 0.4, 0.1);
            level.playSound(null, p.blockPosition(), SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 0.7f, 1.4f);
            p.displayClientMessage(Component.translatable("message.exofall.scent_washed"), true);
            return;
        }
        if (p.tickCount % 6 == 0) level.sendParticles(TRAIL, p.getX(), p.getY() + 0.1, p.getZ(), 2, 0.2, 0.02, 0.2, 0);
    }

    /** Mute Gland: mobs notice (and keep sight of) the wearer from less far. */
    @SubscribeEvent
    public static void visibility(LivingEvent.LivingVisibilityEvent event) {
        if (event.getEntity() instanceof Player p && !marked(p) && BaubleEvents.wearing(p, ModItems.MUTE_GLAND.get()))
            event.modifyVisibility(ExofallConfig.MUTE_SIGHT.get());
    }

    private Scent() {}
}
