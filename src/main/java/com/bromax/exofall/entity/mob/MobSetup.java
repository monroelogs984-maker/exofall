package com.bromax.exofall.entity.mob;

import com.bromax.exofall.port.*;
import com.bromax.exofall.registry.ModBiomes;
import com.bromax.exofall.registry.ModEntities;
import com.bromax.exofall.world.MeteorStyle;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.biome.Biome;

/**
 * Attributes (into {@link Bug#ATTRIBUTES}) and meteor-biome spawns, with the 1.20.1 weights and group sizes.
 * Any light level and solid ground are Bug's default spawn rules; a few mobs override getCanSpawnHere.
 */
public final class MobSetup {
    public static void attributes() {
        Bug.ATTRIBUTES.put(Mudgrub.class, Mudgrub.createAttributes());
        Bug.ATTRIBUTES.put(Glasswing.class, Glasswing.createAttributes());
        Bug.ATTRIBUTES.put(Bloodgnat.class, Bloodgnat.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.swamp.DivebellBeetle.class, com.bromax.exofall.entity.mob.swamp.DivebellBeetle.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.swamp.Reedmantis.class, com.bromax.exofall.entity.mob.swamp.Reedmantis.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.hive.Combwasp.class, com.bromax.exofall.entity.mob.hive.Combwasp.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.hive.Stinger.class, com.bromax.exofall.entity.mob.hive.Stinger.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.hive.Nursemaid.class, com.bromax.exofall.entity.mob.hive.Nursemaid.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.hive.Waxmite.class, com.bromax.exofall.entity.mob.hive.Waxmite.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.hive.LarvaCocoon.class, com.bromax.exofall.entity.mob.hive.LarvaCocoon.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.desert.Sanddiver.class, com.bromax.exofall.entity.mob.desert.Sanddiver.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.desert.Shieldback.class, com.bromax.exofall.entity.mob.desert.Shieldback.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.desert.EmberBeetle.class, com.bromax.exofall.entity.mob.desert.EmberBeetle.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.desert.Roller.class, com.bromax.exofall.entity.mob.desert.Roller.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.desert.GoldenScarab.class, com.bromax.exofall.entity.mob.desert.GoldenScarab.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.rainforest.Twigwalker.class, com.bromax.exofall.entity.mob.rainforest.Twigwalker.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.rainforest.Bloommantis.class, com.bromax.exofall.entity.mob.rainforest.Bloommantis.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.rainforest.Leafcutter.class, com.bromax.exofall.entity.mob.rainforest.Leafcutter.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.rainforest.LanternMoth.class, com.bromax.exofall.entity.mob.rainforest.LanternMoth.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.swamp.Bogspinner.class, com.bromax.exofall.entity.mob.swamp.Bogspinner.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.swamp.MireLeech.class, com.bromax.exofall.entity.mob.swamp.MireLeech.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.hive.Honeyguard.class, com.bromax.exofall.entity.mob.hive.Honeyguard.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.hive.PropolisSpitter.class, com.bromax.exofall.entity.mob.hive.PropolisSpitter.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.desert.Antlion.class, com.bromax.exofall.entity.mob.desert.Antlion.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.desert.TombScorpion.class, com.bromax.exofall.entity.mob.desert.TombScorpion.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.rainforest.CanopyAssassin.class, com.bromax.exofall.entity.mob.rainforest.CanopyAssassin.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.rainforest.Pouncer.class, com.bromax.exofall.entity.mob.rainforest.Pouncer.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.boss.TerrorOfTheBog.class, com.bromax.exofall.entity.boss.TerrorOfTheBog.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.boss.WaxenQueen.class, com.bromax.exofall.entity.boss.WaxenQueen.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.boss.DozenLeggedWrath.class, com.bromax.exofall.entity.boss.DozenLeggedWrath.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.boss.ApexMantis.class, com.bromax.exofall.entity.boss.ApexMantis.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.colony.Scentrunner.class, com.bromax.exofall.entity.mob.colony.Scentrunner.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.colony.Gatehead.class, com.bromax.exofall.entity.mob.colony.Gatehead.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.colony.MortarMason.class, com.bromax.exofall.entity.mob.colony.MortarMason.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.colony.CaskAnt.class, com.bromax.exofall.entity.mob.colony.CaskAnt.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.colony.Trapjaw.class, com.bromax.exofall.entity.mob.colony.Trapjaw.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.mob.colony.Burstling.class, com.bromax.exofall.entity.mob.colony.Burstling.createAttributes());
        Bug.ATTRIBUTES.put(com.bromax.exofall.entity.boss.RedMarshal.class, com.bromax.exofall.entity.boss.RedMarshal.createAttributes());
    }

