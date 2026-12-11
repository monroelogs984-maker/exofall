package com.bromax.exofall.item;

import com.bromax.exofall.config.ExofallConfig;
import com.bromax.exofall.effect.BleedingEffect;
import com.bromax.exofall.entity.boss.ExofallBoss;
import com.bromax.exofall.registry.ModEffects;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumAction;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.translation.I18n;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;
import java.util.List;

/** The legendary boss weapons. Perk values (launch, lifesteal, Sandbound time) are in the config, "gear.weapons". */
public class ExofallWeaponItem extends MeteorSwordItem {
    public enum Kind { QUADBLADE, GRANDHAMMER, SCYTHE, LONGSWORD, PINCER }

    public final Kind kind;

    public ExofallWeaponItem(Kind kind, double damage, double speed) {
        super(damage, speed, EnumRarity.EPIC);
        this.kind = kind;
    }

    @Override
    public boolean hitEntity(ItemStack stack, EntityLivingBase target, EntityLivingBase attacker) {
        if (!attacker.world.isRemote) {
            switch (kind) {
                case QUADBLADE: target.addPotionEffect(new PotionEffect(ModEffects.SANDBOUND.get(), ExofallConfig.QUADBLADE_SLOW_TICKS, 0)); break;
                case LONGSWORD: BleedingEffect.addStack(target, attacker); break;
                case SCYTHE: launch(target, attacker); break;
                default: break;
            }
        }
        return super.hitEntity(stack, target, attacker);
    }

    private void launch(EntityLivingBase target, EntityLivingBase attacker) {
        double speed = ExofallConfig.SCYTHE_LAUNCH_SPEED;
        if (speed <= 0 || target instanceof ExofallBoss || !target.isNonBoss()) return;
        if (attacker instanceof EntityPlayer) {
            EntityPlayer p = (EntityPlayer) attacker;
            if (p.getCooldownTracker().hasCooldown(this)) return;
            p.getCooldownTracker().setCooldown(this, ExofallConfig.SCYTHE_LAUNCH_COOLDOWN);
        }
        target.motionY = Math.max(target.motionY, speed);
        target.isAirBorne = true;
        target.velocityChanged = true;
    }

    // ---- Trapjaw Pincer: hold use for 0.75 s, release to snap yourself backward

    private static final int CHARGE = 15;

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (kind != Kind.PINCER) return super.onItemRightClick(world, player, hand);
        if (player.getCooldownTracker().hasCooldown(this)) return new ActionResult<>(EnumActionResult.PASS, stack);
        player.setActiveHand(hand);
        player.playSound(SoundEvents.BLOCK_PISTON_CONTRACT, 1.0f, 0.7f);
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return kind == Kind.PINCER ? 72000 : super.getMaxItemUseDuration(stack);
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return kind == Kind.PINCER ? EnumAction.BOW : super.getItemUseAction(stack);
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityLivingBase user, int left) {
        if (kind != Kind.PINCER || !(user instanceof EntityPlayer) || getMaxItemUseDuration(stack) - left < CHARGE) return;
        EntityPlayer p = (EntityPlayer) user;
        double power = ExofallConfig.PINCER_LEAP;
        Vec3d look = p.getLookVec();
        Vec3d flat = new Vec3d(look.x, 0, look.z).normalize();
        p.motionX = -flat.x * power;
        p.motionY = 0.55;
        p.motionZ = -flat.z * power;
        p.isAirBorne = true;
        p.velocityChanged = true;
        p.fallDistance = 0;
        p.getCooldownTracker().setCooldown(this, ExofallConfig.PINCER_COOLDOWN);
        world.playSound(null, p.getPosition(), SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.PLAYERS, 0.7f, 1.9f);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void addInformation(ItemStack stack, @Nullable World world, List<String> lines, ITooltipFlag flag) {
        lines.add(TextFormatting.GRAY + I18n.translateToLocal("item.exofall." + kindId() + ".desc"));
    }

    private String kindId() {
        switch (kind) {
            case QUADBLADE: return "quadblade_of_the_sands";
            case GRANDHAMMER: return "royal_grandhammer";
            case SCYTHE: return "glasswing_scythe";
            case LONGSWORD: return "serrated_longsword";
            default: return "trapjaw_pincer";
        }
    }

    /** Royal Grandhammer lifesteal: heal for a share of the melee damage that actually landed. */
    public static final class Events {
        @SubscribeEvent
        public void onDamage(LivingDamageEvent event) {
            if (!(event.getSource().getTrueSource() instanceof EntityLivingBase)) return;
            EntityLivingBase attacker = (EntityLivingBase) event.getSource().getTrueSource();
            if (event.getSource().getImmediateSource() != attacker) return;
            ItemStack held = attacker.getHeldItemMainhand();
            if (held.getItem() instanceof ExofallWeaponItem && ((ExofallWeaponItem) held.getItem()).kind == Kind.GRANDHAMMER && event.getAmount() > 0) {
                attacker.heal(event.getAmount() * (float) ExofallConfig.GRANDHAMMER_LIFESTEAL);
            }
        }
    }
}
