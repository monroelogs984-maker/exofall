#!/usr/bin/env python3
"""
First-pass 1.20.1 -> 1.12.2 rewrite for Exofall entity code, on top of java_1122 (block-level renames).
Most 1.20 entity method names keep working through the bridges in Bug and the port package (port.E for
vanilla entities, port.ai goals, port.anim for GeckoLib); this handles types, sync data, NBT, sounds,
particles, effects and damage sources. Usage: entity_1122.py <src.java> <dst.java> [sounds1122.txt]
"""
import re, sys, os
sys.path.insert(0, os.path.dirname(__file__))
import java_1122

SOUNDS_1122 = set()

SOUND_FALLBACK = {
    'AMETHYST_BLOCK_BREAK': 'BLOCK_GLASS_BREAK', 'AMETHYST_BLOCK_CHIME': 'BLOCK_NOTE_CHIME',
    'AMETHYST_BLOCK_RESONATE': 'BLOCK_NOTE_BELL', 'AZALEA_LEAVES_BREAK': 'BLOCK_GRASS_BREAK',
    'BAMBOO_BREAK': 'BLOCK_WOOD_BREAK', 'BAMBOO_HIT': 'BLOCK_WOOD_HIT', 'BAMBOO_STEP': 'BLOCK_WOOD_STEP',
    'BEACON_ACTIVATE': 'BLOCK_END_PORTAL_FRAME_FILL', 'BEE_DEATH': 'ENTITY_PARROT_DEATH', 'BEE_HURT': 'ENTITY_PARROT_HURT',
    'BEE_LOOP': 'ENTITY_PARROT_FLY', 'BEE_LOOP_AGGRESSIVE': 'ENTITY_PARROT_FLY', 'BIG_DRIPLEAF_TILT_DOWN': 'BLOCK_WOOD_BUTTON_CLICK_OFF',
    'BUBBLE_COLUMN_UPWARDS_AMBIENT': 'ENTITY_GENERIC_SWIM', 'BUNDLE_INSERT': 'ENTITY_ITEM_PICKUP',
    'ENDER_DRAGON_FLAP': 'ENTITY_ENDERDRAGON_FLAP', 'EVOKER_FANGS_ATTACK': 'EVOCATION_FANGS_ATTACK',
    'FLOWERING_AZALEA_BREAK': 'BLOCK_GRASS_BREAK', 'HONEY_BLOCK_BREAK': 'BLOCK_SLIME_BREAK', 'HONEY_BLOCK_HIT': 'BLOCK_SLIME_HIT',
    'HONEY_BLOCK_PLACE': 'BLOCK_SLIME_PLACE', 'HONEY_BLOCK_SLIDE': 'BLOCK_SLIME_STEP', 'HONEYCOMB_WAX_ON': 'BLOCK_SLIME_PLACE',
    'HONEY_DRINK': 'ENTITY_GENERIC_DRINK', 'IRON_GOLEM_HURT': 'ENTITY_IRONGOLEM_HURT', 'MUD_BREAK': 'BLOCK_GRAVEL_BREAK',
    'MUD_PLACE': 'BLOCK_GRAVEL_PLACE', 'PHANTOM_SWOOP': 'ENTITY_BAT_TAKEOFF', 'RAVAGER_AMBIENT': 'ENTITY_POLAR_BEAR_AMBIENT',
    'RAVAGER_ATTACK': 'ENTITY_IRONGOLEM_ATTACK', 'RAVAGER_DEATH': 'ENTITY_POLAR_BEAR_DEATH', 'RAVAGER_HURT': 'ENTITY_POLAR_BEAR_HURT',
    'RAVAGER_ROAR': 'ENTITY_ENDERDRAGON_GROWL', 'RAVAGER_STUNNED': 'ENTITY_IRONGOLEM_HURT', 'SLIME_DEATH_SMALL': 'ENTITY_SMALL_SLIME_DEATH',
    'SLIME_HURT_SMALL': 'ENTITY_SMALL_SLIME_HURT', 'SLIME_SQUISH_SMALL': 'ENTITY_SMALL_SLIME_SQUISH', 'TRIDENT_THROW': 'ENTITY_ARROW_SHOOT',
    'TURTLE_AMBIENT_LAND': 'ENTITY_COW_STEP', 'TURTLE_EGG_BREAK': 'BLOCK_SLIME_BREAK', 'TURTLE_EGG_CRACK': 'BLOCK_SLIME_HIT',
    'TURTLE_EGG_HATCH': 'ENTITY_CHICKEN_EGG', 'TURTLE_HURT': 'ENTITY_SHULKER_HURT', 'TURTLE_SHAMBLE': 'ENTITY_COW_STEP',
    'WARDEN_DIG': 'BLOCK_GRAVEL_BREAK', 'WARDEN_EMERGE': 'ENTITY_ZOMBIE_BREAK_DOOR_WOOD', 'WOOL_PLACE': 'BLOCK_CLOTH_PLACE',
    'ZOMBIE_ATTACK_WOODEN_DOOR': 'ENTITY_ZOMBIE_ATTACK_DOOR_WOOD', 'SHIELD_BLOCK': 'ITEM_SHIELD_BLOCK', 'SHIELD_BREAK': 'ITEM_SHIELD_BREAK',
    'ARMOR_EQUIP_CHAIN': 'ITEM_ARMOR_EQUIP_CHAIN',
}
PARTICLES = {
    'ANGRY_VILLAGER': 'VILLAGER_ANGRY', 'BUBBLE_POP': 'WATER_BUBBLE', 'CHERRY_LEAVES': 'TOWN_AURA', 'DRIPPING_HONEY': 'DRIP_LAVA',
    'ELECTRIC_SPARK': 'CRIT_MAGIC', 'FALLING_HONEY': 'DRIP_LAVA', 'FALLING_WATER': 'DRIP_WATER', 'FISHING': 'WATER_WAKE',
    'GLOW': 'SPELL_INSTANT', 'HAPPY_VILLAGER': 'VILLAGER_HAPPY', 'POOF': 'EXPLOSION_NORMAL', 'REVERSE_PORTAL': 'PORTAL',
    'SMOKE': 'SMOKE_NORMAL', 'LARGE_SMOKE': 'SMOKE_LARGE', 'SPLASH': 'WATER_SPLASH', 'WAX_ON': 'VILLAGER_HAPPY', 'WHITE_ASH': 'TOWN_AURA',
    'EXPLOSION': 'EXPLOSION_LARGE', 'EXPLOSION_EMITTER': 'EXPLOSION_HUGE', 'ENCHANTED_HIT': 'CRIT_MAGIC', 'BUBBLE': 'WATER_BUBBLE',
    'DRIPPING_WATER': 'DRIP_WATER', 'DRIPPING_LAVA': 'DRIP_LAVA', 'ENCHANT': 'ENCHANTMENT_TABLE', 'WITCH': 'SPELL_WITCH',
    'EFFECT': 'SPELL', 'ENTITY_EFFECT': 'SPELL_MOB', 'ITEM_SLIME': 'SLIME', 'SQUID_INK': 'SMOKE_LARGE', 'SNOWFLAKE': 'SNOW_SHOVEL',
    'TOTEM_OF_UNDYING': 'TOTEM', 'FIREWORK': 'FIREWORKS_SPARK', 'MYCELIUM': 'TOWN_AURA', 'UNDERWATER': 'SUSPENDED',
    'BLOCK': 'BLOCK_CRACK', 'ITEM': 'ITEM_CRACK', 'DUST': 'REDSTONE', 'SOUL': 'SPELL_MOB', 'SCULK_SOUL': 'SPELL_MOB',
}
EFFECTS = {'MOVEMENT_SLOWDOWN': 'SLOWNESS', 'MOVEMENT_SPEED': 'SPEED', 'DIG_SLOWDOWN': 'MINING_FATIGUE', 'DIG_SPEED': 'HASTE',
           'DAMAGE_RESISTANCE': 'RESISTANCE', 'CONFUSION': 'NAUSEA', 'DAMAGE_BOOST': 'STRENGTH', 'JUMP': 'JUMP_BOOST',
           'HEAL': 'INSTANT_HEALTH', 'HARM': 'INSTANT_DAMAGE', 'SLOW_FALLING': 'LEVITATION', 'DARKNESS': 'BLINDNESS'}