    /** Call after biomes are registered. */
    public static void spawns() {
        spawn(MeteorStyle.SWAMP, EnumCreatureType.MONSTER, ModEntities.GLASSWING.cls, 40, 1, 2);
        spawn(MeteorStyle.SWAMP, EnumCreatureType.MONSTER, ModEntities.BLOODGNAT.cls, 60, 3, 5);
        spawn(MeteorStyle.SWAMP, EnumCreatureType.MONSTER, ModEntities.REEDMANTIS.cls, 25, 1, 1);
        spawn(MeteorStyle.SWAMP, EnumCreatureType.MONSTER, ModEntities.BOGSPINNER.cls, 25, 1, 2);
        spawn(MeteorStyle.SWAMP, EnumCreatureType.MONSTER, ModEntities.MIRE_LEECH.cls, 30, 1, 3);
        spawn(MeteorStyle.SWAMP, EnumCreatureType.CREATURE, ModEntities.MUDGRUB.cls, 10, 2, 4);
        spawn(MeteorStyle.SWAMP, EnumCreatureType.WATER_CREATURE, ModEntities.DIVEBELL_BEETLE.cls, 15, 1, 2);
        spawn(MeteorStyle.HIVE, EnumCreatureType.MONSTER, ModEntities.COMBWASP.cls, 50, 2, 4);
        spawn(MeteorStyle.HIVE, EnumCreatureType.MONSTER, ModEntities.STINGER.cls, 25, 1, 2);
        spawn(MeteorStyle.HIVE, EnumCreatureType.MONSTER, ModEntities.NURSEMAID.cls, 15, 1, 1);
        spawn(MeteorStyle.HIVE, EnumCreatureType.MONSTER, ModEntities.WAXMITE.cls, 30, 2, 4);
        spawn(MeteorStyle.HIVE, EnumCreatureType.MONSTER, ModEntities.LARVA_COCOON.cls, 20, 1, 3);
        spawn(MeteorStyle.HIVE, EnumCreatureType.MONSTER, ModEntities.HONEYGUARD.cls, 15, 1, 1);
        spawn(MeteorStyle.HIVE, EnumCreatureType.MONSTER, ModEntities.PROPOLIS_SPITTER.cls, 25, 1, 2);
        spawn(MeteorStyle.DESERT, EnumCreatureType.MONSTER, ModEntities.SANDDIVER.cls, 40, 1, 2);
        spawn(MeteorStyle.DESERT, EnumCreatureType.MONSTER, ModEntities.SHIELDBACK.cls, 30, 1, 2);
        spawn(MeteorStyle.DESERT, EnumCreatureType.MONSTER, ModEntities.ROLLER.cls, 25, 1, 1);
        spawn(MeteorStyle.DESERT, EnumCreatureType.MONSTER, ModEntities.ANTLION.cls, 20, 1, 1);
        spawn(MeteorStyle.DESERT, EnumCreatureType.MONSTER, ModEntities.TOMB_SCORPION.cls, 25, 1, 2);
        spawn(MeteorStyle.DESERT, EnumCreatureType.CREATURE, ModEntities.EMBER_BEETLE.cls, 30, 2, 4);
        spawn(MeteorStyle.DESERT, EnumCreatureType.CREATURE, ModEntities.GOLDEN_SCARAB.cls, 2, 1, 1);
        spawn(MeteorStyle.RAINFOREST, EnumCreatureType.MONSTER, ModEntities.BLOOMMANTIS.cls, 30, 1, 1);
        spawn(MeteorStyle.RAINFOREST, EnumCreatureType.MONSTER, ModEntities.CANOPY_ASSASSIN.cls, 25, 1, 2);
        spawn(MeteorStyle.RAINFOREST, EnumCreatureType.MONSTER, ModEntities.POUNCER.cls, 25, 1, 2);
        spawn(MeteorStyle.RAINFOREST, EnumCreatureType.CREATURE, ModEntities.TWIGWALKER.cls, 25, 1, 3);
        spawn(MeteorStyle.RAINFOREST, EnumCreatureType.CREATURE, ModEntities.LEAFCUTTER.cls, 30, 4, 6);
        spawn(MeteorStyle.RAINFOREST, EnumCreatureType.AMBIENT, ModEntities.LANTERN_MOTH.cls, 40, 2, 4);
        spawn(MeteorStyle.COLONY, EnumCreatureType.MONSTER, ModEntities.SCENTRUNNER.cls, 25, 1, 1);
        spawn(MeteorStyle.COLONY, EnumCreatureType.MONSTER, ModEntities.GATEHEAD.cls, 30, 1, 2);
        spawn(MeteorStyle.COLONY, EnumCreatureType.MONSTER, ModEntities.TRAPJAW.cls, 15, 1, 1);
        spawn(MeteorStyle.COLONY, EnumCreatureType.CREATURE, ModEntities.MORTAR_MASON.cls, 30, 1, 2);
        spawn(MeteorStyle.COLONY, EnumCreatureType.CREATURE, ModEntities.CASK_ANT.cls, 30, 2, 3);
    }

    private static void spawn(MeteorStyle style, EnumCreatureType type, Class<? extends EntityLiving> cls, int weight, int min, int max) {
        Biome b = ModBiomes.forStyle(style);
        if (b != null) b.getSpawnableList(type).add(new Biome.SpawnListEntry(cls, weight, min, max));
    }

    private MobSetup() {}
}
