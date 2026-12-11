package com.bromax.exofall.item;

import baubles.api.BaubleType;
import baubles.api.IBauble;
import com.bromax.exofall.config.ExofallConfig;
import com.bromax.exofall.registry.ModTags;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.init.MobEffects;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.translation.I18n;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/** Exofall's baubles (Baubles on 1.12.2; Curios slots on 1.20.1: necklace = amulet, body = body, charm = charm). */
public class BaubleItem extends Item implements IBauble, BaubleMarker {
    public enum Kind {
        DIVEBELL_LOCKET(BaubleType.AMULET), EMBER_BEETLE_BROOCH(BaubleType.BODY), LEAFCUTTER_CHARM(BaubleType.CHARM),
        STINGER_FANG_RING(BaubleType.RING), NURSEMAIDS_WAX_CHARM(BaubleType.CHARM), LANTERN_MOTH_PENDANT(BaubleType.AMULET),
        MUTE_GLAND(BaubleType.AMULET);

        final BaubleType slot;

        Kind(BaubleType slot) {
            this.slot = slot;
        }
    }

    public final Kind kind;

    public BaubleItem(Kind kind) {
        this.kind = kind;
        setMaxStackSize(1);
    }

    public String id() {
        return kind.name().toLowerCase(Locale.ROOT);
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.RARE;
    }

    @Override
    public BaubleType getBaubleType(ItemStack stack) {
        return kind.slot;
    }

    @Override
    public void onWornTick(ItemStack stack, EntityLivingBase e) {
        if (!(e.world instanceof WorldServer)) return;
        WorldServer sl = (WorldServer) e.world;
        switch (kind) {
            case EMBER_BEETLE_BROOCH:
                if (e.ticksExisted % 8 == 0)
                    sl.spawnParticle(EnumParticleTypes.FLAME, e.posX, e.posY + e.height * 0.6, e.posZ, 1, 0.25, 0.3, 0.25, 0.002);
                break;
            case NURSEMAIDS_WAX_CHARM:
                if (e.ticksExisted % 40 == 0 && e.getHealth() < e.getMaxHealth()
                        && ModTags.WAX_BLOCKS.contains(sl.getBlockState(new BlockPos(e.posX, e.posY - 0.2, e.posZ)).getBlock())) {
                    e.heal(1.0F);
                    sl.spawnParticle(EnumParticleTypes.DRIP_LAVA, e.posX, e.posY + 1.2, e.posZ, 2, 0.3, 0.3, 0.3, 0);
                }
                break;
            case LANTERN_MOTH_PENDANT:
                if (e.ticksExisted % 10 == 0 && sl.getLightFromNeighbors(new BlockPos(e).up()) < ExofallConfig.MOTH_DARK) {
                    double r = ExofallConfig.MOTH_RANGE;
                    for (EntityLiving m : sl.getEntitiesWithinAABB(EntityLiving.class, e.getEntityBoundingBox().grow(r),
                            m -> m instanceof IMob && m.getDistanceSq(e) <= r * r)) {
                        m.addPotionEffect(new PotionEffect(MobEffects.GLOWING, 15, 0, false, false));
                    }
                }
                break;
            default:
                break;
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void addInformation(ItemStack stack, @Nullable World world, List<String> lines, ITooltipFlag flag) {
        lines.add(TextFormatting.GRAY + I18n.translateToLocal("item.exofall." + id() + ".desc"));
    }
}
