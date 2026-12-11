#!/usr/bin/env python3
"""Converts Exofall's 1.20.1 data (loot tables, recipes, advancements) to 1.12.2 assets.

Usage: data_1122.py <1.20.1 data/exofall dir> <1.12.2 assets/exofall dir>
Item names are checked against tools/registry_1122.txt (from `/exofall dump` in a dev client).
Skipped and approximated files are listed at the end.
"""
import json, os, sys, glob, shutil

SRC, DST = sys.argv[1], sys.argv[2]
HERE = os.path.dirname(os.path.abspath(__file__))
REG = set()
for line in open(os.path.join(HERE, 'registry_1122.txt')):
    kind, name = line.split()[:2]
    if kind in ('item', 'block'):
        REG.add(name)

# 1.20 vanilla items that 1.12 lacks -> (1.12 name, meta). Stand-ins are listed in the port notes.
ITEM_MAP = {
    'minecraft:bone_meal': ('minecraft:dye', 15),
    'minecraft:chain': ('minecraft:iron_bars', 0),
    'minecraft:echo_shard': ('minecraft:ender_eye', 0),
    'minecraft:enchanted_golden_apple': ('minecraft:golden_apple', 1),
    'minecraft:honey_bottle': ('minecraft:sugar', 0),
    'minecraft:honeycomb': ('exofall:warded_honeycomb_block', 0),
    'minecraft:moss_block': ('exofall:warded_moss_block', 0),
    'minecraft:netherite_ingot': ('minecraft:diamond_block', 0),
    'minecraft:netherite_pickaxe': ('minecraft:diamond_pickaxe', 0),
    'minecraft:netherite_scrap': ('minecraft:diamond', 0),
    'minecraft:raw_gold': ('minecraft:gold_ore', 0),
}
DROPPED = ('_boat', '_chest_boat')   # boats aren't ported
OPTIONAL = {'patchouli:guide_book'}   # soft dependency: recipes get a mod_loaded condition
report = {'skipped': [], 'approx': [], 'missing': set()}


class Skip(Exception):
    pass


def item(name):
    """1.20 item id -> (1.12 id, meta); raises Skip for dropped content."""
    if name in ITEM_MAP:
        return ITEM_MAP[name]
    if name.endswith(DROPPED):
        raise Skip(name)
    if name in OPTIONAL:
        return name, 0
    if name not in REG:
        report['missing'].add(name)
        raise Skip(name)
    return name, 0


def strip(ns):
    return ns.split(':', 1)[1] if ns.startswith('minecraft:') else ns


def number(v):
    if isinstance(v, dict):
        t = v.get('type', 'minecraft:uniform')
        if t == 'minecraft:uniform':
            return {'min': v['min'], 'max': v['max']}
        if t == 'minecraft:binomial':
            return {'type': 'binomial', 'n': v['n'], 'p': v['p']}
        if t == 'minecraft:constant':
            return v['value']
        raise ValueError('number ' + t)
    return v


# ---------------------------------------------------------------- loot tables

def loot_condition(c):
    k = strip(c['condition'])
    if k in ('killed_by_player', 'random_chance', 'random_chance_with_looting'):
        out = dict(c)
        out['condition'] = k
        return out
    raise ValueError('loot condition ' + k)


def loot_function(f):
    k = strip(f['function'])
    out = {'function': k}
    if k == 'set_count':
        out['count'] = number(f['count'])
    elif k == 'looting_enchant':
        out['count'] = number(f['count'])
        if 'limit' in f:
            out['limit'] = f['limit']
    elif k == 'enchant_randomly':
        if 'enchantments' in f:
            out['enchantments'] = f['enchantments']
    elif k == 'enchant_with_levels':
        out['levels'] = number(f['levels'])
        if f.get('treasure'):
            out['treasure'] = True
    else:
        raise ValueError('loot function ' + k)
    if 'conditions' in f:
        out['conditions'] = [loot_condition(c) for c in f['conditions']]
    return out