def sound(m):
    n = m.group(1)
    if n in SOUND_FALLBACK:
        return 'SoundEvents.' + SOUND_FALLBACK[n]
    for p in ('ENTITY_', 'BLOCK_', 'ITEM_', 'AMBIENT_', ''):
        if p + n in SOUNDS_1122:
            return 'SoundEvents.' + p + n
    return 'SoundEvents.' + n  # unknown: left for the compiler


TYPES = [
    (r'\bPathfinderMob\b', 'EntityCreature'), (r'\bMob\b', 'EntityLiving'), (r'\bLivingEntity\b', 'EntityLivingBase'),
    (r'\bServerPlayer\b', 'EntityPlayerMP'), (r'\bPlayer\b', 'EntityPlayer'), (r'\bMonster\b', 'EntityMob'), (r'\bEnemy\b', 'IMob'),
    (r'\bAnimal\b', 'EntityAnimal'), (r'\bAgeableMob\b', 'EntityAgeable'), (r'\bItemEntity\b', 'EntityItem'),
    (r'\bExperienceOrb\b', 'EntityXPOrb'), (r'\bMobEffectInstance\b', 'PotionEffect'), (r'\bMobEffect\b', 'Potion'),
    (r'\bInteractionHand\b', 'EnumHand'), (r'\bSoundSource\b', 'SoundCategory'), (r'\bParticleTypes\b', 'EnumParticleTypes'),
    (r'\bEntityDataAccessor\b', 'DataParameter'), (r'\bSynchedEntityData\.defineId\b', 'EntityDataManager.createKey'),
    (r'\bEntityDataSerializers\.INT\b', 'DataSerializers.VARINT'), (r'\bEntityDataSerializers\.OPTIONAL_UUID\b', 'DataSerializers.OPTIONAL_UNIQUE_ID'),
    (r'\bEntityDataSerializers\.', 'DataSerializers.'), (r'\bentityData\b', 'dataManager'), (r'\bdataManager\.define\(', 'dataManager.register('),
    (r'\bAnimatableInstanceCache\b', 'AnimationFactory'), (r'\bGeckoLibUtil\.createInstanceCache\(', 'GeoEntity.createInstanceCache('),
    (r'\bAnimatableManager\.ControllerRegistrar\b', 'ControllerRegistrar'), (r'\bVec3\b', 'Vec3d'),
    (r'\bComponent\.literal\(', 'new TextComponentString('), (r'\bComponent\.translatable\(', 'new TextComponentTranslation('),
    (r'\bComponent\b', 'ITextComponent'), (r'\bMobType\b', 'EnumCreatureAttribute'), (r'\bDifficulty\b', 'EnumDifficulty'),
    (r'\bThrowableItemProjectile\b', 'EntityThrowable'), (r'\bHitResult\b', 'RayTraceResult'), (r'\bEntityHitResult\b', 'RayTraceResult'),
    (r'\bBlockHitResult\b', 'RayTraceResult'), (r'\bServerLevelAccessor\b', 'World'),
    (r'\bSpawnGroupData\b', 'IEntityLivingData'),
]
CALLS = [
    (r'\blevel\(\)\.isClientSide\b', 'world.isRemote'), (r'\.isClientSide\b', '.isRemote'), (r'\bisClientSide\b', 'world.isRemote'),
    (r'\bgoalSelector\.addGoal\(', 'tasks.addTask('), (r'\btargetSelector\.addGoal\(', 'targetTasks.addTask('),
    (r'\bgoalSelector\.removeGoal\(', 'tasks.removeTask('), (r'\btargetSelector\.removeGoal\(', 'targetTasks.removeTask('),
    (r'\bgoalSelector\b', 'tasks'), (r'\btargetSelector\b', 'targetTasks'),
    (r'(?:\b\w+(?:\(\))?\.)?damageSources\(\)\.', 'ExoDamage.'),
    (r'\(\((?:World|ServerLevel)\) ?([\w.]+(?:\(\))?)\)\.sendParticles\(', r'E.sendParticles(\1, '),
    (r'\b([\w]+(?:\(\))?)\.sendParticles\(', r'E.sendParticles(\1, '),
    (r'\b([\w]+(?:\(\))?)\.getEntitiesOfClass\(', r'E.getEntitiesOfClass(\1, '),
    (r'\b([\w]+(?:\(\))?)\.getNearestPlayer\(', r'E.getNearestPlayer(\1, '),
    (r'\.addFreshEntity\(', '.spawnEntity('), (r'\.addParticle\(', '.spawnParticle('),
    (r'\.putInt\(', '.setInteger('), (r'\.getInt\(', '.getInteger('), (r'\.putBoolean\(', '.setBoolean('),
    (r'\.putFloat\(', '.setFloat('), (r'\.putDouble\(', '.setDouble('), (r'\.putString\(', '.setString('),
    (r'\.putLong\(', '.setLong('), (r'\.putByte\(', '.setByte('), (r'\.putShort\(', '.setShort('), (r'\.putUUID\(', '.setUniqueId('),
    (r'\.hasUUID\(', '.hasUniqueId('), (r'\.getUUID\((\w)', r'.getUniqueId(\1'), (r'\.getCompound\(', '.getCompoundTag('),
    (r'\.getList\(', '.getTagList('), (r'\b(tag|nbt|t|compound|data|ct)\.contains\(', r'\1.hasKey('), (r'\b(tag|nbt|t|compound|ct)\.put\(', r'\1.setTag('),
    (r'\.getItemInHand\(', '.getHeldItem('), (r'\.getMainHandItem\(\)', '.getHeldItemMainhand()'), (r'\.getOffhandItem\(\)', '.getHeldItemOffhand()'),
    (r'\.inflate\(', '.grow('), (r'\.expandTowards\(', '.expand('), (r'\.lengthSqr\(\)', '.lengthSquared()'),
    (r'\.dot\(', '.dotProduct('), (r'\.cross\(', '.crossProduct('), (r'\.yRot\(', '.rotateYaw('), (r'\.xRot\(', '.rotatePitch('),
    (r'\bBlockPos\.betweenClosed\(', 'BlockPos.getAllInBoxMutable('), (r'\.distSqr\(', '.distanceSq('),
    (r'\.getGameTime\(\)', '.getTotalWorldTime()'), (r'\.getDayTime\(\)', '.getWorldTime()'),
    (r'\.getDirectEntity\(\)', '.getImmediateSource()'), (r'\b(source|src|s|damageSource|cause)\.getEntity\(\)', r'\1.getTrueSource()'),
    (r'\.getAbilities\(\)\.instabuild\b', '.capabilities.isCreativeMode'), (r'\.removeBlock\((\w+), false\)', r'.setBlockToAir(\1)'),
    (r'\bMth\.', 'MathHelper.'), (r'\bExofallConfig\.([A-Z_0-9]+)\.get\(\)', r'ExofallConfig.\1'), (r'\.getDescriptionId\(\)', '.getUnlocalizedName()'),
]

