package com.bromax.exofall.item;

import com.bromax.exofall.Exofall;
import com.bromax.exofall.port.DeferredItem;
import com.bromax.exofall.registry.ModItems;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.common.util.EnumHelper;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The five meteor armour sets (DESIGN.md "Armour sets"). They differ in role, not in unlock order. Defence is per piece
 * (boots, leggings, chestplate, helmet); durability is a multiple of the per-slot base, Netherite = 37. Repaired with the
 * set's main dungeon-mob drop. 1.12.2 materials have no knockback resistance: ExofallArmorItem adds it as a modifier.
 */
public enum ArmorSet {
    /** Swamp stealth: mobs notice you at up to half range, ambush bonus. 20 armour / 2.5 toughness. */
    MIREWEAVE("mireweave", new int[]{3, 6, 8, 3}, 2.5F, 0.0F, 37, 15, SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, () -> ModItems.BOGSILK_SPOOL.get()),
    /** Hive: full set gives +15% speed and constant Regeneration I. Diamond protection. */
    CRYSTALLIZED_HONEY("crystallized_honey", new int[]{3, 6, 8, 3}, 2.0F, 0.0F, 37, 18, SoundEvents.ITEM_ARMOR_EQUIP_GOLD, () -> ModItems.PROPOLIS_GLAND.get()),
    /** Rainforest: projectile protection. 22 armour / 14 toughness. */
    REINFORCED_CARAPACE("reinforced_carapace", new int[]{4, 7, 8, 3}, 3.5F, 0.1F, 43, 15, SoundEvents.ITEM_ARMOR_EQUIP_CHAIN, () -> ModItems.POUNCER_SHELL.get()),
    /** Desert tank: 22 armour / 16 toughness (the most), 0.8 knockback resistance, -2.5% speed per piece. */
    ANCIENTSTONE("ancientstone", new int[]{4, 7, 8, 3}, 4.0F, 0.2F, 74, 10, SoundEvents.ITEM_ARMOR_EQUIP_DIAMOND, () -> ModItems.TOMB_STINGER.get()),
    /** Colony war gear: more damage with pets or other players close by. 20 armour / 3 toughness. */
    MARCHPLATE("marchplate", new int[]{3, 6, 8, 3}, 3.0F, 0.1F, 40, 15, SoundEvents.ITEM_ARMOR_EQUIP_IRON, () -> ModItems.TRAPJAW_SPRING.get());

    public static final EntityEquipmentSlot[] SLOTS = {EntityEquipmentSlot.HEAD, EntityEquipmentSlot.CHEST, EntityEquipmentSlot.LEGS, EntityEquipmentSlot.FEET};

    public final String id;
    private final int[] defense;
    private final float toughness, knockback;
    private final int durability, enchant;
    private final SoundEvent sound;
    private final Supplier<Item> repair;
    private ItemArmor.ArmorMaterial material;
    public final Map<EntityEquipmentSlot, DeferredItem<ExofallArmorItem>> pieces = new EnumMap<>(EntityEquipmentSlot.class);
    /** Armour for a tamed bug (see {@link BugArmorItem}). */
    public DeferredItem<BugArmorItem> bugArmour;

    ArmorSet(String id, int[] defense, float toughness, float knockback, int durability, int enchant, SoundEvent sound, Supplier<Item> repair) {
        this.id = id;
        this.defense = defense;
        this.toughness = toughness;
        this.knockback = knockback;
        this.durability = durability;
        this.enchant = enchant;
        this.sound = sound;
        this.repair = repair;
    }

    /** Texture: assets/exofall/textures/models/armor/<id>_layer_1/2.png */
    public ItemArmor.ArmorMaterial material() {
        if (material == null) {
            material = EnumHelper.addArmorMaterial("EXOFALL_" + name(), Exofall.MOD_ID + ":" + id, durability, defense, enchant, sound, toughness);
            material.setRepairItem(new ItemStack(repair.get()));
        }
        return material;
    }

    public int getDefenseForSlot(EntityEquipmentSlot slot) {
        switch (slot) {
            case FEET: return defense[0];
            case LEGS: return defense[1];
            case CHEST: return defense[2];
            default: return defense[3];
        }
    }

    public float getToughness() { return toughness; }
    public float getKnockbackResistance() { return knockback; }
    public SoundEvent getEquipSound() { return sound; }

    /** The 20 pieces and the 5 bug armours; ModItems calls this once. */
    public static void registerItems() {
        for (ArmorSet s : values()) {
            for (EntityEquipmentSlot slot : SLOTS) {
                String suffix = slot == EntityEquipmentSlot.HEAD ? "helmet" : slot == EntityEquipmentSlot.CHEST ? "chestplate"
                        : slot == EntityEquipmentSlot.LEGS ? "leggings" : "boots";
                s.pieces.put(slot, ModItems.ITEMS.register(s.id + "_" + suffix, () -> new ExofallArmorItem(s, slot)));
            }
        }
        for (ArmorSet s : values()) {
            s.bugArmour = ModItems.ITEMS.register(s.id + "_bug_armour", () -> new BugArmorItem(s));
        }
    }

    public EnumRarity rarity() {
        return EnumRarity.EPIC;
    }
}
