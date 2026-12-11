#!/usr/bin/env python3
"""Adapts the Patchouli guide (copied from 1.20.1) to Patchouli 1.0 for 1.12.2, in place. Safe to run twice.

Usage: guide_1122.py <assets/exofall/patchouli_books/guide>
- page and component types lose the "patchouli:" prefix (1.12 names them text, spotlight, entity, crafting...)
- the custom template page type stays "exofall:shellrock"
- functional text that names 1.20-only things is rewritten (TEXT below); lore text is left alone
"""
import json, os, sys, glob

ROOT = sys.argv[1]

# (entry file, old text, new text): facts that differ on 1.12.2
TEXT = [
    ('basics/crustbreaker.json', 'a step past Netherite', 'a step past diamond'),
    ('basics/crustbreaker.json', 'Netherite pick, Netherite, echo shards, a nether star and a blaze rod.',
     'Diamond pick, diamond blocks, eyes of ender, a nether star and a blaze rod.'),
    ('basics/stones.json', '(stonecutter or crafting)', '(crafting)'),
    ('gear/armour.json', 'All of them are around Netherite or better, can\'t burn, take enchantments and trims, and repair',
     'All of them are around diamond or better, take enchantments, and repair'),
    ('gear/armour_ancientstone.json', 'twice Netherite\'s durability', 'over twice diamond\'s durability'),
    ('gear/armour_crystallized_honey.json', 'lasts like Netherite', 'lasts a little longer than diamond'),
    ('gear/armour_mireweave.json', 'Armour like Netherite, toughness 2.5.', 'Armour like diamond, toughness 2.5.'),
    ('gear/armour_reinforced_carapace.json', 'A little tougher than Netherite', 'Tougher than diamond'),
    ('gear/baubles.json', 'Trinkets worn in Curios slots (necklace, body, charm, ring).', 'Trinkets worn in Baubles slots (amulet, body, charm, ring).'),
    ('meteors/woods.json', 'pressure plates and boats.', 'and pressure plates.'),
    ('warrens/loot.json', 'golden apples, netherite scrap, echo shards, enchanted books', 'golden apples, eyes of ender, enchanted books'),
]


def strip(t):
    return t[len('patchouli:'):] if isinstance(t, str) and t.startswith('patchouli:') else t


changed = 0
for f in glob.glob(os.path.join(ROOT, '*', 'entries', '**', '*.json'), recursive=True) + \
        glob.glob(os.path.join(ROOT, '*', 'templates', '*.json')):
    j = json.load(open(f))
    before = json.dumps(j, sort_keys=True)
    for p in j.get('pages', []):
        p['type'] = strip(p['type'])
    for c in j.get('components', []):
        c['type'] = strip(c['type'])
    rel = os.path.relpath(f, os.path.join(ROOT, 'en_us', 'entries'))
    for name, old, new in TEXT:
        if rel == name:
            for p in j.get('pages', []):
                if old in p.get('text', ''):
                    p['text'] = p['text'].replace(old, new)
    if json.dumps(j, sort_keys=True) != before:
        with open(f, 'w') as out:
            json.dump(j, out, indent=2, ensure_ascii=False)
            out.write('\n')
        changed += 1

book = os.path.join(ROOT, 'book.json')
j = json.load(open(book))
j.pop('use_resource_pack', None)   # 1.12 always reads assets
j['creative_tab'] = 'exofall'      # 1.12 matches the tab label
with open(book, 'w') as out:
    json.dump(j, out, indent=2)
    out.write('\n')

left = []
for name, old, new in TEXT:
    p = os.path.join(ROOT, 'en_us', 'entries', name)
    if old in open(p).read():
        left.append(f'{name}: "{old}" not replaced')
print(f'{changed} files changed')
print('\n'.join(left) or 'all text edits applied')
