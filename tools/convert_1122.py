#!/usr/bin/env python3
"""
Builds Exofall's 1.12.2 assets from the 1.20.1 branch (../exofall-1201), which stays the source of truth.

  python3 tools/convert_1122.py

Writes src/main/resources/assets/exofall/{blockstates,models,lang,recipes,loot_tables,advancements,...}.
Textures, GeckoLib geo/animations and the Patchouli book are copied as they are. Run again after changing
the 1.20.1 assets. The 1.12.2 block properties below must match the Java block classes.
"""
import itertools, json, os, re, shutil, sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
SRC = os.path.join(os.path.dirname(ROOT), 'exofall-1201', 'src', 'main', 'resources')
SA = os.path.join(SRC, 'assets', 'exofall')
SD = os.path.join(SRC, 'data', 'exofall')
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'exofall')

WOODS = ['stiltreed', 'combwood', 'ribwood', 'veilpine', 'capwood']
LEAFY = {'stiltreed', 'veilpine', 'capwood'}
STONE_STAIRS = {'chitinstone_brick': 'chitinstone_bricks', 'polished_chitinstone': 'polished_chitinstone'}


def load(p):
    with open(p) as f:
        return json.load(f)


def dump(rel, obj):
    p = os.path.join(OUT, rel)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, 'w') as f:
        json.dump(obj, f, indent=2)
        f.write('\n')


# ------------------------------------------------------------------ block properties (1.12.2 classes)
FACING4 = ['north', 'south', 'west', 'east']
FACING6 = ['down', 'up', 'north', 'south', 'west', 'east']
PROPS = {}   # block id -> {prop: [values]} for blocks converted from 1.20.1 blockstates


def props_for(bid):
    if bid in PROPS:
        return PROPS[bid]
    if bid.endswith('_sapling'):
        return {'stage': ['0', '1']}
    if bid in ('sapcane', 'umbrella_fern'):
        return {'half': ['lower', 'upper']}
    if bid == 'royal_amber':
        return {'facing': FACING6}
    if bid == 'sigil_socket':
        return {'facing': FACING4}
    if bid.endswith('_stairs'):
        return {'facing': ['north', 'south', 'west', 'east'], 'half': ['top', 'bottom'],
                'shape': ['straight', 'inner_left', 'inner_right', 'outer_left', 'outer_right']}
    if bid.endswith('_pressure_plate'):
        return {'powered': ['false', 'true']}
    if bid in ('chitinstone_pillar',) or bid.endswith(('_log', '_wood')):
        return {'axis': ['x', 'y', 'z']}
    return {}


def parse_key(k):
    if k in ('', 'normal'):
        return {}
    return dict(p.split('=') for p in k.split(','))


def convert_variants(bid, variants):
    """Map 1.20.1 variants onto every combination of the 1.12.2 properties."""
    props = props_for(bid)
    names = sorted(props)
    entries = [(parse_key(k), v) for k, v in variants.items()]
    out = {}
    combos = list(itertools.product(*[props[n] for n in names])) if names else [()]
    for combo in combos:
        state = dict(zip(names, combo))
        best = None
        for cond, v in entries:
            if all(state.get(p) == val for p, val in cond.items() if p in state):
                best = v
                break
        if best is None:
            raise SystemExit(f'{bid}: no 1.20.1 variant for {state}')
        key = ','.join(f'{n}={state[n]}' for n in names) or 'normal'
        out[key] = fix_variant(best)
    return out


def fix_variant(v):
    if isinstance(v, list):
        return [fix_variant(x) for x in v]
    v = dict(v)
    m = v['model']
    if m.endswith('_horizontal'):
        m = m[:-len('_horizontal')]
    v['model'] = m.replace(':block/', ':')   # 1.12.2 blockstates add the block/ folder themselves
    return v


# ------------------------------------------------------------------ models
PARENTS = {
    'minecraft:block/cube_column_horizontal': 'minecraft:block/cube_column',
    'minecraft:block/slab': 'minecraft:block/half_slab',
    'minecraft:block/slab_top': 'minecraft:block/upper_slab',
}


def fix_model(j):
    p = j.get('parent')
    if p in PARENTS:
        j['parent'] = PARENTS[p]
    j.pop('render_type', None)
    return j


