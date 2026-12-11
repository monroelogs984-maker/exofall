package com.bromax.exofall.effect;

import com.bromax.exofall.config.ExofallConfig;
import com.bromax.exofall.registry.ModEffects;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;

/**
 * Stacking bleed. Each stack deals 1 damage a second; a hit adds a stack (max 3) and tops the timer back up to at
 * least 2 s while keeping its once-a-second rhythm, so a fast combo bleeds every second instead of resetting it.
 */
public class BleedingEffect extends ExoPotion {
    public static final int MAX_STACKS = 3;
    public static final int DURATION = 41;
    /** No attacker, so no knockback; see {@link #performEffect} for the immunity window. */
    public static final DamageSource BLEED = new DamageSource("exofall.bleed").setDamageBypassesArmor();

    public BleedingEffect() {
        super("bleeding", true, 0x8E1F24);
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return duration % 20 == 1 && duration < DURATION;
    }

    /** Ignores the post-hit immunity window, so it never eats the next sword hit. */
    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        int resist = entity.hurtResistantTime;
        entity.hurtResistantTime = 0;
        entity.attackEntityFrom(BLEED, amplifier + 1);
        entity.hurtResistantTime = resist;
    }

    /** Adds one bleed stack to {@code target}. */
    public static void addStack(EntityLivingBase target, EntityLivingBase source) {
        PotionEffect cur = target.getActivePotionEffect(ModEffects.BLEEDING.get());
        int amp = 0;
        int dur = DURATION;
        if (cur != null) {
            amp = Math.min(ExofallConfig.LONGSWORD_BLEED_STACKS - 1, cur.getAmplifier() + 1);
            int d = cur.getDuration();
            dur = d >= DURATION ? d : d + 20 * (int) Math.ceil((DURATION - d) / 20.0);
        }
        target.addPotionEffect(new PotionEffect(ModEffects.BLEEDING.get(), dur, amp, false, true));
    }
}
