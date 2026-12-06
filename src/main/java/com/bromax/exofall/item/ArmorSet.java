package com.bromax.exofall.item;

import com.bromax.exofall.Exofall;
import com.bromax.exofall.registry.ModItems;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import com.bromax.exofall.port.DeferredItem;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The four meteor armour sets (DESIGN.md "Armour sets"). They differ in role, not in unlock order. Defence is per piece
 * (boots, leggings, chestplate, helmet); durability is a multiple of the per-slot base, Netherite = 37. Repaired with the
 * set's main dungeon-mob drop.
 */
public enum ArmorSet implements ArmorMaterial {
    /** Swamp stealth: mobs notice you at up to half range, ambush bonus. 20 armour / 2.5 toughness. */
    MIREWEAVE("mireweave", new int[]{3, 6, 8, 3}, 2.5F, 0.0F, 37, 15, SoundEvents.ARMOR_EQUIP_LEATHER, () -> ModItems.BOGSILK_SPOOL.get()),
    /** Hive: full set gives +15% speed and constant Regeneration I. Diamond protection. */
    CRYSTALLIZED_HONEY("crystallized_honey", new int[]{3, 6, 8, 3}, 2.0F, 0.0F, 37, 18, SoundEvents.ARMOR_EQUIP_GOLD, () -> ModItems.PROPOLIS_GLAND.get()),
    /** Rainforest: projectile protection. 22 armour / 14 toughness. */
    REINFORCED_CARAPACE("reinforced_carapace", new int[]{4, 7, 8, 3}, 3.5F, 0.1F, 43, 15, SoundEvents.ARMOR_EQUIP_TURTLE, () -> ModItems.POUNCER_SHELL.get()),
    /** Desert tank: 22 armour / 16 toughness (the most), 0.8 knockback resistance, -2.5% speed per piece. */
    ANCIENTSTONE("ancientstone", new int[]{4, 7, 8, 3}, 4.0F, 0.2F, 74, 10, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> ModItems.TOMB_STINGER.get()),
    /** Colony war gear: more damage with pets or other players close by. 20 armour / 3 toughness. */
    MARCHPLATE("marchplate", new int[]{3, 6, 8, 3}, 3.0F, 0.1F, 40, 15, SoundEvents.ARMOR_EQUIP_IRON, () -> ModItems.TRAPJAW_SPRING.get());

    public final String id;
    private final int[] defense;
    private final float toughness, knockback;
    private final int durability, enchant;
    private final SoundEvent sound;
    private final Supplier<Item> repair;
    public final Map<ArmorItem.Type, DeferredItem<ExofallArmorItem>> pieces = new EnumMap<>(ArmorItem.Type.class);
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

    public ArmorMaterial material() {
        return this;
    }

    /** Vanilla's per-slot durability base (helmet 11, chestplate 16, leggings 15, boots 13). */
    private static int baseDurability(ArmorItem.Type t) {
        return switch (t) {
            case HELMET -> 11;
            case CHESTPLATE -> 16;
            case LEGGINGS -> 15;
            case BOOTS -> 13;
        };
    }

    @Override public int getDurabilityForType(ArmorItem.Type t) { return baseDurability(t) * durability; }
    @Override public int getDefenseForType(ArmorItem.Type t) {
        return switch (t) {
            case BOOTS -> defense[0];
            case LEGGINGS -> defense[1];
            case CHESTPLATE -> defense[2];
            case HELMET -> defense[3];
        };
    }
    @Override public int getEnchantmentValue() { return enchant; }
    @Override public SoundEvent getEquipSound() { return sound; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.of(repair.get()); }
    /** Texture: assets/exofall/textures/models/armor/<id>_layer_1/2.png */
    @Override public String getName() { return Exofall.MOD_ID + ":" + id; }
    @Override public float getToughness() { return toughness; }
    @Override public float getKnockbackResistance() { return knockback; }

    /** Registers the materials and the 16 pieces; call from the mod constructor. */
    public static void register(net.minecraftforge.eventbus.api.IEventBus bus) {
        for (ArmorSet s : values()) {
            for (ArmorItem.Type t : new ArmorItem.Type[]{ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS}) {
                s.pieces.put(t, ModItems.ITEMS.register(s.id + "_" + t.getName(), () -> new ExofallArmorItem(s, t,
                        new Item.Properties().fireResistant()
                                .rarity(net.minecraft.world.item.Rarity.EPIC))));
            }
        }
        for (ArmorSet s : values()) {
            s.bugArmour = ModItems.ITEMS.register(s.id + "_bug_armour", () -> new BugArmorItem(s,
                    new Item.Properties().stacksTo(1).fireResistant().rarity(net.minecraft.world.item.Rarity.RARE)));
        }
    }
}
