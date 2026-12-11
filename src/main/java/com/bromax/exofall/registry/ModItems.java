package com.bromax.exofall.registry;

import com.bromax.exofall.Exofall;
import com.bromax.exofall.block.AlienDoublePlantBlock;
import com.bromax.exofall.block.shape.ExoDoor;
import com.bromax.exofall.block.shape.ExoSlab;
import com.bromax.exofall.block.shape.ExoSlabItem;
import com.bromax.exofall.item.*;
import com.bromax.exofall.port.DeferredBlock;
import com.bromax.exofall.port.DeferredItem;
import com.bromax.exofall.port.DeferredRegister;
import com.bromax.exofall.world.MeteorStyle;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLilyPad;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemDoor;
import net.minecraft.item.ItemLilyPad;

import java.util.EnumMap;
import java.util.Map;

/** Items. Every block gets an item automatically; all of them show in the Exofall creative tab. */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Exofall.MOD_ID);

    /** The Crustbreaker: the only tool that mines Shellrock (meteor crust). Crafted from vanilla endgame materials,
     *  since you need it to get into a meteor in the first place. */
    public static final DeferredItem<CrustbreakerItem> CRUSTBREAKER = ITEMS.register("crustbreaker", CrustbreakerItem::new);

    static {
        // Block items, in registration order (stones, woods, plants).
        for (DeferredBlock<? extends Block> holder : ModBlocks.BLOCKS.getEntries()) {
            String id = holder.getId().getResourcePath();
            if (id.equals("bogsilk_web") || id.equals("propolis")) continue;   // mob-made, no items
            Block b = holder.get();
            DeferredItem<? extends Item> item = ITEMS.register(id, () -> {
                if (b instanceof ExoDoor) return new ItemDoor(b);
                if (b instanceof ExoSlab) return new ExoSlabItem((ExoSlab) b);
                if (b instanceof BlockLilyPad) return new ItemLilyPad(b);
                if (b instanceof AlienDoublePlantBlock) return new DoublePlantItem((AlienDoublePlantBlock) b);
                return new ItemBlock(b);
            });
            if (b instanceof ExoDoor) ((ExoDoor) b).setItem(item.get());
        }
    }

    /** Divebell Beetle drop. Placeholder use: 30 s of Water Breathing. */
    public static final DeferredItem<BubbleSacItem> BUBBLE_SAC = ITEMS.register("bubble_sac", BubbleSacItem::new);

    // ---- Boss arenas: one sigil per meteor. The desert's drops whole from the Gold-Encrusted Scarab; the
    // others are crafted from 4 fragments that each meteor's toughest lesser mob drops.
    public static final Map<MeteorStyle, DeferredItem<SigilItem>> SIGILS = new EnumMap<>(MeteorStyle.class);
    public static final Map<MeteorStyle, DeferredItem<Item>> SIGIL_FRAGMENTS = new EnumMap<>(MeteorStyle.class);

    static {
        for (MeteorStyle st : MeteorStyle.values()) {
            SIGILS.put(st, ITEMS.register(st.getSerializedName() + "_sigil", () -> new SigilItem(st)));
            if (st != MeteorStyle.DESERT) {
                SIGIL_FRAGMENTS.put(st, ITEMS.register(st.getSerializedName() + "_sigil_fragment", () -> new ExoItem(EnumRarity.UNCOMMON)));
            }
        }
    }

    // ---- Boss drops: materials for each meteor's boss gear (crafted in the Shellrock Crafting Table)
    private static DeferredItem<Item> bossDrop(String id, EnumRarity rarity) {
        return ITEMS.register(id, () -> new ExoItem(rarity));
    }

    // Terror of the Bog
    public static final DeferredItem<Item> LETHAL_PROBOSCIS = bossDrop("lethal_proboscis", EnumRarity.RARE);
    public static final DeferredItem<Item> BOG_EYE = bossDrop("bog_eye", EnumRarity.RARE);
    // Waxen Queen
    public static final DeferredItem<Item> ROYAL_HONEY_DROP = bossDrop("royal_honey_drop", EnumRarity.UNCOMMON);
    public static final DeferredItem<Item> CRYSTALLIZED_WING = bossDrop("crystallized_wing", EnumRarity.RARE);
    // Dozen-legged Wrath
    public static final DeferredItem<Item> TERROR_LEG = bossDrop("terror_leg", EnumRarity.UNCOMMON);
    public static final DeferredItem<Item> VENOMJAW = bossDrop("venomjaw", EnumRarity.RARE);
    // Apex Mantis
    public static final DeferredItem<Item> MANTIS_EYE = bossDrop("mantis_eye", EnumRarity.RARE);
    /** Deliberately weak (8 damage, 1.3 speed): it's the base for a greater weapon, not an end in itself. */
    public static final DeferredItem<MeteorSwordItem> MANTIS_GREATCLAW = ITEMS.register("mantis_greatclaw",
            () -> new MeteorSwordItem(8.0, 1.3, EnumRarity.RARE));
    // Red Marshal
    public static final DeferredItem<Item> MARSHAL_CREST = bossDrop("marshal_crest", EnumRarity.UNCOMMON);
    public static final DeferredItem<Item> MARSHAL_MANDIBLE = bossDrop("marshal_mandible", EnumRarity.RARE);

    // ---- Dungeon mob drops (uncommon, 1 in 3 per player kill): crafting materials for meteor gear
    private static DeferredItem<Item> mobDrop(String id) {
        return ITEMS.register(id, () -> new ExoItem(EnumRarity.UNCOMMON));
    }

    public static final DeferredItem<Item> BOGSILK_SPOOL = mobDrop("bogsilk_spool");       // Bogspinner
    public static final DeferredItem<Item> LEECH_FANG = mobDrop("leech_fang");             // Mire Leech
    public static final DeferredItem<Item> HONEYGUARD_PLATE = mobDrop("honeyguard_plate"); // Honeyguard
    public static final DeferredItem<Item> PROPOLIS_GLAND = mobDrop("propolis_gland");     // Propolis Spitter
    public static final DeferredItem<Item> ANTLION_MANDIBLE = mobDrop("antlion_mandible"); // Antlion
    public static final DeferredItem<Item> TOMB_STINGER = mobDrop("tomb_stinger");         // Tomb Scorpion
    public static final DeferredItem<Item> ASSASSIN_HOOK = mobDrop("assassin_hook");       // Canopy Assassin
    public static final DeferredItem<Item> POUNCER_SHELL = mobDrop("pouncer_shell");       // Pouncer
    public static final DeferredItem<Item> TRAPJAW_SPRING = mobDrop("trapjaw_spring");     // Trapjaw
    public static final DeferredItem<Item> RESIN_SAC = mobDrop("resin_sac");               // Burstling

    /** Bottled from a Cask Ant: a quick sweet drink with a short burst of Speed. */
    public static final DeferredItem<NectarItem> CASK_NECTAR = ITEMS.register("cask_nectar", NectarItem::new);

    // ---- Pet treats: one per breeding pair (entity/mob/pet/PetPair). Tame a wild parent (1 in 3), breed tamed adults.
    public static final DeferredItem<Item> SAPCANE_CANDY = ITEMS.register("sapcane_candy", TreatItem::new);   // Glasswing + Mudgrub
    public static final DeferredItem<Item> NECTAR_DROP = ITEMS.register("nectar_drop", TreatItem::new);       // Combwasp + Nursemaid
    public static final DeferredItem<Item> DUNE_PELLET = ITEMS.register("dune_pellet", TreatItem::new);       // Golden Scarab + Shieldback
    public static final DeferredItem<Item> MISTCAP_MORSEL = ITEMS.register("mistcap_morsel", TreatItem::new); // Bloommantis + Reedmantis
    public static final DeferredItem<Item> FUNGUS_CAKE = ITEMS.register("fungus_cake", TreatItem::new);       // Cask Ant + Gatehead

    // ---- Legendary boss weapons (3D models; Shellrock Crafting Table recipes)
    private static DeferredItem<com.bromax.exofall.item.ExofallWeaponItem> legendary(String id,
            com.bromax.exofall.item.ExofallWeaponItem.Kind kind, double damage, double speed) {
        return ITEMS.register(id, () -> new com.bromax.exofall.item.ExofallWeaponItem(kind, damage, speed));
    }

    public static final DeferredItem<com.bromax.exofall.item.ExofallWeaponItem> QUADBLADE_OF_THE_SANDS =
            legendary("quadblade_of_the_sands", com.bromax.exofall.item.ExofallWeaponItem.Kind.QUADBLADE, 25.0, 0.7);
    public static final DeferredItem<com.bromax.exofall.item.ExofallWeaponItem> ROYAL_GRANDHAMMER =
            legendary("royal_grandhammer", com.bromax.exofall.item.ExofallWeaponItem.Kind.GRANDHAMMER, 32.0, 0.5);
    public static final DeferredItem<com.bromax.exofall.item.ExofallWeaponItem> GLASSWING_SCYTHE =
            legendary("glasswing_scythe", com.bromax.exofall.item.ExofallWeaponItem.Kind.SCYTHE, 14.5, 1.2);
    public static final DeferredItem<com.bromax.exofall.item.ExofallWeaponItem> SERRATED_LONGSWORD =
            legendary("serrated_longsword", com.bromax.exofall.item.ExofallWeaponItem.Kind.LONGSWORD, 9.5, 1.7);
    public static final DeferredItem<com.bromax.exofall.item.ExofallWeaponItem> TRAPJAW_PINCER =
            legendary("trapjaw_pincer", com.bromax.exofall.item.ExofallWeaponItem.Kind.PINCER, 26.5, 0.6);

    // ---- Baubles
    private static DeferredItem<com.bromax.exofall.item.BaubleItem> bauble(com.bromax.exofall.item.BaubleItem.Kind kind) {
        return ITEMS.register(kind.name().toLowerCase(java.util.Locale.ROOT), () -> new com.bromax.exofall.item.BaubleItem(kind));
    }

    public static final DeferredItem<com.bromax.exofall.item.BaubleItem> DIVEBELL_LOCKET = bauble(com.bromax.exofall.item.BaubleItem.Kind.DIVEBELL_LOCKET);
    public static final DeferredItem<com.bromax.exofall.item.BaubleItem> EMBER_BEETLE_BROOCH = bauble(com.bromax.exofall.item.BaubleItem.Kind.EMBER_BEETLE_BROOCH);
    public static final DeferredItem<com.bromax.exofall.item.BaubleItem> LEAFCUTTER_CHARM = bauble(com.bromax.exofall.item.BaubleItem.Kind.LEAFCUTTER_CHARM);
    public static final DeferredItem<com.bromax.exofall.item.BaubleItem> STINGER_FANG_RING = bauble(com.bromax.exofall.item.BaubleItem.Kind.STINGER_FANG_RING);
    public static final DeferredItem<com.bromax.exofall.item.BaubleItem> NURSEMAIDS_WAX_CHARM = bauble(com.bromax.exofall.item.BaubleItem.Kind.NURSEMAIDS_WAX_CHARM);
    public static final DeferredItem<com.bromax.exofall.item.BaubleItem> LANTERN_MOTH_PENDANT = bauble(com.bromax.exofall.item.BaubleItem.Kind.LANTERN_MOTH_PENDANT);
    public static final DeferredItem<com.bromax.exofall.item.BaubleItem> MUTE_GLAND = bauble(com.bromax.exofall.item.BaubleItem.Kind.MUTE_GLAND);

    // ---- Armour sets and bug armour
    static {
        com.bromax.exofall.item.ArmorSet.registerItems();
    }

    private ModItems() {}
}