# ------------------------------------------------------------------ families from 1.12.2 vanilla templates
def wood_family(w):
    planks = f'exofall:block/{w}_planks'
    door_b, door_t = f'exofall:block/{w}_door_bottom', f'exofall:block/{w}_door_top'
    m = {
        f'{w}_fence_post': {'parent': 'block/fence_post', 'textures': {'texture': planks}},
        f'{w}_fence_side': {'parent': 'block/fence_side', 'textures': {'texture': planks}},
        f'{w}_fence_inventory': {'parent': 'block/fence_inventory', 'textures': {'texture': planks}},
        f'{w}_fence_gate_closed': {'parent': 'block/fence_gate_closed', 'textures': {'texture': planks}},
        f'{w}_fence_gate_open': {'parent': 'block/fence_gate_open', 'textures': {'texture': planks}},
        f'{w}_wall_gate_closed': {'parent': 'block/wall_gate_closed', 'textures': {'texture': planks}},
        f'{w}_wall_gate_open': {'parent': 'block/wall_gate_open', 'textures': {'texture': planks}},
        f'{w}_door_bottom': {'parent': 'block/door_bottom', 'textures': {'bottom': door_b, 'top': door_t}},
        f'{w}_door_bottom_rh': {'parent': 'block/door_bottom_rh', 'textures': {'bottom': door_b, 'top': door_t}},
        f'{w}_door_top': {'parent': 'block/door_top', 'textures': {'bottom': door_b, 'top': door_t}},
        f'{w}_door_top_rh': {'parent': 'block/door_top_rh', 'textures': {'bottom': door_b, 'top': door_t}},
        f'{w}_trapdoor_bottom': {'parent': 'block/trapdoor_bottom', 'textures': {'texture': f'exofall:block/{w}_trapdoor'}},
        f'{w}_trapdoor_top': {'parent': 'block/trapdoor_top', 'textures': {'texture': f'exofall:block/{w}_trapdoor'}},
        f'{w}_trapdoor_open': {'parent': 'block/trapdoor_open', 'textures': {'texture': f'exofall:block/{w}_trapdoor'}},
        f'{w}_button': {'parent': 'block/button', 'textures': {'texture': planks}},
        f'{w}_button_pressed': {'parent': 'block/button_pressed', 'textures': {'texture': planks}},
        f'{w}_button_inventory': {'parent': 'block/button_inventory', 'textures': {'texture': planks}},
    }
    for name, model in m.items():
        dump(f'models/block/{name}.json', model)
    vanilla_state(f'{w}_fence', 'acacia_fence', {'acacia_fence': f'exofall:{w}_fence'})
    vanilla_state(f'{w}_fence_gate', 'acacia_fence_gate', {'acacia_fence_gate': f'exofall:{w}_fence_gate', 'acacia_wall_gate': f'exofall:{w}_wall_gate'})
    vanilla_state(f'{w}_door', 'acacia_door', {'acacia_door': f'exofall:{w}_door'})
    vanilla_state(f'{w}_trapdoor', 'trapdoor', {'wooden_trapdoor': f'exofall:{w}_trapdoor'})
    vanilla_state(f'{w}_button', 'wooden_button', {'wooden_button': f'exofall:{w}_button'})
    dump(f'models/item/{w}_fence.json', {'parent': f'exofall:block/{w}_fence_inventory'})
    dump(f'models/item/{w}_fence_gate.json', {'parent': f'exofall:block/{w}_fence_gate_closed'})
    dump(f'models/item/{w}_trapdoor.json', {'parent': f'exofall:block/{w}_trapdoor_bottom'})
    dump(f'models/item/{w}_button.json', {'parent': f'exofall:block/{w}_button_inventory'})
    dump(f'models/item/{w}_door.json', {'parent': 'item/generated', 'textures': {'layer0': f'exofall:item/{w}_door'}})
    slab(f'{w}_slab', planks, planks, planks, f'exofall:block/{w}_planks')


def slab(bid, bottom, top, side, full_model):
    dump(f'models/block/{bid}.json', {'parent': 'block/half_slab', 'textures': {'bottom': bottom, 'top': top, 'side': side}})
    dump(f'models/block/{bid}_top.json', {'parent': 'block/upper_slab', 'textures': {'bottom': bottom, 'top': top, 'side': side}})
    dump(f'blockstates/{bid}.json', {'variants': {
        'type=bottom': {'model': f'exofall:{bid}'}, 'type=top': {'model': f'exofall:{bid}_top'}, 'type=double': {'model': full_model.replace('block/', '')}}})
    dump(f'models/item/{bid}.json', {'parent': f'exofall:block/{bid}'})


VANILLA = '/tmp/claude-1000/s/657891297656/scratchpad/mc1122/assets/minecraft'


