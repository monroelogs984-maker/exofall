package com.bromax.exofall.config;

import net.minecraftforge.common.config.Configuration;

import java.io.File;

/**
 * Common config (config/exofall.cfg). Defaults are tuned for Sovereign 202's late game; other packs can scale them.
 * Same settings as the 1.20.1/1.21.1 versions. Read at startup and when changed in the in-game config screen.
 */
public final class ExofallConfig {
    private static Configuration config;

    /** Multiplier on Exofall weapon damage. 1.0 = Sovereign 202 balance. */
    public static double GEAR_DAMAGE_MULTIPLIER = 1.0;
    /** Multiplier on Exofall armour and toughness values (player armour and bug armour). 1.0 = Sovereign 202 balance. */
    public static double GEAR_ARMOR_MULTIPLIER = 1.0;
    /** Quadblade of the Sands: how long (ticks) a hit leaves the target Sandbound (slowed). */
    public static int QUADBLADE_SLOW_TICKS = 60;
    /** Royal Grandhammer: share of the damage dealt that heals the wielder. */
    public static double GRANDHAMMER_LIFESTEAL = 0.10;
    /** Glasswing Scythe: upward speed of the launch (0.54 = about 2 blocks). 0 = no launch. */
    public static double SCYTHE_LAUNCH_SPEED = 0.54;
    /** Glasswing Scythe: ticks between launches. */
    public static int SCYTHE_LAUNCH_COOLDOWN = 80;
    /** Serrated Longsword: most Bleeding stacks one target can have. */
    public static int LONGSWORD_BLEED_STACKS = 3;
    /** Trapjaw Pincer: backward launch speed of the charged snap. 0 = no launch. */
    public static double PINCER_LEAP = 1.35;
    /** Trapjaw Pincer: ticks between snaps. */
    public static int PINCER_COOLDOWN = 70;
    /** Mireweave: each piece cuts how far mobs see you by this fraction. */
    public static double MIRE_SIGHT = 0.125;
    /** Mireweave: each piece adds this much damage on mobs that aren't targeting you (0.075 = +7.5%). */
    public static double MIRE_AMBUSH = 0.075;
    /** Reinforced Carapace: each piece blocks this fraction of projectile damage. */
    public static double CARAPACE_BLOCK = 0.10;
    /** Crystallized Honey, full set: extra movement speed (0.15 = +15%). */
    public static double HONEY_SPEED = 0.15;
    /** Crystallized Honey, full set: constant Regeneration I. */
    public static boolean HONEY_REGEN = true;
    /** Marchplate: each piece adds this much damage for every ally nearby (0.02 = +2%). */
    public static double MARCH_PER_PIECE = 0.02;
    /** Marchplate: most allies that count. */
    public static int MARCH_MAX_ALLIES = 3;
    /** Ancientstone: each piece slows you by this fraction (0.025 = -2.5%). */
    public static double ANCIENTSTONE_SLOW = 0.025;
    /** Lantern Moth Pendant: hostile mobs within this many blocks get outlined. */
    public static double MOTH_RANGE = 8.0;
    /** Lantern Moth Pendant: works where the light level is below this. */
    public static int MOTH_DARK = 7;
    /** Mute Gland: colony scent lasts this many times shorter. */
    public static int MUTE_SCENT_FACTOR = 4;
    /** Mute Gland: how far mobs notice the wearer, as a fraction of normal. */
    public static double MUTE_SIGHT = 0.75;
    /** How long (ticks) a Scentrunner's mark lasts. */
    public static int SCENT_TICKS = 900;
    /** Multiplier on meteor mob max health. Tamed pets don't get it (they use pets.tamedHealthMultiplier). */
    public static double MOB_HEALTH_MULTIPLIER = 1.0;
    /** Multiplier on all damage meteor mobs deal (melee, stings, spit, boulders...). Tamed pets don't get it. */
    public static double MOB_DAMAGE_MULTIPLIER = 1.0;
    /** Multiplier on boss max health. */
    public static double BOSS_HEALTH_MULTIPLIER = 1.0;
    /** Multiplier on all damage bosses deal. Minions they summon use mobs.damageMultiplier. */
    public static double BOSS_DAMAGE_MULTIPLIER = 1.0;
    /** A nest only spawns while a player is within this many blocks. */
    public static int NEST_RANGE = 16;
    /** A nest stops spawning while this many meteor bugs are within 10 blocks of it. */
    public static int NEST_CAP = 6;
    /** Shortest wait (ticks) between spawns. */
    public static int NEST_DELAY_MIN = 160;
    /** Longest wait (ticks) between spawns (raised to the minimum if lower). */
    public static int NEST_DELAY_MAX = 360;
    /** A treat tames a wild bug 1 time in this many. 1 = always. */
    public static int PET_TAME_ODDS = 3;
    /** How long (ticks) a fed tamed adult looks for a mate. */
    public static int PET_LOVE_TICKS = 600;
    /** Ticks before a pet can breed again. 6000 = 5 minutes. */
    public static int PET_BREED_COOLDOWN = 6000;
    /** Ticks for a baby to grow up. 24000 = one Minecraft day. Each treat takes off a tenth. */
    public static int PET_GROW_TICKS = 24000;
    /** Tamed bugs get this many times their wild max health. */
    public static double PET_HEALTH_MULTIPLIER = 1.5;
    /** Tamed fighters deal this many times their wild melee damage. */
    public static double PET_DAMAGE_MULTIPLIER = 1.0;
    /** A following pet walks or flies back to you when it's further than this (blocks). */
    public static double PET_FOLLOW_DISTANCE = 6.0;
    /** A following pet teleports next to you when it's further than this (blocks). 0 = never teleport. */
    public static double PET_TELEPORT_DISTANCE = 24.0;
    /** Can owners hurt their own pets (and can pets hurt their owner's other pets)? */
    public static boolean PET_OWNER_FRIENDLY_FIRE = false;
    /** Tell the owner in chat when a pet dies. */
    public static boolean PET_DEATH_MESSAGE = true;
    /** Monsters this close to a tamed Shieldback that are after its owner switch to the Shieldback. 0 = no taunt. */
    public static double PET_TAUNT_RADIUS = 8.0;
    /** Ticks between taunts. */
    public static int PET_TAUNT_INTERVAL = 60;
    /** Can the taunt pull bosses (any mob in the c:bosses tag, and Exofall's own bosses)? */
    public static boolean PET_TAUNT_BOSSES = false;
    /** A tamed mantis's first hit on each new target deals this many times normal damage. */
    public static double PET_AMBUSH_MULTIPLIER = 2.0;
    /** How far (blocks) a tamed Nursemaid looks for her owner and the owner's pets to heal. */
    public static double PET_HEAL_RANGE = 16.0;
    /** Ticks between heals while she's next to a patient. */
    public static int PET_HEAL_INTERVAL = 40;
    /** Health per heal on a player (2 = one heart). */
    public static double PET_HEAL_PLAYER = 1.0;
    /** Health per heal on a pet. */
    public static double PET_HEAL_PET = 4.0;
    /** Average ticks between digs (each dig is 75% to 125% of this). 6000 = 5 minutes. 0 = never digs. */
    public static int PET_DIG_INTERVAL = 6000;
    /** Ticks between ore searches. 0 = never searches. */
    public static int PET_SENSE_INTERVAL = 600;
    /** Search radius in blocks (any block in the c:ores tag; gold ores win). */
    public static int PET_SENSE_RADIUS = 10;
    /** Average ticks between digs (75% to 125% of this). 0 = never digs. */
    public static int PET_NUGGET_INTERVAL = 6000;
    /** Mireweave: monsters only notice the pet within this fraction of their follow range (unless it hits them). */
    public static double PET_MIREWEAVE_DETECTION = 0.5;
    /** Crystallized Honey: the pet heals 1 health every this many ticks. 0 = off. */
    public static int PET_HONEY_REGEN_INTERVAL = 60;
    /** Marchplate bug armour: the pet's damage multiplier while its owner is within 12 blocks. */
    public static double PET_MARCH_DAMAGE = 1.25;
    /** Reinforced Carapace: the pet takes this fraction of projectile damage. */
    public static double PET_CARAPACE_PROJECTILE = 0.6;
    /** Ancientstone: extra knockback resistance on top of the armour's own 0.2. */
    public static double PET_ANCIENTSTONE_KNOCKBACK = 0.3;

