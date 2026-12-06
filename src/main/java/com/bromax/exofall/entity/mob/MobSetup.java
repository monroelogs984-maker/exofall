package com.bromax.exofall.entity.mob;

import com.bromax.exofall.Exofall;
import com.bromax.exofall.registry.ModEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;

/** Attributes and natural-spawn rules. Which mobs spawn where is set in each meteor biome's spawners. */
@EventBusSubscriber(modid = Exofall.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class MobSetup {
    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.MUDGRUB.get(), Mudgrub.createAttributes().build());
        event.put(ModEntities.GLASSWING.get(), Glasswing.createAttributes().build());
        event.put(ModEntities.BLOODGNAT.get(), Bloodgnat.createAttributes().build());
        event.put(ModEntities.DIVEBELL_BEETLE.get(), com.bromax.exofall.entity.mob.swamp.DivebellBeetle.createAttributes().build());
        event.put(ModEntities.REEDMANTIS.get(), com.bromax.exofall.entity.mob.swamp.Reedmantis.createAttributes().build());
        event.put(ModEntities.COMBWASP.get(), com.bromax.exofall.entity.mob.hive.Combwasp.createAttributes().build());
        event.put(ModEntities.STINGER.get(), com.bromax.exofall.entity.mob.hive.Stinger.createAttributes().build());
        event.put(ModEntities.NURSEMAID.get(), com.bromax.exofall.entity.mob.hive.Nursemaid.createAttributes().build());
        event.put(ModEntities.WAXMITE.get(), com.bromax.exofall.entity.mob.hive.Waxmite.createAttributes().build());
        event.put(ModEntities.LARVA_COCOON.get(), com.bromax.exofall.entity.mob.hive.LarvaCocoon.createAttributes().build());
        event.put(ModEntities.SANDDIVER.get(), com.bromax.exofall.entity.mob.desert.Sanddiver.createAttributes().build());
        event.put(ModEntities.SHIELDBACK.get(), com.bromax.exofall.entity.mob.desert.Shieldback.createAttributes().build());
        event.put(ModEntities.EMBER_BEETLE.get(), com.bromax.exofall.entity.mob.desert.EmberBeetle.createAttributes().build());
        event.put(ModEntities.ROLLER.get(), com.bromax.exofall.entity.mob.desert.Roller.createAttributes().build());
        event.put(ModEntities.GOLDEN_SCARAB.get(), com.bromax.exofall.entity.mob.desert.GoldenScarab.createAttributes().build());
        event.put(ModEntities.TWIGWALKER.get(), com.bromax.exofall.entity.mob.rainforest.Twigwalker.createAttributes().build());
        event.put(ModEntities.BLOOMMANTIS.get(), com.bromax.exofall.entity.mob.rainforest.Bloommantis.createAttributes().build());
        event.put(ModEntities.LEAFCUTTER.get(), com.bromax.exofall.entity.mob.rainforest.Leafcutter.createAttributes().build());
        event.put(ModEntities.LANTERN_MOTH.get(), com.bromax.exofall.entity.mob.rainforest.LanternMoth.createAttributes().build());
        event.put(ModEntities.BOGSPINNER.get(), com.bromax.exofall.entity.mob.swamp.Bogspinner.createAttributes().build());
        event.put(ModEntities.MIRE_LEECH.get(), com.bromax.exofall.entity.mob.swamp.MireLeech.createAttributes().build());
        event.put(ModEntities.HONEYGUARD.get(), com.bromax.exofall.entity.mob.hive.Honeyguard.createAttributes().build());
        event.put(ModEntities.PROPOLIS_SPITTER.get(), com.bromax.exofall.entity.mob.hive.PropolisSpitter.createAttributes().build());
        event.put(ModEntities.ANTLION.get(), com.bromax.exofall.entity.mob.desert.Antlion.createAttributes().build());
        event.put(ModEntities.TOMB_SCORPION.get(), com.bromax.exofall.entity.mob.desert.TombScorpion.createAttributes().build());
        event.put(ModEntities.CANOPY_ASSASSIN.get(), com.bromax.exofall.entity.mob.rainforest.CanopyAssassin.createAttributes().build());
        event.put(ModEntities.POUNCER.get(), com.bromax.exofall.entity.mob.rainforest.Pouncer.createAttributes().build());
        event.put(ModEntities.TERROR_OF_THE_BOG.get(), com.bromax.exofall.entity.boss.TerrorOfTheBog.createAttributes().build());
        event.put(ModEntities.WAXEN_QUEEN.get(), com.bromax.exofall.entity.boss.WaxenQueen.createAttributes().build());
        event.put(ModEntities.DOZEN_LEGGED_WRATH.get(), com.bromax.exofall.entity.boss.DozenLeggedWrath.createAttributes().build());
        event.put(ModEntities.APEX_MANTIS.get(), com.bromax.exofall.entity.boss.ApexMantis.createAttributes().build());
        event.put(ModEntities.SCENTRUNNER.get(), com.bromax.exofall.entity.mob.colony.Scentrunner.createAttributes().build());
        event.put(ModEntities.GATEHEAD.get(), com.bromax.exofall.entity.mob.colony.Gatehead.createAttributes().build());
        event.put(ModEntities.MORTAR_MASON.get(), com.bromax.exofall.entity.mob.colony.MortarMason.createAttributes().build());
        event.put(ModEntities.CASK_ANT.get(), com.bromax.exofall.entity.mob.colony.CaskAnt.createAttributes().build());
        event.put(ModEntities.TRAPJAW.get(), com.bromax.exofall.entity.mob.colony.Trapjaw.createAttributes().build());
        event.put(ModEntities.BURSTLING.get(), com.bromax.exofall.entity.mob.colony.Burstling.createAttributes().build());
        event.put(ModEntities.RED_MARSHAL.get(), com.bromax.exofall.entity.boss.RedMarshal.createAttributes().build());
    }

    /** Meteor interiors are lit by plants, so monsters ignore light; they only spawn in meteor biomes anyway. */
    @SubscribeEvent
    public static void spawnPlacements(SpawnPlacementRegisterEvent event) {
        event.register(ModEntities.MUDGRUB.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mudgrub::checkSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.GLASSWING.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkAnyLightMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.BLOODGNAT.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkAnyLightMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.DIVEBELL_BEETLE.get(), SpawnPlacements.Type.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.bromax.exofall.entity.mob.swamp.DivebellBeetle::checkSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.REEDMANTIS.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anyLightHostile, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.COMBWASP.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anyLightHostile, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.STINGER.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anyLightHostile, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.NURSEMAID.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anyLightHostile, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.WAXMITE.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anyLightHostile, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.LARVA_COCOON.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anyLightHostile, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.SANDDIVER.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anyLightHostile, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.SHIELDBACK.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anyLightHostile, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.EMBER_BEETLE.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anySolidGround, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.ROLLER.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anyLightHostile, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.GOLDEN_SCARAB.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anySolidGround, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.TWIGWALKER.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anySolidGround, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.BLOOMMANTIS.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anyLightHostile, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.LEAFCUTTER.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anySolidGround, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.LANTERN_MOTH.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anyLightHostile, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.BOGSPINNER.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anyLightHostile, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.MIRE_LEECH.get(), SpawnPlacements.Type.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.bromax.exofall.entity.mob.swamp.MireLeech::checkSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.HONEYGUARD.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anyLightHostile, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.PROPOLIS_SPITTER.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anyLightHostile, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.ANTLION.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anyLightHostile, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.TOMB_SCORPION.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anyLightHostile, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.CANOPY_ASSASSIN.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anyLightHostile, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.POUNCER.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anyLightHostile, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.SCENTRUNNER.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anyLightHostile, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.GATEHEAD.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anyLightHostile, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.MORTAR_MASON.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anySolidGround, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.CASK_ANT.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anySolidGround, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.TRAPJAW.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anyLightHostile, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.BURSTLING.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MobSetup::anyLightHostile, SpawnPlacementRegisterEvent.Operation.REPLACE);
    }

    /** Hostile bugs: any light level (meteor interiors are plant-lit), not in Peaceful. */
    static <T extends net.minecraft.world.entity.Mob> boolean anyLightHostile(EntityType<T> type, net.minecraft.world.level.ServerLevelAccessor level,
            net.minecraft.world.entity.MobSpawnType reason, net.minecraft.core.BlockPos pos, net.minecraft.util.RandomSource random) {
        return level.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL && net.minecraft.world.entity.Mob.checkMobSpawnRules(type, level, reason, pos, random);
    }

    /** Creatures: any solid floor at any light level. */
    static <T extends net.minecraft.world.entity.Mob> boolean anySolidGround(EntityType<T> type, net.minecraft.world.level.LevelAccessor level,
            net.minecraft.world.entity.MobSpawnType reason, net.minecraft.core.BlockPos pos, net.minecraft.util.RandomSource random) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP);
    }

    private MobSetup() {}
}