def loot_table(j, where):
    pools = []
    for i, p in enumerate(j.get('pools', [])):
        entries = []
        for e in p['entries']:
            if strip(e['type']) != 'item':
                raise ValueError('entry ' + e['type'])
            try:
                name, meta = item(e['name'])
            except Skip as s:
                report['approx'].append(f'{where}: dropped entry {s}')
                continue
            out = {'type': 'item', 'name': name, 'weight': e.get('weight', 1)}
            # Forge 1.12 wants entry names unique in a pool (notch and plain golden apples share an id)
            if any(x.get('entryName', x['name']) == name for x in entries):
                out['entryName'] = f'{name}#{len(entries)}'
            if 'quality' in e:
                out['quality'] = e['quality']
            fns = [loot_function(f) for f in e.get('functions', [])]
            if meta:
                fns.insert(0, {'function': 'set_data', 'data': meta})
            if fns:
                out['functions'] = fns
            if 'conditions' in e:
                out['conditions'] = [loot_condition(c) for c in e['conditions']]
            if e['name'] in ITEM_MAP:
                report['approx'].append(f'{where}: {e["name"]} -> {name}' + (f':{meta}' if meta else ''))
            entries.append(out)
        if not entries:
            continue
        pool = {'name': f'pool{i}', 'rolls': number(p.get('rolls', 1)), 'entries': entries}
        if p.get('bonus_rolls'):
            pool['bonus_rolls'] = number(p['bonus_rolls'])
        if 'conditions' in p:
            pool['conditions'] = [loot_condition(c) for c in p['conditions']]
        if 'functions' in p:   # 1.12 has no pool functions: push them onto every entry
            for e in entries:
                e.setdefault('functions', []).extend(loot_function(f) for f in p['functions'])
        pools.append(pool)
    return {'pools': pools}


# ---------------------------------------------------------------- recipes

def tag_items(tag):
    ns, path = tag.split(':', 1)
    f = os.path.join(SRC, '..', ns, 'tags', 'items', path + '.json')
    vals = []
    for v in json.load(open(f))['values']:
        if isinstance(v, dict):
            v = v['id']
        vals.extend(tag_items(v[1:]) if v.startswith('#') else [v])
    return vals


def ingredient(i):
    if isinstance(i, list):
        out = []
        for x in i:
            r = ingredient(x)
            out.extend(r if isinstance(r, list) else [r])
        return out
    if 'tag' in i:
        return [ingredient({'item': v}) for v in tag_items(i['tag'])]
    name, meta = item(i['item'])
    out = {'item': name}
    if meta:
        out['data'] = meta
    return out


def result(r):
    name, meta = item(r['item'])
    out = {'item': name}
    if r.get('count', 1) != 1:
        out['count'] = r['count']
    if meta:
        out['data'] = meta
    if 'nbt' in r:
        out['nbt'] = r['nbt']   # 1.12 takes SNBT strings and JSON objects
    return out


def recipe(j, where):
    t = strip(j['type'])
    r = j.get('result', '')
    if (r if isinstance(r, str) else r.get('item', '')).endswith(DROPPED):
        raise Skip('boats are not ported')
    if t == 'crafting_shaped':
        out = {'type': 'minecraft:crafting_shaped', 'pattern': j['pattern'],
               'key': {k: ingredient(v) for k, v in j['key'].items()}, 'result': result(j['result'])}
    elif t == 'crafting_shapeless':
        out = {'type': 'minecraft:crafting_shapeless', 'ingredients': [ingredient(v) for v in j['ingredients']],
               'result': result(j['result'])}
    else:
        raise Skip(t)
    if 'group' in j:
        out['group'] = 'exofall:' + j['group']
    if j['result']['item'].startswith('patchouli:'):
        out['conditions'] = [{'type': 'forge:mod_loaded', 'modid': 'patchouli'}]
    blob = json.dumps(j)
    for k in ITEM_MAP:
        if f'"{k}"' in blob:
            report['approx'].append(f'{where}: {k} -> {ITEM_MAP[k][0]}' + (f':{ITEM_MAP[k][1]}' if ITEM_MAP[k][1] else ''))
    return out


# ---------------------------------------------------------------- advancements

def icon(i):
    name, meta = item(i['item'])
    out = {'item': name}
    if meta:
        out['data'] = meta
    return out


