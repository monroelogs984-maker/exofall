package com.bromax.exofall.item;

import com.bromax.exofall.effect.BleedingEffect;
import com.bromax.exofall.entity.boss.ExofallBoss;
import com.bromax.exofall.registry.ModEffects;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.Tags;

/** Exofall's legendary boss weapons. Each kind has one on-hit effect; lifesteal lives in {@link WeaponEvents}. */
public class ExofallWeaponItem extends MeteorSwordItem {
    public enum Kind { QUADBLADE, GRANDHAMMER, SCYTHE, LONGSWORD, PINCER }

    // perk values (launch, lifesteal, Sandbound time) are in the config: config/ExofallConfig "gear.weapons"

    public final Kind kind;

    public ExofallWeaponItem(Kind kind, double damage, double speed, Properties props) {
        super(damage, speed, props);
        this.kind = kind;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!attacker.level().isClientSide) {
            switch (kind) {
                case QUADBLADE -> target.addEffect(new MobEffectInstance(ModEffects.SANDBOUND.get(), com.bromax.exofall.config.ExofallConfig.QUADBLADE_SLOW_TICKS.get(), 0), attacker);
                case LONGSWORD -> BleedingEffect.addStack(target, attacker);
                case SCYTHE -> launch(target, attacker);
                case GRANDHAMMER, PINCER -> { }
            }
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    private void launch(LivingEntity target, LivingEntity attacker) {
        double speed = com.bromax.exofall.config.ExofallConfig.SCYTHE_LAUNCH_SPEED.get();
        if (speed <= 0 || target instanceof ExofallBoss || target.getType().is(Tags.EntityTypes.BOSSES)) return;
        if (attacker instanceof Player p) {
            if (p.getCooldowns().isOnCooldown(this)) return;
            p.getCooldowns().addCooldown(this, com.bromax.exofall.config.ExofallConfig.SCYTHE_LAUNCH_COOLDOWN.get());
        }
        Vec3 v = target.getDeltaMovement();
        target.setDeltaMovement(v.x, Math.max(v.y, speed), v.z);
        target.hasImpulse = true;
        target.hurtMarked = true;
    }

    // ---- Trapjaw Pincer: hold use for 0.75 s, release to snap yourself backward

    private static final int CHARGE = 15;

    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(net.minecraft.world.level.Level level, Player player, net.minecraft.world.InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (kind != Kind.PINCER || player.getCooldowns().isOnCooldown(this)) return net.minecraft.world.InteractionResultHolder.pass(stack);
        player.startUsingItem(hand);
        player.playSound(net.minecraft.sounds.SoundEvents.CROSSBOW_LOADING_START, 1.0f, 0.7f);
        return net.minecraft.world.InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return kind == Kind.PINCER ? 72000 : super.getUseDuration(stack);
    }

    @Override
    public net.minecraft.world.item.UseAnim getUseAnimation(ItemStack stack) {
        return kind == Kind.PINCER ? net.minecraft.world.item.UseAnim.BOW : super.getUseAnimation(stack);
    }

    @Override
    public void releaseUsing(ItemStack stack, net.minecraft.world.level.Level level, LivingEntity user, int left) {
        if (kind != Kind.PINCER || !(user instanceof Player p) || getUseDuration(stack) - left < CHARGE) return;
        double power = com.bromax.exofall.config.ExofallConfig.PINCER_LEAP.get();
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
        p.setDeltaMovement(-flat.x * power, 0.55, -flat.z * power);
        p.hasImpulse = true;
        p.hurtMarked = true;
        p.fallDistance = 0;
        p.getCooldowns().addCooldown(this, com.bromax.exofall.config.ExofallConfig.PINCER_COOLDOWN.get());
        level.playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.ANVIL_LAND, net.minecraft.sounds.SoundSource.PLAYERS, 0.7f, 1.9f);
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ToolAction ability) {
        if (kind == Kind.GRANDHAMMER && ability == ToolActions.SWORD_SWEEP) return false;
        return super.canPerformAction(stack, ability);
    }

    @Override
    public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable net.minecraft.world.level.Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.exofall." + kindId() + ".desc").withStyle(ChatFormatting.GRAY));
    }

    private String kindId() {
        return switch (kind) {
            case QUADBLADE -> "quadblade_of_the_sands";
            case GRANDHAMMER -> "royal_grandhammer";
            case SCYTHE -> "glasswing_scythe";
            case LONGSWORD -> "serrated_longsword";
            case PINCER -> "trapjaw_pincer";
        };
    }
}
