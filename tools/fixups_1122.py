#!/usr/bin/env python3
"""Second pass over converted entity code (in place): fully qualified 1.20 names, event-bus annotations,
spawn hooks, navigator factories. Usage: fixups_1122.py <file.java>..."""
import re, sys, os
sys.path.insert(0, os.path.dirname(__file__))
import entity_1122

SIMPLE = {
    'Entity': 'Entity', 'LivingEntity': 'EntityLivingBase', 'Mob': 'EntityLiving', 'Player': 'EntityPlayer',
    'ServerPlayer': 'EntityPlayerMP', 'InteractionResult': 'InteractionResult', 'InteractionHand': 'EnumHand',
    'DamageSource': 'DamageSource', 'ResourceLocation': 'ResourceLocation', 'BlockPos': 'BlockPos', 'Level': 'World',
    'ServerLevel': 'World', 'ItemStack': 'ItemStack', 'Item': 'Item', 'CompoundTag': 'NBTTagCompound',
    'EntityDataAccessor': 'DataParameter', 'SoundEvent': 'SoundEvent', 'MobEffect': 'Potion', 'MobEffectInstance': 'PotionEffect',
    'EntitySelector': 'EntitySelectors', 'Vec3': 'Vec3d', 'AABB': 'AxisAlignedBB', 'Direction': 'EnumFacing',
}

NAV = {'GroundPathNavigation': 'PathNavigateGround', 'FlyingPathNavigation': 'PathNavigateFlying',
       'WaterBoundPathNavigation': 'PathNavigateSwimmer', 'WallClimberNavigation': 'PathNavigateClimber',
       'AmphibiousPathNavigation': 'PathNavigateGround', 'PathNavigation': 'PathNavigate',
       'GoalSelector': 'EntityAITasks', 'AttributeInstance': 'IAttributeInstance', 'EntityJoinLevelEvent': 'EntityJoinWorldEvent',
       'LivingChangeTargetEvent': 'LivingSetAttackTargetEvent', 'ServerBossEvent': 'BossInfoServer', 'BossEvent': 'BossInfo'}

RULES = [
    (r'@org\.jetbrains\.annotations\.Nullable', '@Nullable'), (r'@org\.jetbrains\.annotations\.NotNull ?', ''),
    (r'@EventBusSubscriber\([^)]*\)\n', ''),
    (r'\bnet\.minecraftforge\.eventbus\.api\.SubscribeEvent\b', 'net.minecraftforge.fml.common.eventhandler.SubscribeEvent'),
    (r'\bcreateNavigation\(World (\w+)\)', r'createNavigator(World \1)'),
    (r'\bEntitySelector\.NO_CREATIVE_OR_SPECTATOR(::test|\.test)', 'EntitySelectors.CAN_AI_TARGET.apply'),
    (r'\bEntitySelector\.NO_SPECTATORS(::test|\.test)', 'EntitySelectors.NOT_SPECTATING.apply'),
    (r'\bEntitySelector\.', 'EntitySelectors.'),
    # finalizeSpawn(level, difficulty, reason, data, tag) -> finalizeSpawn(difficulty, data)
    (r'finalizeSpawn\(World \w+, DifficultyInstance (\w+), MobSpawnType \w+, (?:@Nullable )?IEntityLivingData (\w+),\s*(?:@Nullable )?NBTTagCompound \w+\)',
     r'finalizeSpawn(DifficultyInstance \1, @Nullable IEntityLivingData \2)'),
    (r'super\.finalizeSpawn\(\w+, (\w+), \w+, (\w+), \w+\)', r'super.finalizeSpawn(\1, \2)'),
    (r'\bnew SimpleContainer\((\d+)\)', r'new InventoryBasic("exofall.pack", false, \1)'), (r'\bSimpleContainer\b', 'InventoryBasic'),
    (r'public boolean canDrownInFluidType\([^)]*\) \{\s*return false;\s*\}', 'public boolean canBreatheUnderwater() {\n        return true;\n    }'),
]

HEADER = '''import java.util.function.*;
import net.minecraft.entity.ai.*;
import net.minecraft.world.BossInfo;
import net.minecraft.world.BossInfoServer;
import net.minecraft.inventory.InventoryBasic;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.entity.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraft.pathfinding.*;
'''


def qualified(m):
    name = m.group(1)
    return SIMPLE.get(name, name)


def fix(s):
    i = s.index('import java.util.*;')
    head, s = s[:i], s[i:]
    s = re.sub(r'\bnet\.minecraft\.(?:world|core|network|resources|util|sounds|nbt|server|tags|commands)\.(?:[a-z]\w*\.)*([A-Z]\w*)', qualified, s)
    for pat, rep in entity_1122.TYPES:
        s = re.sub(pat, rep, s)
    for pat, rep in RULES:
        s = re.sub(pat, rep, s)
    for k, v in NAV.items():
        s = re.sub(r'\b' + k + r'\b', v, s)
    if 'import net.minecraft.pathfinding.*;' not in head:
        head += HEADER
    return head + s


for p in sys.argv[1:]:
    t = open(p).read()
    u = fix(t)
    if u != t:
        open(p, 'w').write(u)