def vanilla_state(bid, template, renames):
    """Copy a 1.12.2 vanilla blockstate, pointing its models at Exofall's (model names are prefix-renamed)."""
    with open(os.path.join(VANILLA, 'blockstates', template + '.json')) as f:
        text = f.read()
    j = json.loads(text)

    def fix(v):
        if isinstance(v, dict):
            v = dict(v)
            if 'model' in v:
                m = v['model']
                for old, new in renames.items():
                    if m.startswith(old):
                        m = new + m[len(old):]
                        break
                else:
                    raise SystemExit(f'{bid}: template model {m} not renamed')
                v['model'] = m
            return {k: fix(x) for k, x in v.items()}
        if isinstance(v, list):
            return [fix(x) for x in v]
        return v

    dump(f'blockstates/{bid}.json', fix(j))


def wall(bid, texture):
    dump(f'models/block/{bid}_post.json', {'parent': 'block/wall_post', 'textures': {'wall': texture}})
    dump(f'models/block/{bid}_side.json', {'parent': 'block/wall_side', 'textures': {'wall': texture}})
    dump(f'models/block/{bid}_inventory.json', {'parent': 'block/wall_inventory', 'textures': {'wall': texture}})
    vanilla_state(bid, 'cobblestone_wall', {'cobblestone_wall': f'exofall:{bid}'})
    dump(f'models/item/{bid}.json', {'parent': f'exofall:block/{bid}_inventory'})


# ------------------------------------------------------------------ warded twins: 1.12.2 stand-ins
WARDED_TEX = {
    'mud': 'minecraft:blocks/soul_sand',
    'packed_mud': 'minecraft:blocks/hardened_clay_stained_brown',
    'mud_bricks': 'minecraft:blocks/brick',
    'honeycomb_block': 'minecraft:blocks/hardened_clay_stained_orange',
    'honey_block': 'minecraft:blocks/glass_orange',
    'sand': 'minecraft:blocks/sand',
    'red_sand': 'minecraft:blocks/red_sand',
    'rooted_dirt': 'minecraft:blocks/coarse_dirt',
    'mossy_stone_bricks': 'minecraft:blocks/stonebrick_mossy',
    'verdant_froglight': 'minecraft:blocks/sea_lantern',
    'ochre_froglight': 'minecraft:blocks/glowstone',
    'pearlescent_froglight': 'minecraft:blocks/sea_lantern',
    'shroomlight': 'minecraft:blocks/glowstone',
    'terracotta': 'minecraft:blocks/hardened_clay',
    'brown_terracotta': 'minecraft:blocks/hardened_clay_stained_brown',
}
WARDED_MODEL = {   # copy an Exofall/vanilla model as is
    'moss_block': 'minecraft:block/grass_normal',
    'chitinstone_bricks': 'exofall:block/chitinstone_bricks',
    'polished_chitinstone': 'exofall:block/polished_chitinstone',
    'veilpine_leaves': 'exofall:block/veilpine_leaves',
}
WARDED_PILLAR = {
    'chitinstone_pillar': ('exofall:block/chitinstone_pillar_top', 'exofall:block/chitinstone_pillar'),
    'bone_block': ('minecraft:blocks/bone_block_top', 'minecraft:blocks/bone_block_side'),
    'veilpine_log': ('exofall:block/veilpine_log_top', 'exofall:block/veilpine_log'),
}


def warded():
    for name, tex in WARDED_TEX.items():
        b = f'warded_{name}'
        dump(f'models/block/{b}.json', {'parent': 'block/cube_all', 'textures': {'all': tex}})
        dump(f'blockstates/{b}.json', {'variants': {'normal': {'model': f'exofall:{b}'}}})
        dump(f'models/item/{b}.json', {'parent': f'exofall:block/{b}'})
    for name, model in WARDED_MODEL.items():
        b = f'warded_{name}'
        dump(f'models/block/{b}.json', {'parent': model})
        dump(f'blockstates/{b}.json', {'variants': {'normal': {'model': f'exofall:{b}'}}})
        dump(f'models/item/{b}.json', {'parent': f'exofall:block/{b}'})
    for name, (end, side) in WARDED_PILLAR.items():
        b = f'warded_{name}'
        dump(f'models/block/{b}.json', {'parent': 'block/cube_column', 'textures': {'end': end, 'side': side}})
        dump(f'blockstates/{b}.json', {'variants': {
            'axis=y': {'model': f'exofall:{b}'}, 'axis=z': {'model': f'exofall:{b}', 'x': 90},
            'axis=x': {'model': f'exofall:{b}', 'x': 90, 'y': 90}}})
        dump(f'models/item/{b}.json', {'parent': f'exofall:block/{b}'})


# ------------------------------------------------------------------ lang
BLOCK_ITEM_KEYS = ('_sigil', '_sigil_fragment')


