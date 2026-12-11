#!/usr/bin/env python3
"""
First-pass 1.20.1 -> 1.12.2 Java rewrite for Exofall sources (mechanical renames only; the result is then
fixed by hand). Usage: java_1122.py <src.java> <dst.java>
"""
import re, sys

RULES = [
    # types
    (r'\bBlockState\b', 'IBlockState'),
    (r'\bRandomSource\b', 'Random'),
    (r'\bServerLevel\b', 'World'), (r'\bWorldGenLevel\b', 'World'), (r'\bLevelAccessor\b', 'World'),
    (r'\bLevelReader\b', 'World'), (r'\bBlockGetter\b', 'IBlockAccess'), (r'\bLevel\b', 'World'),
    (r'\bDirection\.Axis\b', 'EnumFacing.Axis'), (r'\bDirection\b', 'EnumFacing'),
    (r'\bCompoundTag\b', 'NBTTagCompound'), (r'\bListTag\b', 'NBTTagList'),
    (r'\bMth\b', 'MathHelper'), (r'\bAABB\b', 'AxisAlignedBB'), (r'\bVec3\b', 'Vec3d'),
    (r'\bChunkPos\b', 'ChunkPos'),
    (r'\bRotatedPillarBlock\b', 'BlockRotatedPillar'), (r'\bLeavesBlock\b', 'BlockLeaves'),
    # block states
    (r'\.defaultBlockState\(\)', '.getDefaultState()'),
    (r'\.setValue\(', '.withProperty('),
    (r'\.is\((ModBlocks\.[A-Z_]+\.get\(\))\)', r'.getBlock() == \1'),
    (r'\.is\(Blocks\.([A-Z_]+)\)', r'.getBlock() == Blocks.\1'),
    # positions
    (r'\.above\(\)', '.up()'), (r'\.below\(\)', '.down()'),
    (r'\.above\(', '.up('), (r'\.below\(', '.down('),
    (r'\.relative\(', '.offset('),
    (r'\.offset\((-?[\w\s\.\+\-\*\(\)]+?),\s*(-?[\w\s\.\+\-\*\(\)]+?),\s*(-?[\w\s\.\+\-\*\(\)]+?)\)', r'.add(\1, \2, \3)'),
    (r'\.getStepX\(\)', '.getFrontOffsetX()'), (r'\.getStepZ\(\)', '.getFrontOffsetZ()'), (r'\.getStepY\(\)', '.getFrontOffsetY()'),
    (r'\.getClockWise\(\)', '.rotateY()'), (r'\.getCounterClockWise\(\)', '.rotateYCCW()'),
    (r'\.toYRot\(\)', '.getHorizontalAngle()'), (r'\.immutable\(\)', '.toImmutable()'),
    (r'\bnew BlockPos\.MutableBlockPos\(\)', 'new BlockPos.MutableBlockPos()'),
    (r'\.setBlock\((\w+), ([^;]+), (\d+)\)', r'.setBlockState(\1, \2, \3)'),
    (r'\.setBlockAndUpdate\(', '.setBlockState('),
    (r'\bMathHelper\.positiveModulo\(', 'Math.floorMod('),
    (r'\bMathHelper\.clamp\(', 'MathHelper.clamp('),
    (r'\bMathHelper\.floor\(', 'MathHelper.floor('),
    (r'\bnet\.minecraft\.util\.Mth\b', 'net.minecraft.util.math.MathHelper'),
]

PALETTE = ['MUD', 'PACKED_MUD', 'MUD_BRICKS', 'HONEYCOMB_BLOCK', 'HONEY_BLOCK', 'MOSS_BLOCK', 'ROOTED_DIRT', 'SHROOMLIGHT',
           'OCHRE_FROGLIGHT', 'VERDANT_FROGLIGHT', 'PEARLESCENT_FROGLIGHT', 'TUFF', 'COBBLED_DEEPSLATE', 'CALCITE', 'LANTERN',
           'COARSE_DIRT', 'PODZOL', 'SMOOTH_SANDSTONE', 'RED_SAND', 'TERRACOTTA', 'BROWN_TERRACOTTA', 'RED_TERRACOTTA',
           'MOSSY_STONE_BRICKS']
VANILLA = {'COBWEB': 'WEB', 'LILY_PAD': 'WATERLILY', 'GRASS_BLOCK': 'GRASS', 'BARREL': 'CHEST', 'BEE_NEST': 'HAY_BLOCK',
           'OAK_LOG': 'LOG', 'OAK_PLANKS': 'PLANKS', 'OAK_LEAVES': 'LEAVES'}

HEADER = '''import com.bromax.exofall.registry.*;
import com.bromax.exofall.block.*;
import com.bromax.exofall.world.*;
import net.minecraft.block.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import java.util.*;
'''


def convert(text):
    pkg = re.search(r'^package [^;]+;', text, re.M).group(0)
    rest = text[text.index(pkg) + len(pkg):]
    own = '\n'.join(re.findall(r'^import (?:static )?com\.bromax\.[^;]+;', rest, re.M))
    body = re.sub(r'^import [^;]+;\n', '', rest, flags=re.M)
    for name in PALETTE:
        body = re.sub(r'\bBlocks\.' + name + r'\.defaultBlockState\(\)', 'Palette.' + name, body)
        body = re.sub(r'\bBlocks\.' + name + r'\b', 'Palette.' + name + '_BLOCK', body)
    for old, new in VANILLA.items():
        body = re.sub(r'\bBlocks\.' + old + r'\b', 'Blocks.' + new, body)
    for pat, rep in RULES:
        body = re.sub(pat, rep, body)
    body = records(body)
    return pkg + '\n\n' + HEADER + own + '\n' + body


def split_params(s):
    out, depth, cur = [], 0, ''
    for ch in s:
        if ch in '<(':
            depth += 1
        elif ch in '>)':
            depth -= 1
        if ch == ',' and depth == 0:
            out.append(cur.strip())
            cur = ''
        else:
            cur += ch
    if cur.strip():
        out.append(cur.strip())
    return out


def records(body):
    """record Name(T a, U b) [implements X] { ... }  ->  a final class with fields, constructor and accessors."""
    pat = re.compile(r'(?P<mods>(?:public |private |protected |static |final )*)record (?P<name>\w+)\((?P<params>[^)]*)\)(?P<impl>\s*implements [\w.<>, ]+)?\s*\{')
    while True:
        m = pat.search(body)
        if not m:
            return body
        params = [p for p in split_params(m.group('params'))]
        fields = []
        for p in params:
            p = re.sub(r'@\w+(\.\w+)*\s*', '', p).strip()
            t, n = p.rsplit(' ', 1)
            fields.append((t, n))
        name = m.group('name')
        mods = m.group('mods')
        if 'static' not in mods and body[:m.start()].count('{') > body[:m.start()].count('}'):
            mods = mods + 'static '
        head = f"{mods}final class {name}{m.group('impl') or ''} {{\n"
        head += ''.join(f'        final {t} {n};\n' for t, n in fields)
        head += f"        public {name}({', '.join(f'{t} {n}' for t, n in fields)}) {{\n"
        head += ''.join(f'            this.{n} = {n};\n' for t, n in fields)
        head += '        }\n'
        head += ''.join(f'        public {t} {n}() {{ return {n}; }}\n' for t, n in fields)
        body = body[:m.start()] + head + body[m.end():]


if __name__ == '__main__':
    src, dst = sys.argv[1], sys.argv[2]
    with open(src) as f:
        out = convert(f.read())
    import os
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    with open(dst, 'w') as f:
        f.write(out)