def adv_criteria(j, where):
    """Returns (criteria, alternatives): a 1.20 criterion with an item list becomes one 1.12 criterion per item."""
    crit, alts = {}, {}
    for name, c in j['criteria'].items():
        trig, cond = c['trigger'], c.get('conditions', {})
        if trig == 'minecraft:impossible':
            crit[name] = {'trigger': trig}
        elif 'player' in cond and 'equipment' in cond['player'][0].get('predicate', {}):
            crit[name] = {'trigger': 'minecraft:impossible'}   # worn full set: awarded from code (item.ArmorEvents)
            report['approx'].append(f'{where}/{name}: worn-set check -> awarded from code')
        elif trig == 'minecraft:inventory_changed':
            preds = cond['items']
            if len(preds) != 1:
                raise ValueError(where + ': multi-predicate inventory_changed')
            names = []
            for n in preds[0]['items']:
                if n == 'patchouli:guide_book':   # soft dependency: match the book by its tag, not the item id
                    crit[name] = {'trigger': trig, 'conditions': {'items': [{'nbt': '{"patchouli:book":"exofall:guide"}'}]}}
                    names.append(name)
                    continue
                try:
                    it, meta = item(n)
                except Skip as s:
                    report['approx'].append(f'{where}: dropped {s}')
                    continue
                p = {'item': it}
                if meta:
                    p['data'] = meta
                key = f'{name}_{len(names)}' if len(preds[0]['items']) > 1 else name
                crit[key] = {'trigger': trig, 'conditions': {'items': [p]}}
                names.append(key)
            alts[name] = names
        elif trig == 'minecraft:player_killed_entity':
            ep = cond['entity'][0]
            crit[name] = {'trigger': trig, 'conditions': {'entity': {'type': ep['predicate']['type']}}}
        elif trig == 'minecraft:location':
            ep = cond['player'][0]['predicate']
            if 'equipment' in ep:
                crit[name] = {'trigger': 'minecraft:impossible'}   # awarded from code (item.ArmorEvents)
                report['approx'].append(f'{where}/{name}: worn-set check -> awarded from code')
            else:
                style = ep['location']['structure'].split(':')[1].replace('_meteor', '')
                crit[name] = {'trigger': trig, 'conditions': {'biome': f'exofall:{style}_meteor'}}
        else:
            raise ValueError(where + ': trigger ' + trig)
    return crit, alts


def advancement(j, where):
    d = j['display']
    out = {'display': {'icon': icon(d['icon']), 'title': d['title'], 'description': d['description']}}
    for k in ('frame', 'background', 'show_toast', 'announce_to_chat', 'hidden'):
        if k in d:
            out['display'][k] = d[k]
    if 'parent' in j:
        out['parent'] = j['parent']
    crit, alts = adv_criteria(j, where)
    reqs = j.get('requirements') or [[c] for c in j['criteria']]
    new = []
    for group in reqs:
        g = []
        for c in group:
            g.extend(alts.get(c, [c]))
        if g:
            new.append(g)
    out['criteria'] = crit
    out['requirements'] = new
    if 'rewards' in j:
        out['rewards'] = j['rewards']
    return out


# ---------------------------------------------------------------- main

def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=2)
        f.write('\n')


for sub in ('loot_tables', 'recipes', 'advancements'):
    shutil.rmtree(os.path.join(DST, sub), ignore_errors=True)

n = {'loot': 0, 'recipe': 0, 'adv': 0}
for f in sorted(glob.glob(os.path.join(SRC, 'loot_tables', '*', '*.json'))):
    rel = os.path.relpath(f, os.path.join(SRC, 'loot_tables'))
    if rel.startswith('blocks/'):
        continue   # 1.12 block drops are code (getItemDropped / getDrops)
    write(os.path.join(DST, 'loot_tables', rel), loot_table(json.load(open(f)), rel))
    n['loot'] += 1
for f in sorted(glob.glob(os.path.join(SRC, 'recipes', '*.json'))):
    rel = os.path.relpath(f, os.path.join(SRC, 'recipes'))
    try:
        write(os.path.join(DST, 'recipes', rel), recipe(json.load(open(f)), rel))
        n['recipe'] += 1
    except Skip as s:
        report['skipped'].append(f'recipes/{rel}: {s}')
shutil.rmtree(os.path.join(DST, 'shellrock_recipes'), ignore_errors=True)
for f in sorted(glob.glob(os.path.join(SRC, 'recipes', 'shellrock', '*.json'))):
    j = json.load(open(f))
    rel = os.path.basename(f)
    out = {'pattern': j['pattern'], 'key': {k: ingredient(v) for k, v in j['key'].items()}, 'result': result(j['result'])}
    if 'group' in j:
        out['group'] = j['group']
    blob = json.dumps(j)
    for k in ITEM_MAP:
        if f'"{k}"' in blob:
            report['approx'].append(f'shellrock/{rel}: {k} -> {ITEM_MAP[k][0]}')
    write(os.path.join(DST, 'shellrock_recipes', rel), out)
    n['recipe'] += 1
for f in sorted(glob.glob(os.path.join(SRC, 'advancements', '*.json'))):
    rel = os.path.relpath(f, os.path.join(SRC, 'advancements'))
    write(os.path.join(DST, 'advancements', rel), advancement(json.load(open(f)), rel))
    n['adv'] += 1

print(f"{n['loot']} loot tables, {n['recipe']} recipes, {n['adv']} advancements")
print('missing names:', sorted(report['missing']) or 'none')
print('skipped:'); [print('  ' + s) for s in report['skipped']]
print('approximated:'); [print('  ' + s) for s in sorted(set(report['approx']))]
