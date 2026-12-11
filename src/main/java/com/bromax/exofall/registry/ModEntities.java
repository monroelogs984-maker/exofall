package com.bromax.exofall.registry;

import com.bromax.exofall.Exofall;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Exofall entities (generated from the 1.20.1 registrations by tools/entities_1122.py; sizes, eye heights,
 * categories, tracking and egg colours as there). 1.12.2 sets an entity's size in its constructor, so Bug and
 * ExofallBoss look theirs up here by class.
 */
public final class ModEntities {
    public static final class Info {
        public final String id;
        public final Class<? extends Entity> cls;
        public final EnumCreatureType category;
        public final float width, height, eyeHeight;
        public final int tracking, updateInterval;
        public final boolean fireImmune;
        public final int eggPrimary, eggSecondary; // -1: no egg

        Info(String id, Class<? extends Entity> cls, EnumCreatureType category, float width, float height, float eyeHeight,
             int tracking, int updateInterval, boolean fireImmune, int eggPrimary, int eggSecondary) {
            this.id = id; this.cls = cls; this.category = category; this.width = width; this.height = height;
            this.eyeHeight = eyeHeight; this.tracking = tracking; this.updateInterval = updateInterval; this.fireImmune = fireImmune;
            this.eggPrimary = eggPrimary; this.eggSecondary = eggSecondary;
        }