def lang():
    d = load(os.path.join(SA, 'lang', 'en_us.json'))
    blocks = {fn[:-5] for fn in os.listdir(os.path.join(SA, 'blockstates'))}
    out = {}
    for k, v in d.items():
        parts = k.split('.')
        if parts[0] == 'block' and len(parts) == 3:
            out[f'tile.exofall.{parts[2]}.name'] = v
        elif parts[0] == 'item' and len(parts) == 3:
            if parts[2].endswith('_spawn_egg') or 'chest_boat' in parts[2]:
                continue
            # doors are items with their own name; other block ids are covered by tile.*
            if parts[2] in blocks and not parts[2].endswith('_door'):
                continue
            out[f'item.exofall.{parts[2]}.name'] = v
        elif parts[0] == 'entity' and len(parts) == 3:
            out[f'entity.exofall.{parts[2]}.name'] = v
        elif parts[0] == 'effect' and len(parts) == 3:
            out[f'effect.exofall.{parts[2]}'] = v
        elif k.startswith('death.attack.exofall.'):
            out[k] = v.replace('%1$s', '%1$s').replace('%2$s', '%2$s')
        else:
            out[k] = v
    # wood doors are named after their block; give the door items the block's name
    for kind in ('swamp', 'hive', 'desert', 'rainforest', 'colony'):
        out[f'tile.exofall.sigil_socket_{kind}.name'] = d['block.exofall.sigil_socket']
    for w in WOODS:
        out.setdefault(f'item.exofall.{w}_door.name', d.get(f'block.exofall.{w}_door', w.title() + ' Door'))
    out['death.attack.exofall.thorns'] = '%1$s was pricked to death'
    out['death.attack.exofall.thorns.player'] = '%1$s was pricked to death while escaping %2$s'
    with open(os.path.join(OUT, 'lang', 'en_us.lang'), 'w') as f:
        for k, v in out.items():
            f.write(f'{k}={v}\n')
    for old in ('en_us.json',):
        p = os.path.join(OUT, 'lang', old)
        if os.path.exists(p):
            os.remove(p)
    print('lang', len(out))


# ------------------------------------------------------------------ main
def main():
    lang()
    for sub in ('blockstates', 'models'):
        shutil.rmtree(os.path.join(OUT, sub), ignore_errors=True)
    family = set()
    for w in WOODS:
        wood_family(w)
        family |= {f'{w}_{s}' for s in ('fence', 'fence_gate', 'door', 'trapdoor', 'button', 'slab')}
    for prefix, full in STONE_STAIRS.items():
        slab(f'{prefix}_slab', f'exofall:block/{full}', f'exofall:block/{full}', f'exofall:block/{full}', f'exofall:block/{full}')
        family.add(f'{prefix}_slab')
    wall('chitinstone_brick_wall', 'exofall:block/chitinstone_bricks')
    family.add('chitinstone_brick_wall')
    warded()

    # everything else: 1.20.1 blockstates and models, converted
    for fn in sorted(os.listdir(os.path.join(SA, 'blockstates'))):
        bid = fn[:-5]
        if bid in family or bid.startswith('warded_'):
            continue
        j = load(os.path.join(SA, 'blockstates', fn))
        if 'variants' in j:
            j = {'variants': convert_variants(bid, j['variants'])}
        else:   # multipart (only stairs-free shapes: kept, minus waterlogged)
            j = {'multipart': [p for p in j['multipart']]}
        if bid == 'sigil_socket':   # one 1.12.2 block per kind, same model
            for kind in ('swamp', 'hive', 'desert', 'rainforest', 'colony'):
                dump(f'blockstates/sigil_socket_{kind}.json', j)
                dump(f'models/item/sigil_socket_{kind}.json', {'parent': 'exofall:block/sigil_socket'})
            continue
        dump(f'blockstates/{fn}', j)

    familiar = tuple(f'{f}_' for f in family) + tuple(family)
    for kind in ('block', 'item'):
        d = os.path.join(SA, 'models', kind)
        for root, _, files in os.walk(d):
            for fn in files:
                if not fn.endswith('.json'):
                    continue
                rel = os.path.relpath(os.path.join(root, fn), d)
                name = rel[:-5]
                if name.startswith('warded_') or name.endswith('_horizontal') or name.endswith('_spawn_egg'):
                    continue
                if kind == 'block' and (name in family or name.startswith(familiar)):
                    continue
                if kind == 'item' and name in family:
                    continue
                if 'chest_boat' in name:
                    continue
                out = f'models/{kind}/{rel}'
                if os.path.exists(os.path.join(OUT, out)):
                    continue
                dump(out, fix_model(load(os.path.join(root, fn))))
    print('blockstates', len(os.listdir(os.path.join(OUT, 'blockstates'))))


if __name__ == '__main__':
    main()
