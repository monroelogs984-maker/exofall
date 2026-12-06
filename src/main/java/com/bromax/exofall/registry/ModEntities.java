package com.bromax.exofall.registry;

import com.bromax.exofall.Exofall;
import com.bromax.exofall.entity.ExofallBoat;
import com.bromax.exofall.entity.ExofallChestBoat;
import com.bromax.exofall.entity.mob.Bloodgnat;
import com.bromax.exofall.entity.mob.Glasswing;
import com.bromax.exofall.entity.mob.Mudgrub;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import com.bromax.exofall.port.DeferredHolder;
import com.bromax.exofall.port.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Exofall.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<ExofallBoat>> BOAT = ENTITIES.register("boat",
            () -> EntityType.Builder.<ExofallBoat>of(ExofallBoat::new, MobCategory.MISC)
                    .sized(1.375F, 0.5625F).clientTrackingRange(10).build("exofall:boat"));
    public static final DeferredHolder<EntityType<?>, EntityType<ExofallChestBoat>> CHEST_BOAT = ENTITIES.register("chest_boat",
            () -> EntityType.Builder.<ExofallChestBoat>of(ExofallChestBoat::new, MobCategory.MISC)
                    .sized(1.375F, 0.5625F).clientTrackingRange(10).build("exofall:chest_boat"));

    // ---- Swamp meteor mobs
    public static final DeferredHolder<EntityType<?>, EntityType<Mudgrub>> MUDGRUB = ENTITIES.register("mudgrub",
            () -> EntityType.Builder.of(Mudgrub::new, MobCategory.CREATURE)
                    .sized(1.0F, 0.9F).clientTrackingRange(8).build("exofall:mudgrub"));
    public static final DeferredHolder<EntityType<?>, EntityType<Glasswing>> GLASSWING = ENTITIES.register("glasswing",
            () -> EntityType.Builder.of(Glasswing::new, MobCategory.MONSTER)
                    .sized(1.6F, 1.2F).clientTrackingRange(10).build("exofall:glasswing"));
    public static final DeferredHolder<EntityType<?>, EntityType<Bloodgnat>> BLOODGNAT = ENTITIES.register("bloodgnat",
            () -> EntityType.Builder.of(Bloodgnat::new, MobCategory.MONSTER)
                    .sized(0.9F, 1.1F).clientTrackingRange(8).build("exofall:bloodgnat"));

    // ---- Meteor lesser mobs (generated list, see tools/mobs)
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.swamp.DivebellBeetle>> DIVEBELL_BEETLE = ENTITIES.register("divebell_beetle",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.swamp.DivebellBeetle::new, MobCategory.WATER_CREATURE)
                    .sized(1.2F, 0.7F).clientTrackingRange(10).build("exofall:divebell_beetle"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.swamp.Reedmantis>> REEDMANTIS = ENTITIES.register("reedmantis",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.swamp.Reedmantis::new, MobCategory.MONSTER)
                    .sized(0.9F, 1.6F).clientTrackingRange(10).build("exofall:reedmantis"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.hive.Combwasp>> COMBWASP = ENTITIES.register("combwasp",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.hive.Combwasp::new, MobCategory.MONSTER)
                    .sized(0.9F, 0.9F).clientTrackingRange(10).build("exofall:combwasp"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.hive.Stinger>> STINGER = ENTITIES.register("stinger",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.hive.Stinger::new, MobCategory.MONSTER)
                    .sized(1.4F, 1.3F).clientTrackingRange(10).build("exofall:stinger"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.hive.Nursemaid>> NURSEMAID = ENTITIES.register("nursemaid",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.hive.Nursemaid::new, MobCategory.MONSTER)
                    .sized(1.0F, 1.0F).clientTrackingRange(10).build("exofall:nursemaid"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.hive.Waxmite>> WAXMITE = ENTITIES.register("waxmite",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.hive.Waxmite::new, MobCategory.MONSTER)
                    .sized(0.9F, 0.6F).clientTrackingRange(10).build("exofall:waxmite"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.hive.LarvaCocoon>> LARVA_COCOON = ENTITIES.register("larva_cocoon",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.hive.LarvaCocoon::new, MobCategory.MONSTER)
                    .sized(0.75F, 1.2F).clientTrackingRange(10).build("exofall:larva_cocoon"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.desert.Sanddiver>> SANDDIVER = ENTITIES.register("sanddiver",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.desert.Sanddiver::new, MobCategory.MONSTER)
                    .sized(1.0F, 0.7F).clientTrackingRange(10).build("exofall:sanddiver"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.desert.Shieldback>> SHIELDBACK = ENTITIES.register("shieldback",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.desert.Shieldback::new, MobCategory.MONSTER)
                    .sized(1.5F, 1.3F).clientTrackingRange(10).build("exofall:shieldback"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.desert.EmberBeetle>> EMBER_BEETLE = ENTITIES.register("ember_beetle",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.desert.EmberBeetle::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.5F).clientTrackingRange(10).build("exofall:ember_beetle"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.desert.Roller>> ROLLER = ENTITIES.register("roller",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.desert.Roller::new, MobCategory.MONSTER)
                    .sized(1.1F, 0.9F).clientTrackingRange(10).build("exofall:roller"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.desert.GoldenScarab>> GOLDEN_SCARAB = ENTITIES.register("golden_scarab",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.desert.GoldenScarab::new, MobCategory.CREATURE)
                    .sized(0.8F, 0.7F).clientTrackingRange(10).build("exofall:golden_scarab"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.rainforest.Twigwalker>> TWIGWALKER = ENTITIES.register("twigwalker",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.rainforest.Twigwalker::new, MobCategory.CREATURE)
                    .sized(1.0F, 1.0F).clientTrackingRange(10).build("exofall:twigwalker"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.rainforest.Bloommantis>> BLOOMMANTIS = ENTITIES.register("bloommantis",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.rainforest.Bloommantis::new, MobCategory.MONSTER)
                    .sized(0.9F, 1.6F).clientTrackingRange(10).build("exofall:bloommantis"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.rainforest.Leafcutter>> LEAFCUTTER = ENTITIES.register("leafcutter",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.rainforest.Leafcutter::new, MobCategory.CREATURE)
                    .sized(0.8F, 0.8F).clientTrackingRange(10).build("exofall:leafcutter"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.rainforest.LanternMoth>> LANTERN_MOTH = ENTITIES.register("lantern_moth",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.rainforest.LanternMoth::new, MobCategory.AMBIENT)
                    .sized(0.8F, 0.6F).clientTrackingRange(10).build("exofall:lantern_moth"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.desert.RolledBoulder>> ROLLED_BOULDER = ENTITIES.register("rolled_boulder",
            () -> EntityType.Builder.<com.bromax.exofall.entity.mob.desert.RolledBoulder>of(com.bromax.exofall.entity.mob.desert.RolledBoulder::new, MobCategory.MISC)
                    .sized(0.75F, 0.75F).clientTrackingRange(8).updateInterval(1).noSummon().build("exofall:rolled_boulder"));

    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.boss.TerrorOfTheBog>> TERROR_OF_THE_BOG = ENTITIES.register("terror_of_the_bog",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.boss.TerrorOfTheBog::new, MobCategory.MONSTER)
                    .sized(3.2F, 1.7F).clientTrackingRange(16).fireImmune().build("exofall:terror_of_the_bog"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.boss.WaxenQueen>> WAXEN_QUEEN = ENTITIES.register("waxen_queen",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.boss.WaxenQueen::new, MobCategory.MONSTER)
                    .sized(2.6F, 3.0F).clientTrackingRange(16).fireImmune().build("exofall:waxen_queen"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.boss.DozenLeggedWrath>> DOZEN_LEGGED_WRATH = ENTITIES.register("dozen_legged_wrath",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.boss.DozenLeggedWrath::new, MobCategory.MONSTER)
                    .sized(2.0F, 1.5F).clientTrackingRange(16).fireImmune().build("exofall:dozen_legged_wrath"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.boss.ApexMantis>> APEX_MANTIS = ENTITIES.register("apex_mantis",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.boss.ApexMantis::new, MobCategory.MONSTER)
                    .sized(2.2F, 4.8F).clientTrackingRange(16).fireImmune().build("exofall:apex_mantis"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.boss.BossGlob>> BOSS_GLOB = ENTITIES.register("boss_glob",
            () -> EntityType.Builder.<com.bromax.exofall.entity.boss.BossGlob>of(com.bromax.exofall.entity.boss.BossGlob::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(2).noSummon().build("exofall:boss_glob"));

    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.swamp.Bogspinner>> BOGSPINNER = ENTITIES.register("bogspinner",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.swamp.Bogspinner::new, MobCategory.MONSTER)
                    .sized(1.4F, 0.9F).clientTrackingRange(10).build("exofall:bogspinner"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.swamp.MireLeech>> MIRE_LEECH = ENTITIES.register("mire_leech",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.swamp.MireLeech::new, MobCategory.MONSTER)
                    .sized(0.7F, 0.35F).clientTrackingRange(10).updateInterval(1).build("exofall:mire_leech"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.hive.Honeyguard>> HONEYGUARD = ENTITIES.register("honeyguard",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.hive.Honeyguard::new, MobCategory.MONSTER)
                    .sized(1.4F, 2.1F).clientTrackingRange(10).build("exofall:honeyguard"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.hive.PropolisSpitter>> PROPOLIS_SPITTER = ENTITIES.register("propolis_spitter",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.hive.PropolisSpitter::new, MobCategory.MONSTER)
                    .sized(1.0F, 1.0F).clientTrackingRange(10).build("exofall:propolis_spitter"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.desert.Antlion>> ANTLION = ENTITIES.register("antlion",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.desert.Antlion::new, MobCategory.MONSTER)
                    .sized(1.2F, 0.8F).clientTrackingRange(10).build("exofall:antlion"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.desert.TombScorpion>> TOMB_SCORPION = ENTITIES.register("tomb_scorpion",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.desert.TombScorpion::new, MobCategory.MONSTER)
                    .sized(1.3F, 0.9F).clientTrackingRange(10).build("exofall:tomb_scorpion"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.rainforest.CanopyAssassin>> CANOPY_ASSASSIN = ENTITIES.register("canopy_assassin",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.rainforest.CanopyAssassin::new, MobCategory.MONSTER)
                    .sized(1.0F, 0.7F).clientTrackingRange(10).build("exofall:canopy_assassin"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.rainforest.Pouncer>> POUNCER = ENTITIES.register("pouncer",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.rainforest.Pouncer::new, MobCategory.MONSTER)
                    .sized(1.0F, 0.7F).clientTrackingRange(10).build("exofall:pouncer"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.SpitGlob>> SPIT_GLOB = ENTITIES.register("spit_glob",
            () -> EntityType.Builder.<com.bromax.exofall.entity.mob.SpitGlob>of(com.bromax.exofall.entity.mob.SpitGlob::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F).clientTrackingRange(6).updateInterval(5).noSummon().build("exofall:spit_glob"));

    // ---- Colony meteor
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.colony.Scentrunner>> SCENTRUNNER = ENTITIES.register("scentrunner",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.colony.Scentrunner::new, MobCategory.MONSTER)
                    .sized(0.9F, 0.8F).clientTrackingRange(10).build("exofall:scentrunner"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.colony.Gatehead>> GATEHEAD = ENTITIES.register("gatehead",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.colony.Gatehead::new, MobCategory.MONSTER)
                    .sized(1.4F, 1.3F).clientTrackingRange(10).build("exofall:gatehead"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.colony.MortarMason>> MORTAR_MASON = ENTITIES.register("mortar_mason",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.colony.MortarMason::new, MobCategory.CREATURE)
                    .sized(1.1F, 1.0F).clientTrackingRange(10).build("exofall:mortar_mason"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.colony.CaskAnt>> CASK_ANT = ENTITIES.register("cask_ant",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.colony.CaskAnt::new, MobCategory.CREATURE)
                    .sized(0.9F, 1.0F).clientTrackingRange(10).build("exofall:cask_ant"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.colony.Trapjaw>> TRAPJAW = ENTITIES.register("trapjaw",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.colony.Trapjaw::new, MobCategory.MONSTER)
                    .sized(1.2F, 0.9F).clientTrackingRange(10).build("exofall:trapjaw"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.mob.colony.Burstling>> BURSTLING = ENTITIES.register("burstling",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.mob.colony.Burstling::new, MobCategory.MONSTER)
                    .sized(0.8F, 0.8F).clientTrackingRange(10).build("exofall:burstling"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.bromax.exofall.entity.boss.RedMarshal>> RED_MARSHAL = ENTITIES.register("red_marshal",
            () -> EntityType.Builder.of(com.bromax.exofall.entity.boss.RedMarshal::new, MobCategory.MONSTER)
                    .sized(2.8F, 2.9F).clientTrackingRange(16).fireImmune().build("exofall:red_marshal"));



    /** 1.20.1's EntityType.Builder has no eyeHeight(); Bug and ExofallBoss look their eye height up here instead. */
    private static final java.util.Map<String, Float> EYE_HEIGHTS = new java.util.HashMap<>();
    static {
        EYE_HEIGHTS.put("boat", 0.5625F);
        EYE_HEIGHTS.put("chest_boat", 0.5625F);
        EYE_HEIGHTS.put("mudgrub", 0.6F);
        EYE_HEIGHTS.put("glasswing", 1.0F);
        EYE_HEIGHTS.put("bloodgnat", 0.8F);
        EYE_HEIGHTS.put("divebell_beetle", 0.5F);
        EYE_HEIGHTS.put("reedmantis", 1.4F);
        EYE_HEIGHTS.put("combwasp", 0.6F);
        EYE_HEIGHTS.put("stinger", 0.9F);
        EYE_HEIGHTS.put("nursemaid", 0.7F);
        EYE_HEIGHTS.put("waxmite", 0.35F);
        EYE_HEIGHTS.put("larva_cocoon", 0.8F);
        EYE_HEIGHTS.put("sanddiver", 0.5F);
        EYE_HEIGHTS.put("shieldback", 0.6F);
        EYE_HEIGHTS.put("ember_beetle", 0.35F);
        EYE_HEIGHTS.put("roller", 0.6F);
        EYE_HEIGHTS.put("golden_scarab", 0.5F);
        EYE_HEIGHTS.put("twigwalker", 0.8F);
        EYE_HEIGHTS.put("bloommantis", 1.4F);
        EYE_HEIGHTS.put("leafcutter", 0.5F);
        EYE_HEIGHTS.put("lantern_moth", 0.4F);
        EYE_HEIGHTS.put("terror_of_the_bog", 1.3F);
        EYE_HEIGHTS.put("waxen_queen", 2.2F);
        EYE_HEIGHTS.put("dozen_legged_wrath", 1.1F);
        EYE_HEIGHTS.put("apex_mantis", 4.2F);
        EYE_HEIGHTS.put("bogspinner", 0.6F);
        EYE_HEIGHTS.put("mire_leech", 0.2F);
        EYE_HEIGHTS.put("honeyguard", 1.6F);
        EYE_HEIGHTS.put("propolis_spitter", 0.7F);
        EYE_HEIGHTS.put("antlion", 0.5F);
        EYE_HEIGHTS.put("tomb_scorpion", 0.6F);
        EYE_HEIGHTS.put("canopy_assassin", 0.5F);
        EYE_HEIGHTS.put("pouncer", 0.5F);
        EYE_HEIGHTS.put("scentrunner", 0.6F);
        EYE_HEIGHTS.put("gatehead", 0.8F);
        EYE_HEIGHTS.put("mortar_mason", 0.7F);
        EYE_HEIGHTS.put("cask_ant", 0.6F);
        EYE_HEIGHTS.put("trapjaw", 0.6F);
        EYE_HEIGHTS.put("burstling", 0.5F);
        EYE_HEIGHTS.put("red_marshal", 2.0F);
    }

    public static float eyeHeight(net.minecraft.world.entity.EntityType<?> type, net.minecraft.world.entity.EntityDimensions dims) {
        var key = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type);
        Float e = Exofall.MOD_ID.equals(key.getNamespace()) ? EYE_HEIGHTS.get(key.getPath()) : null;
        return e == null ? dims.height * 0.85F : e * (dims.height / baseHeight(type));
    }

    private static float baseHeight(net.minecraft.world.entity.EntityType<?> type) {
        return type.getDimensions().height;
    }

    private ModEntities() {}
}