        public ResourceLocation key() {
            return new ResourceLocation(Exofall.MOD_ID, id);
        }
    }

    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.Mudgrub> MUDGRUB = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.Mudgrub.class, new ResourceLocation(Exofall.MOD_ID, "mudgrub"), EnumCreatureType.CREATURE);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.Glasswing> GLASSWING = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.Glasswing.class, new ResourceLocation(Exofall.MOD_ID, "glasswing"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.Bloodgnat> BLOODGNAT = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.Bloodgnat.class, new ResourceLocation(Exofall.MOD_ID, "bloodgnat"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.swamp.DivebellBeetle> DIVEBELL_BEETLE = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.swamp.DivebellBeetle.class, new ResourceLocation(Exofall.MOD_ID, "divebell_beetle"), EnumCreatureType.WATER_CREATURE);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.swamp.Reedmantis> REEDMANTIS = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.swamp.Reedmantis.class, new ResourceLocation(Exofall.MOD_ID, "reedmantis"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.hive.Combwasp> COMBWASP = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.hive.Combwasp.class, new ResourceLocation(Exofall.MOD_ID, "combwasp"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.hive.Stinger> STINGER = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.hive.Stinger.class, new ResourceLocation(Exofall.MOD_ID, "stinger"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.hive.Nursemaid> NURSEMAID = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.hive.Nursemaid.class, new ResourceLocation(Exofall.MOD_ID, "nursemaid"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.hive.Waxmite> WAXMITE = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.hive.Waxmite.class, new ResourceLocation(Exofall.MOD_ID, "waxmite"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.hive.LarvaCocoon> LARVA_COCOON = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.hive.LarvaCocoon.class, new ResourceLocation(Exofall.MOD_ID, "larva_cocoon"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.desert.Sanddiver> SANDDIVER = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.desert.Sanddiver.class, new ResourceLocation(Exofall.MOD_ID, "sanddiver"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.desert.Shieldback> SHIELDBACK = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.desert.Shieldback.class, new ResourceLocation(Exofall.MOD_ID, "shieldback"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.desert.EmberBeetle> EMBER_BEETLE = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.desert.EmberBeetle.class, new ResourceLocation(Exofall.MOD_ID, "ember_beetle"), EnumCreatureType.CREATURE);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.desert.Roller> ROLLER = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.desert.Roller.class, new ResourceLocation(Exofall.MOD_ID, "roller"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.desert.GoldenScarab> GOLDEN_SCARAB = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.desert.GoldenScarab.class, new ResourceLocation(Exofall.MOD_ID, "golden_scarab"), EnumCreatureType.CREATURE);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.rainforest.Twigwalker> TWIGWALKER = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.rainforest.Twigwalker.class, new ResourceLocation(Exofall.MOD_ID, "twigwalker"), EnumCreatureType.CREATURE);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.rainforest.Bloommantis> BLOOMMANTIS = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.rainforest.Bloommantis.class, new ResourceLocation(Exofall.MOD_ID, "bloommantis"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.rainforest.Leafcutter> LEAFCUTTER = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.rainforest.Leafcutter.class, new ResourceLocation(Exofall.MOD_ID, "leafcutter"), EnumCreatureType.CREATURE);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.rainforest.LanternMoth> LANTERN_MOTH = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.rainforest.LanternMoth.class, new ResourceLocation(Exofall.MOD_ID, "lantern_moth"), EnumCreatureType.AMBIENT);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.desert.RolledBoulder> ROLLED_BOULDER = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.desert.RolledBoulder.class, new ResourceLocation(Exofall.MOD_ID, "rolled_boulder"), null);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.boss.TerrorOfTheBog> TERROR_OF_THE_BOG = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.boss.TerrorOfTheBog.class, new ResourceLocation(Exofall.MOD_ID, "terror_of_the_bog"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.boss.WaxenQueen> WAXEN_QUEEN = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.boss.WaxenQueen.class, new ResourceLocation(Exofall.MOD_ID, "waxen_queen"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.boss.DozenLeggedWrath> DOZEN_LEGGED_WRATH = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.boss.DozenLeggedWrath.class, new ResourceLocation(Exofall.MOD_ID, "dozen_legged_wrath"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.boss.ApexMantis> APEX_MANTIS = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.boss.ApexMantis.class, new ResourceLocation(Exofall.MOD_ID, "apex_mantis"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.boss.BossGlob> BOSS_GLOB = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.boss.BossGlob.class, new ResourceLocation(Exofall.MOD_ID, "boss_glob"), null);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.swamp.Bogspinner> BOGSPINNER = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.swamp.Bogspinner.class, new ResourceLocation(Exofall.MOD_ID, "bogspinner"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.swamp.MireLeech> MIRE_LEECH = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.swamp.MireLeech.class, new ResourceLocation(Exofall.MOD_ID, "mire_leech"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.hive.Honeyguard> HONEYGUARD = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.hive.Honeyguard.class, new ResourceLocation(Exofall.MOD_ID, "honeyguard"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.hive.PropolisSpitter> PROPOLIS_SPITTER = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.hive.PropolisSpitter.class, new ResourceLocation(Exofall.MOD_ID, "propolis_spitter"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.desert.Antlion> ANTLION = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.desert.Antlion.class, new ResourceLocation(Exofall.MOD_ID, "antlion"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.desert.TombScorpion> TOMB_SCORPION = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.desert.TombScorpion.class, new ResourceLocation(Exofall.MOD_ID, "tomb_scorpion"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.rainforest.CanopyAssassin> CANOPY_ASSASSIN = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.rainforest.CanopyAssassin.class, new ResourceLocation(Exofall.MOD_ID, "canopy_assassin"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.rainforest.Pouncer> POUNCER = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.rainforest.Pouncer.class, new ResourceLocation(Exofall.MOD_ID, "pouncer"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.SpitGlob> SPIT_GLOB = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.SpitGlob.class, new ResourceLocation(Exofall.MOD_ID, "spit_glob"), null);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.colony.Scentrunner> SCENTRUNNER = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.colony.Scentrunner.class, new ResourceLocation(Exofall.MOD_ID, "scentrunner"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.colony.Gatehead> GATEHEAD = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.colony.Gatehead.class, new ResourceLocation(Exofall.MOD_ID, "gatehead"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.colony.MortarMason> MORTAR_MASON = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.colony.MortarMason.class, new ResourceLocation(Exofall.MOD_ID, "mortar_mason"), EnumCreatureType.CREATURE);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.colony.CaskAnt> CASK_ANT = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.colony.CaskAnt.class, new ResourceLocation(Exofall.MOD_ID, "cask_ant"), EnumCreatureType.CREATURE);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.colony.Trapjaw> TRAPJAW = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.colony.Trapjaw.class, new ResourceLocation(Exofall.MOD_ID, "trapjaw"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.mob.colony.Burstling> BURSTLING = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.mob.colony.Burstling.class, new ResourceLocation(Exofall.MOD_ID, "burstling"), EnumCreatureType.MONSTER);
    public static final com.bromax.exofall.port.EntityType<com.bromax.exofall.entity.boss.RedMarshal> RED_MARSHAL = new com.bromax.exofall.port.EntityType<>(com.bromax.exofall.entity.boss.RedMarshal.class, new ResourceLocation(Exofall.MOD_ID, "red_marshal"), EnumCreatureType.MONSTER);

    public static final Map<String, Info> BY_ID = new LinkedHashMap<>();
    private static final Map<Class<?>, Info> BY_CLASS = new HashMap<>();

    private static void add(String id, Class<? extends Entity> cls, EnumCreatureType category, float w, float h, float eye,
                            int tracking, int update, boolean fireImmune, int egg1, int egg2) {
        Info i = new Info(id, cls, category, w, h, eye, tracking, update, fireImmune, egg1, egg2);
        BY_ID.put(id, i);
        BY_CLASS.put(cls, i);
    }

    public static Info of(Class<?> cls) {
        return BY_CLASS.get(cls);
    }

    static {
        add("mudgrub", com.bromax.exofall.entity.mob.Mudgrub.class, EnumCreatureType.CREATURE, 1.0F, 0.9F, 0.6F, 128, 3, false, 0xC8B083, 0x4A3424);
        add("glasswing", com.bromax.exofall.entity.mob.Glasswing.class, EnumCreatureType.MONSTER, 1.6F, 1.2F, 1.0F, 160, 3, false, 0x2E8A80, 0x8FF0D8);
        add("bloodgnat", com.bromax.exofall.entity.mob.Bloodgnat.class, EnumCreatureType.MONSTER, 0.9F, 1.1F, 0.8F, 128, 3, false, 0x2A2224, 0x8E1F24);
        add("divebell_beetle", com.bromax.exofall.entity.mob.swamp.DivebellBeetle.class, EnumCreatureType.WATER_CREATURE, 1.2F, 0.7F, 0.5F, 160, 3, false, 0x1F3A2C, 0xC9B13A);
        add("reedmantis", com.bromax.exofall.entity.mob.swamp.Reedmantis.class, EnumCreatureType.MONSTER, 0.9F, 1.6F, 1.4F, 160, 3, false, 0x7D8A3A, 0xB7B56A);
        add("combwasp", com.bromax.exofall.entity.mob.hive.Combwasp.class, EnumCreatureType.MONSTER, 0.9F, 0.9F, 0.6F, 160, 3, false, 0x2A1E14, 0xD89A2A);
        add("stinger", com.bromax.exofall.entity.mob.hive.Stinger.class, EnumCreatureType.MONSTER, 1.4F, 1.3F, 0.9F, 160, 3, false, 0x2A1410, 0xB8562A);
        add("nursemaid", com.bromax.exofall.entity.mob.hive.Nursemaid.class, EnumCreatureType.MONSTER, 1.0F, 1.0F, 0.7F, 160, 3, false, 0xF2E6C8, 0xE8C070);
        add("waxmite", com.bromax.exofall.entity.mob.hive.Waxmite.class, EnumCreatureType.MONSTER, 0.9F, 0.6F, 0.35F, 160, 3, false, 0xEFE6CF, 0xC89A40);
        add("larva_cocoon", com.bromax.exofall.entity.mob.hive.LarvaCocoon.class, EnumCreatureType.MONSTER, 0.75F, 1.2F, 0.8F, 160, 3, false, 0xECE2C6, 0xFF9A2A);
        add("sanddiver", com.bromax.exofall.entity.mob.desert.Sanddiver.class, EnumCreatureType.MONSTER, 1.0F, 0.7F, 0.5F, 160, 3, false, 0xD8BF8A, 0x8A6A3E);
        add("shieldback", com.bromax.exofall.entity.mob.desert.Shieldback.class, EnumCreatureType.MONSTER, 1.5F, 1.3F, 0.6F, 160, 3, false, 0x8A3A22, 0xB08A4A);
        add("ember_beetle", com.bromax.exofall.entity.mob.desert.EmberBeetle.class, EnumCreatureType.CREATURE, 0.6F, 0.5F, 0.35F, 160, 3, false, 0x2A2422, 0xFF8A2A);
        add("roller", com.bromax.exofall.entity.mob.desert.Roller.class, EnumCreatureType.MONSTER, 1.1F, 0.9F, 0.6F, 160, 3, false, 0x1E2A3E, 0x8A6A42);
        add("golden_scarab", com.bromax.exofall.entity.mob.desert.GoldenScarab.class, EnumCreatureType.CREATURE, 0.8F, 0.7F, 0.5F, 160, 3, false, 0xE0B040, 0x38D0C0);
        add("twigwalker", com.bromax.exofall.entity.mob.rainforest.Twigwalker.class, EnumCreatureType.CREATURE, 1.0F, 1.0F, 0.8F, 160, 3, false, 0x6A5A48, 0x58C8C0);
        add("bloommantis", com.bromax.exofall.entity.mob.rainforest.Bloommantis.class, EnumCreatureType.MONSTER, 0.9F, 1.6F, 1.4F, 160, 3, false, 0xF0D8E4, 0xE04A8A);
        add("leafcutter", com.bromax.exofall.entity.mob.rainforest.Leafcutter.class, EnumCreatureType.CREATURE, 0.8F, 0.8F, 0.5F, 160, 3, false, 0x9A3A1E, 0x5AB048);
        add("lantern_moth", com.bromax.exofall.entity.mob.rainforest.LanternMoth.class, EnumCreatureType.AMBIENT, 0.8F, 0.6F, 0.4F, 160, 3, false, 0x5A6478, 0x7FF0E8);
        add("rolled_boulder", com.bromax.exofall.entity.mob.desert.RolledBoulder.class, null, 0.75F, 0.75F, -1F, 128, 1, false, -1, -1);
        add("terror_of_the_bog", com.bromax.exofall.entity.boss.TerrorOfTheBog.class, EnumCreatureType.MONSTER, 3.2F, 1.7F, 1.3F, 256, 3, true, 0x4A3A22, 0x8A9A3A);
        add("waxen_queen", com.bromax.exofall.entity.boss.WaxenQueen.class, EnumCreatureType.MONSTER, 2.6F, 3.0F, 2.2F, 256, 3, true, 0xE8C070, 0x3A2414);
        add("dozen_legged_wrath", com.bromax.exofall.entity.boss.DozenLeggedWrath.class, EnumCreatureType.MONSTER, 2.0F, 1.5F, 1.1F, 256, 3, true, 0xB0281C, 0x2A0E0A);
        add("apex_mantis", com.bromax.exofall.entity.boss.ApexMantis.class, EnumCreatureType.MONSTER, 2.2F, 4.8F, 4.2F, 256, 3, true, 0x5AA040, 0xD8E87A);
        add("boss_glob", com.bromax.exofall.entity.boss.BossGlob.class, null, 0.5F, 0.5F, -1F, 128, 2, false, -1, -1);
        add("bogspinner", com.bromax.exofall.entity.mob.swamp.Bogspinner.class, EnumCreatureType.MONSTER, 1.4F, 0.9F, 0.6F, 160, 3, false, 0x4E4630, 0xD8D0A0);
        add("mire_leech", com.bromax.exofall.entity.mob.swamp.MireLeech.class, EnumCreatureType.MONSTER, 0.7F, 0.35F, 0.2F, 160, 1, false, 0x2E3622, 0xC8742A);
        add("honeyguard", com.bromax.exofall.entity.mob.hive.Honeyguard.class, EnumCreatureType.MONSTER, 1.4F, 2.1F, 1.6F, 160, 3, false, 0xC8862A, 0xF0C860);
        add("propolis_spitter", com.bromax.exofall.entity.mob.hive.PropolisSpitter.class, EnumCreatureType.MONSTER, 1.0F, 1.0F, 0.7F, 160, 3, false, 0x24160C, 0xFFAE2A);
        add("antlion", com.bromax.exofall.entity.mob.desert.Antlion.class, EnumCreatureType.MONSTER, 1.2F, 0.8F, 0.5F, 160, 3, false, 0x7A6650, 0x2E2014);
        add("tomb_scorpion", com.bromax.exofall.entity.mob.desert.TombScorpion.class, EnumCreatureType.MONSTER, 1.3F, 0.9F, 0.6F, 160, 3, false, 0x2A2420, 0xC8962E);
        add("canopy_assassin", com.bromax.exofall.entity.mob.rainforest.CanopyAssassin.class, EnumCreatureType.MONSTER, 1.0F, 0.7F, 0.5F, 160, 3, false, 0x2A3A1E, 0xC0302A);
        add("pouncer", com.bromax.exofall.entity.mob.rainforest.Pouncer.class, EnumCreatureType.MONSTER, 1.0F, 0.7F, 0.5F, 160, 3, false, 0x1A2A2A, 0x2EC46C);
        add("spit_glob", com.bromax.exofall.entity.mob.SpitGlob.class, null, 0.3F, 0.3F, -1F, 96, 5, false, -1, -1);
        add("scentrunner", com.bromax.exofall.entity.mob.colony.Scentrunner.class, EnumCreatureType.MONSTER, 0.9F, 0.8F, 0.6F, 160, 3, false, 0xC8602A, 0xFFD060);
        add("gatehead", com.bromax.exofall.entity.mob.colony.Gatehead.class, EnumCreatureType.MONSTER, 1.4F, 1.3F, 0.8F, 160, 3, false, 0x6A2412, 0xD8A060);
        add("mortar_mason", com.bromax.exofall.entity.mob.colony.MortarMason.class, EnumCreatureType.CREATURE, 1.1F, 1.0F, 0.7F, 160, 3, false, 0x9A6A48, 0x5A3A28);
        add("cask_ant", com.bromax.exofall.entity.mob.colony.CaskAnt.class, EnumCreatureType.CREATURE, 0.9F, 1.0F, 0.6F, 160, 3, false, 0x8A4A20, 0xFFB830);
        add("trapjaw", com.bromax.exofall.entity.mob.colony.Trapjaw.class, EnumCreatureType.MONSTER, 1.2F, 0.9F, 0.6F, 160, 3, false, 0x4A1A10, 0xE04020);
        add("burstling", com.bromax.exofall.entity.mob.colony.Burstling.class, EnumCreatureType.MONSTER, 0.8F, 0.8F, 0.5F, 160, 3, false, 0xB04A18, 0xFFE070);
        add("red_marshal", com.bromax.exofall.entity.boss.RedMarshal.class, EnumCreatureType.MONSTER, 2.8F, 2.9F, 2.0F, 256, 3, true, 0xA81810, 0x200806);
    }

    @SubscribeEvent
    public void register(RegistryEvent.Register<EntityEntry> event) {
        int net = 0;
        for (Info i : BY_ID.values()) {
            EntityEntryBuilder<Entity> b = EntityEntryBuilder.create().entity((Class<Entity>) i.cls).id(i.key(), net++)
                    .name(Exofall.MOD_ID + "." + i.id).tracker(i.tracking, i.updateInterval, true);
            if (i.eggPrimary >= 0) b = b.egg(i.eggPrimary, i.eggSecondary);
            event.getRegistry().register(b.build());
        }
    }
}