    // ---- client (same file, category "client")
    /** Play the camera intro when a boss wakes. Off = you keep your own view during its 5 second wake-up. */
    public static boolean BOSS_CINEMATIC = true;
    /** Draw bug armour on tamed pets. */
    public static boolean PET_ARMOUR = true;

    public static void load(File file) {
        config = new Configuration(file);
        config.load();
        reload();
    }

    public static Configuration config() {
        return config;
    }

    public static void reload() {
        Configuration c = config;
        GEAR_DAMAGE_MULTIPLIER = c.get("gear", "damageMultiplier", 1.0, "Multiplier on Exofall weapon damage. 1.0 = Sovereign 202 balance.", 0.1, 10.0).getDouble();
        GEAR_ARMOR_MULTIPLIER = c.get("gear", "armorMultiplier", 1.0, "Multiplier on Exofall armour and toughness values (player armour and bug armour). 1.0 = Sovereign 202 balance.", 0.1, 10.0).getDouble();
        QUADBLADE_SLOW_TICKS = c.get("gear.weapons", "quadbladeSandboundTicks", 60, "Quadblade of the Sands: how long (ticks) a hit leaves the target Sandbound (slowed).", 0, 1200).getInt();
        GRANDHAMMER_LIFESTEAL = c.get("gear.weapons", "grandhammerLifesteal", 0.10, "Royal Grandhammer: share of the damage dealt that heals the wielder.", 0.0, 1.0).getDouble();
        SCYTHE_LAUNCH_SPEED = c.get("gear.weapons", "scytheLaunchSpeed", 0.54, "Glasswing Scythe: upward speed of the launch (0.54 = about 2 blocks). 0 = no launch.", 0.0, 3.0).getDouble();
        SCYTHE_LAUNCH_COOLDOWN = c.get("gear.weapons", "scytheLaunchCooldownTicks", 80, "Glasswing Scythe: ticks between launches.", 0, 1200).getInt();
        LONGSWORD_BLEED_STACKS = c.get("gear.weapons", "longswordMaxBleedStacks", 3, "Serrated Longsword: most Bleeding stacks one target can have.", 1, 10).getInt();
        PINCER_LEAP = c.get("gear.weapons", "pincerLeapSpeed", 1.35, "Trapjaw Pincer: backward launch speed of the charged snap. 0 = no launch.", 0.0, 3.0).getDouble();
        PINCER_COOLDOWN = c.get("gear.weapons", "pincerCooldownTicks", 70, "Trapjaw Pincer: ticks between snaps.", 0, 1200).getInt();
        MIRE_SIGHT = c.get("gear.armour", "mireweaveSightPerPiece", 0.125, "Mireweave: each piece cuts how far mobs see you by this fraction.", 0.0, 0.25).getDouble();
        MIRE_AMBUSH = c.get("gear.armour", "mireweaveAmbushPerPiece", 0.075, "Mireweave: each piece adds this much damage on mobs that aren't targeting you (0.075 = +7.5%).", 0.0, 1.0).getDouble();
        CARAPACE_BLOCK = c.get("gear.armour", "carapaceProjectilePerPiece", 0.10, "Reinforced Carapace: each piece blocks this fraction of projectile damage.", 0.0, 0.25).getDouble();
        HONEY_SPEED = c.get("gear.armour", "honeyFullSetSpeed", 0.15, "Crystallized Honey, full set: extra movement speed (0.15 = +15%).", 0.0, 2.0).getDouble();
        HONEY_REGEN = c.get("gear.armour", "honeyFullSetRegeneration", true, "Crystallized Honey, full set: constant Regeneration I.").getBoolean();
        MARCH_PER_PIECE = c.get("gear.armour", "marchplateDamagePerPiecePerAlly", 0.02, "Marchplate: each piece adds this much damage for every ally nearby (0.02 = +2%).", 0.0, 0.25).getDouble();
        MARCH_MAX_ALLIES = c.get("gear.armour", "marchplateMaxAllies", 3, "Marchplate: most allies that count.", 1, 16).getInt();
        ANCIENTSTONE_SLOW = c.get("gear.armour", "ancientstoneSlowPerPiece", 0.025, "Ancientstone: each piece slows you by this fraction (0.025 = -2.5%).", 0.0, 0.25).getDouble();
        MOTH_RANGE = c.get("gear.baubles", "lanternMothRange", 8.0, "Lantern Moth Pendant: hostile mobs within this many blocks get outlined.", 1.0, 32.0).getDouble();
        MOTH_DARK = c.get("gear.baubles", "lanternMothBelowLight", 7, "Lantern Moth Pendant: works where the light level is below this.", 1, 16).getInt();
        MUTE_SCENT_FACTOR = c.get("gear.baubles", "muteGlandScentDivisor", 4, "Mute Gland: colony scent lasts this many times shorter.", 1, 20).getInt();
        MUTE_SIGHT = c.get("gear.baubles", "muteGlandSight", 0.75, "Mute Gland: how far mobs notice the wearer, as a fraction of normal.", 0.1, 1.0).getDouble();
        SCENT_TICKS = c.get("gear.baubles", "colonyScentTicks", 900, "How long (ticks) a Scentrunner's mark lasts.", 100, 12000).getInt();
        MOB_HEALTH_MULTIPLIER = c.get("mobs", "healthMultiplier", 1.0, "Multiplier on meteor mob max health. Tamed pets don't get it (they use pets.tamedHealthMultiplier).", 0.1, 20.0).getDouble();
        MOB_DAMAGE_MULTIPLIER = c.get("mobs", "damageMultiplier", 1.0, "Multiplier on all damage meteor mobs deal (melee, stings, spit, boulders...). Tamed pets don't get it.", 0.1, 20.0).getDouble();
        BOSS_HEALTH_MULTIPLIER = c.get("bosses", "healthMultiplier", 1.0, "Multiplier on boss max health.", 0.1, 20.0).getDouble();
        BOSS_DAMAGE_MULTIPLIER = c.get("bosses", "damageMultiplier", 1.0, "Multiplier on all damage bosses deal. Minions they summon use mobs.damageMultiplier.", 0.1, 20.0).getDouble();
        NEST_RANGE = c.get("nests", "activationRange", 16, "A nest only spawns while a player is within this many blocks.", 4, 64).getInt();
        NEST_CAP = c.get("nests", "mobCap", 6, "A nest stops spawning while this many meteor bugs are within 10 blocks of it.", 1, 32).getInt();
        NEST_DELAY_MIN = c.get("nests", "spawnDelayMinTicks", 160, "Shortest wait (ticks) between spawns.", 20, 72000).getInt();
        NEST_DELAY_MAX = c.get("nests", "spawnDelayMaxTicks", 360, "Longest wait (ticks) between spawns (raised to the minimum if lower).", 20, 72000).getInt();
        PET_TAME_ODDS = c.get("pets", "tameOdds", 3, "A treat tames a wild bug 1 time in this many. 1 = always.", 1, 100).getInt();
        PET_LOVE_TICKS = c.get("pets", "loveTicks", 600, "How long (ticks) a fed tamed adult looks for a mate.", 20, 72000).getInt();
        PET_BREED_COOLDOWN = c.get("pets", "breedCooldownTicks", 6000, "Ticks before a pet can breed again. 6000 = 5 minutes.", 0, 720000).getInt();
        PET_GROW_TICKS = c.get("pets", "growTicks", 24000, "Ticks for a baby to grow up. 24000 = one Minecraft day. Each treat takes off a tenth.", 20, 720000).getInt();
        PET_HEALTH_MULTIPLIER = c.get("pets", "tamedHealthMultiplier", 1.5, "Tamed bugs get this many times their wild max health.", 0.1, 20.0).getDouble();
        PET_DAMAGE_MULTIPLIER = c.get("pets", "tamedDamageMultiplier", 1.0, "Tamed fighters deal this many times their wild melee damage.", 0.1, 20.0).getDouble();
        PET_FOLLOW_DISTANCE = c.get("pets", "followDistance", 6.0, "A following pet walks or flies back to you when it's further than this (blocks).", 2.0, 32.0).getDouble();
        PET_TELEPORT_DISTANCE = c.get("pets", "teleportDistance", 24.0, "A following pet teleports next to you when it's further than this (blocks). 0 = never teleport.", 0.0, 128.0).getDouble();
        PET_OWNER_FRIENDLY_FIRE = c.get("pets", "ownerFriendlyFire", false, "Can owners hurt their own pets (and can pets hurt their owner's other pets)?").getBoolean();
        PET_DEATH_MESSAGE = c.get("pets", "deathMessage", true, "Tell the owner in chat when a pet dies.").getBoolean();
        PET_TAUNT_RADIUS = c.get("pets.shieldback", "tauntRadius", 8.0, "Monsters this close to a tamed Shieldback that are after its owner switch to the Shieldback. 0 = no taunt.", 0.0, 32.0).getDouble();
        PET_TAUNT_INTERVAL = c.get("pets.shieldback", "tauntIntervalTicks", 60, "Ticks between taunts.", 10, 1200).getInt();
        PET_TAUNT_BOSSES = c.get("pets.shieldback", "tauntBosses", false, "Can the taunt pull bosses (any mob in the c:bosses tag, and Exofall's own bosses)?").getBoolean();
        PET_AMBUSH_MULTIPLIER = c.get("pets.mantis", "ambushMultiplier", 2.0, "A tamed mantis's first hit on each new target deals this many times normal damage.", 1.0, 10.0).getDouble();
        PET_HEAL_RANGE = c.get("pets.nursemaid", "healRange", 16.0, "How far (blocks) a tamed Nursemaid looks for her owner and the owner's pets to heal.", 2.0, 64.0).getDouble();
        PET_HEAL_INTERVAL = c.get("pets.nursemaid", "healIntervalTicks", 40, "Ticks between heals while she's next to a patient.", 5, 1200).getInt();
        PET_HEAL_PLAYER = c.get("pets.nursemaid", "healPlayer", 1.0, "Health per heal on a player (2 = one heart).", 0.0, 40.0).getDouble();
        PET_HEAL_PET = c.get("pets.nursemaid", "healPet", 4.0, "Health per heal on a pet.", 0.0, 40.0).getDouble();
        PET_DIG_INTERVAL = c.get("pets.mudgrub", "digIntervalTicks", 6000, "Average ticks between digs (each dig is 75% to 125% of this). 6000 = 5 minutes. 0 = never digs.", 0, 720000).getInt();
        PET_SENSE_INTERVAL = c.get("pets.golden_scarab", "senseIntervalTicks", 600, "Ticks between ore searches. 0 = never searches.", 0, 72000).getInt();
        PET_SENSE_RADIUS = c.get("pets.golden_scarab", "senseRadius", 10, "Search radius in blocks (any block in the c:ores tag; gold ores win).", 2, 24).getInt();
        PET_NUGGET_INTERVAL = c.get("pets.golden_scarab", "digIntervalTicks", 6000, "Average ticks between digs (75% to 125% of this). 0 = never digs.", 0, 720000).getInt();
        PET_MIREWEAVE_DETECTION = c.get("pets.bug_armour", "mireweaveDetection", 0.5, "Mireweave: monsters only notice the pet within this fraction of their follow range (unless it hits them).", 0.0, 1.0).getDouble();
        PET_HONEY_REGEN_INTERVAL = c.get("pets.bug_armour", "honeyRegenIntervalTicks", 60, "Crystallized Honey: the pet heals 1 health every this many ticks. 0 = off.", 0, 1200).getInt();
        PET_MARCH_DAMAGE = c.get("pets.bug_armour", "marchplateBugArmourDamage", 1.25, "Marchplate bug armour: the pet's damage multiplier while its owner is within 12 blocks.", 1.0, 4.0).getDouble();
        PET_CARAPACE_PROJECTILE = c.get("pets.bug_armour", "carapaceProjectileTaken", 0.6, "Reinforced Carapace: the pet takes this fraction of projectile damage.", 0.0, 1.0).getDouble();
        PET_ANCIENTSTONE_KNOCKBACK = c.get("pets.bug_armour", "ancientstoneExtraKnockbackResistance", 0.3, "Ancientstone: extra knockback resistance on top of the armour's own 0.2.", 0.0, 1.0).getDouble();
        BOSS_CINEMATIC = c.get("client", "bossCinematic", true, "Play the camera intro when a boss wakes. Off = you keep your own view during its 5 second wake-up.").getBoolean();
        PET_ARMOUR = c.get("client", "showPetArmour", true, "Draw bug armour on tamed pets.").getBoolean();
        if (c.hasChanged()) c.save();
    }

    private ExofallConfig() {}
}