HEADER = '''import com.bromax.exofall.port.*;
import com.bromax.exofall.port.ai.*;
import com.bromax.exofall.port.ai.Goal.Flag;
import com.bromax.exofall.port.anim.*;
import com.bromax.exofall.entity.mob.*;
import com.bromax.exofall.entity.mob.pet.*;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.attributes.*;
import net.minecraft.entity.item.*;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.*;
import net.minecraft.util.text.*;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.WorldServer;
import software.bernie.geckolib3.core.manager.AnimationFactory;
import javax.annotation.Nullable;
'''


def convert(text):
    out = java_1122.convert(text)
    i = out.index('import java.util.*;')
    head, body = out[:i], out[i:]
    for pat, rep in TYPES + CALLS:
        body = re.sub(pat, rep, body)
    body = re.sub(r'\bSoundEvents\.([A-Z_0-9]+)', sound, body)
    body = re.sub(r'\bEnumParticleTypes\.([A-Z_0-9]+)', lambda m: 'EnumParticleTypes.' + PARTICLES.get(m.group(1), m.group(1)), body)
    body = re.sub(r'\bMobEffects\.([A-Z_0-9]+)', lambda m: 'MobEffects.' + EFFECTS.get(m.group(1), m.group(1)), body)
    # constructors: (EntityType<...> type, World level) -> (World level)
    body = re.sub(r'\(EntityType<[^()]*?> \w+, World (\w+)\)', r'(World \1)', body)
    body = re.sub(r'\bsuper\(\w+, (level|world|lvl)\)', r'super(\1)', body)
    return head + HEADER + body


if __name__ == '__main__':
    if len(sys.argv) > 3:
        SOUNDS_1122.update(open(sys.argv[3]).read().split())
    src = open(sys.argv[1]).read()
    os.makedirs(os.path.dirname(sys.argv[2]), exist_ok=True)
    open(sys.argv[2], 'w').write(convert(src))
