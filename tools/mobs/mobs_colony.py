"""Colony meteor ants and the Red Marshal. All share one body plan (ant), varied per caste."""
from mobparts import *  # noqa: F401,F403
import mobparts


def ant(name, pal, seed, k=1.0, head=(6, 5, 5), mand=4, gaster=(7, 6, 7), kind='worker', glow=False, bounds=None):
    """Ant ~1 block at k=1: thorax with two waist nodes, big head with mandibles and elbowed antennae,
    banded gaster, six jointed legs."""
    P = lambda key: f'{name}_{key}'
    mobparts.mobkit.PALETTE.update({P(key): v for key, v in pal.items()})
    for key in pal:
        if key.startswith('glow'):
            mobparts.mobkit.GLOW_KEYS.add(P(key))
    S = lambda v: v * k
    I = lambda v: max(1, int(round(v * k)))
    bones = [dict(name='body', pivot=[0, S(8), 0])]
    cubes = [
        box('body', (0, S(8), S(-0.5)), (I(4), I(4), I(6)), P('body'), 'chitin', decor={'up': stripes_x(P('dark'), 99, I(2))}),
        box('body', (0, S(8), S(3.5)), (I(2), I(3), I(2)), P('body'), 'chitin'),
        box('body', (0, S(8), S(5.5)), (I(2), I(2), I(2)), P('dark'), 'chitin'),
    ]
    for sx in (-1, 1):
        cubes += [box('body', (S(sx * 1.2), S(10.8), S(-2)), (I(1), I(2), I(1)), P('dark'), 'chitin'),
                  box('body', (S(sx * 1.2), S(10.4), S(1.5)), (I(1), I(2), I(1)), P('dark'), 'chitin')]
    # gaster
    bones.append(dict(name='gaster', parent='body', pivot=[0, S(8), S(6.5)]))
    gw, gh, gl = (I(v) for v in gaster)
    gz = S(6.5) + gl / 2
    if kind == 'cask':
        cubes.append(box('gaster', (0, S(8), S(8)), (I(5), I(5), I(3)), P('dark'), 'chitin'))
        bones.append(dict(name='nectar', parent='gaster', pivot=[0, S(8), S(9)]))
        cubes += [box('nectar', (0, S(7), S(9.5) + gl / 2), (gw, gh, gl), P('glow'), 'glow', glow=True,
                      decor={'up': stripes_y(P('body'), I(3), 1), 'east': stripes_x(P('body'), I(3), 1), 'west': stripes_x(P('body'), I(3), 1)}),
                  box('nectar', (0, S(7), S(9.5) + gl / 2), (gw - I(2), gh + I(2), gl - I(2)), P('glow'), 'glow', glow=True)]
        cubes.append(box('gaster', (0, S(8), S(13)), (I(3), I(3), I(6)), P('dark'), 'chitin'))   # empty husk
    else:
        cubes += [box('gaster', (0, S(8), gz), (gw, gh, gl), P('dark'), 'chitin', decor={'up': stripes_y(P('body'), I(2) + 1, 1)}),
                  box('gaster', (0, S(8), S(6.5) + gl + S(0.5)), (I(3), I(3), I(1)), P('body'), 'chitin')]
    if kind == 'burst':
        cubes += [box('gaster', (0, S(8) + gh / 2 + 0.3, gz), (I(2), 1, I(3)), P('glow'), 'glow', glow=True),
                  box('gaster', (gw / 2 + 0.3, S(8), gz), (1, I(3), I(3)), P('glow'), 'glow', glow=True),
                  box('gaster', (-gw / 2 - 0.3, S(8), gz), (1, I(3), I(3)), P('glow'), 'glow', glow=True)]
    if kind == 'runner':   # the scent gland: two bright spots on its tail
        cubes += [box('gaster', (0, S(8) + gh / 2 + 0.3, S(6.5) + gl * 0.7), (I(2), 1, I(2)), P('glow'), 'glow', glow=True),
                  box('gaster', (0, S(8), S(6.5) + gl + S(1.2)), (I(1), I(1), 1), P('glow'), 'glow', glow=True)]
    # head
    hw, hh, hl = (I(v) for v in head)
    bones.append(dict(name='head', parent='body', pivot=[0, S(8.5), S(-3.5)]))
    hz = S(-3.5) - hl / 2
    cubes.append(box('head', (0, S(8.5), hz), (hw, hh, hl), P('head'), 'chitin', decor={'up': stripes_x(P('dark'), 99, hw // 2)}))
    for sx in (-1, 1):
        cubes.append(box('head', (sx * (hw / 2 + 0.2), S(9), hz - S(0.5)), (1, I(2), I(2)), P('eye'), 'facet'))
    front = S(-3.5) - hl
    if kind == 'gate':     # the shield: a broad flat plate across the front of the head
        cubes += [box('head', (0, S(9), front - 1), (hw + I(5), hh + I(4), I(2)), P('plate'), 'metal',
                      decor={'north': both(outline(P('dark')), stripes_x(P('dark'), 99, (hw + I(5)) // 2))}),
                  box('head', (0, S(9) + (hh + I(4)) / 2, front - 1), (I(4), I(2), I(2)), P('plate'), 'metal')]
    if kind == 'mason':    # carries a lump of mortar
        cubes.append(box('head', (0, S(7), front - S(mand) - 1), (I(4), I(4), I(3)), P('mortar'), 'wood'))
    if kind == 'marshal':  # crest and war horns
        top = S(8.5) + hh / 2
        for i, z in enumerate((0.25, 0.5, 0.75)):
            cubes.append(box('head', (0, top + I(1.5 - i * 0.3), S(-3.5) - hl * z), (I(1), I(3 - i * 0.6), I(1)), P('glow'), 'glow', glow=True))
        for sx in (-1, 1):
            cubes += [box('head', (sx * (hw / 2 - 1), top + I(1), hz), (I(2), I(2), I(2)), P('plate'), 'metal'),
                      box('head', (sx * (hw / 2 + 1), top + I(2.6), hz), (I(1), I(3), I(1)), P('plate'), 'metal'),
                      box('body', (sx * S(3), S(10), S(-1)), (I(2), I(2), I(5)), P('plate'), 'metal'),
                      box('body', (sx * S(3.6), S(12), S(-1)), (I(1), I(3), I(1)), P('glow'), 'glow', glow=True)]
    if kind == 'marshal':  # a face: two burning eyes under a heavy brow, a dark mouth plate
        for sx in (-1, 1):
            cubes += [box('head', (sx * (hw / 2 - I(2.2)), S(9.3), front - 0.5), (I(2), I(1.4), 1), P('glow'), 'glow', glow=True),
                      box('head', (sx * (hw / 2 - I(2.2)), S(10.4), front - 0.7), (I(3), I(1), 1), P('plate'), 'metal')]
        cubes += [box('head', (0, S(9), front - 0.5), (I(1), hh, 1), P('plate'), 'metal'),
                  box('head', (0, S(7.2), front - 0.5), (hw - I(4), I(2), 1), P('dark'), 'chitin')]
    long = 1.5 if kind in ('trapjaw', 'marshal') else 1.0
    for side in (1, -1):
        n = f'mandible_{"l" if side > 0 else "r"}'
        mx = side * (hw / 2 - 1)
        ml = I(mand * long)
        bones.append(dict(name=n, parent='head', pivot=[mx, S(7), front], rotation=[0, (-30 if kind == 'trapjaw' else -18) * side, 0]))
        cubes += [box(n, (mx, S(7), front - ml / 2), (I(1.4), I(1), ml), P('jaw'), 'chitin'),
                  box(n, (mx - side * I(1.5), S(7), front - ml + 0.5), (I(2), I(1), I(1)), P('jaw'), 'chitin')]
        chain_x(f'antenna_{"l" if side > 0 else "r"}', 'head', (side * S(2), S(8.5) + hh / 2 - 0.5, front + 0.5), side,
                [(0, 1, [0, 50, 0], P('leg'), None), (I(6 if kind == 'runner' else 4), 1, [0, 0, -50], P('leg'), None),
                 (I(6 if kind == 'runner' else 4), 1, [0, 0, 65], P('glow') if kind == 'runner' else P('body'), None)], bones, cubes)
    t = max(1, I(1))
    long_leg = 1.3 if kind == 'runner' else 1.0
    legs = leg_pairs('leg', 'body', [
        ((S(2), S(6.5), S(z)), [(I(5 * long_leg), t, [0, yaw, -20], P('leg'), 'chitin'), (I(7 * long_leg), 1 if k < 2 else I(0.8), [0, 0, 85], P('leg'), None),
                                (I(4), 1, [0, 0, -20], P('dark'), None)])
        for z, yaw in ((-2, 40), (0, 0), (2, -40))
    ], bones, cubes)
    make(name, bones, cubes, seed, bounds=bounds or (2.2 * k, 1.8 * k, 0.6), glow=glow)

    ants = {f'antenna_{s}1': {'rotation': [0, 0, sin(150, 10, 0 if s == 'l' else 90)]} for s in 'lr'}
    walk = gait(legs, 600 if k < 2 else 380, 16, 12, dict(ants))
    walk['gaster'] = {'rotation': [sin(600, 3), 0, 0]}
    strike = {'head': {'rotation': {'0.0': [0, 0, 0], '0.1': [15, 0, 0], '0.35': [0, 0, 0]}},
              'mandible_l': {'rotation': {'0.0': [0, 0, 0], '0.08': [0, -35, 0], '0.18': [0, 25, 0], '0.35': [0, 0, 0]}},
              'mandible_r': {'rotation': {'0.0': [0, 0, 0], '0.08': [0, 35, 0], '0.18': [0, -25, 0], '0.35': [0, 0, 0]}}}
    anims = {
        'misc.idle': {'loop': True, 'animation_length': 4.0, 'bones': ants},
        'move.walk': {'loop': True, 'animation_length': 0.6, 'bones': walk},
        'attack.strike': {'loop': False, 'animation_length': 0.35, 'bones': strike},
    }
    return legs, ants, anims


def hold(length, bones):
    return {'loop': 'hold_on_last_frame', 'animation_length': length, 'bones': bones}


def once(length, bones):
    return {'loop': False, 'animation_length': length, 'bones': bones}


def jaws(*keys):
    """keys: (time, open degrees) pairs; positive = wide open."""
    return {'mandible_l': {'rotation': {t: [0, -a, 0] for t, a in keys}},
            'mandible_r': {'rotation': {t: [0, a, 0] for t, a in keys}}}


def raise_antennae(length):
    return {f'antenna_{s}1': {'rotation': {'0.0': [0, 0, 0], str(length): [0, 0, -45 * d]}} for s, d in (('l', 1), ('r', -1))}


def scentrunner():
    _, ants, a = ant('scentrunner', {'body': '#c8602a', 'head': '#d87434', 'dark': '#7a3014', 'leg': '#8a4020', 'jaw': '#4a1c0c',
                                     'eye': '#1a0c08', 'glow': '#ffd060'}, 101, k=0.9, head=(5, 4, 4), mand=2, gaster=(5, 4, 6), kind='runner', glow=True)
    a['attack.windup'] = hold(0.6, raise_antennae(0.4) | {'head': {'rotation': {'0.0': [0, 0, 0], '0.4': [-22, 0, 0]}},
                                                          'gaster': {'rotation': {'0.0': [0, 0, 0], '0.5': [28, 0, 0]}}})
    anim('scentrunner', a)


def gatehead():
    legs, ants, a = ant('gatehead', {'body': '#6a2412', 'head': '#84301a', 'dark': '#34100a', 'leg': '#4a1a0e', 'jaw': '#1c0806',
                                     'eye': '#e8a030', 'plate': '#b87a48'}, 102, k=1.35, head=(8, 6, 6), mand=3, gaster=(7, 6, 7), kind='gate')
    a['attack.windup'] = hold(0.6, {'head': {'rotation': {'0.0': [0, 0, 0], '0.5': [16, 0, 0]}},
                                    'body': {'rotation': {'0.0': [0, 0, 0], '0.5': [7, 0, 0]}, 'position': {'0.0': [0, 0, 0], '0.5': [0, -1, 0]}}})
    a['misc.block'] = once(0.35, {'head': {'rotation': {'0.0': [0, 0, 0], '0.07': [-9, 0, 0], '0.35': [0, 0, 0]}}})
    a['misc.stunned'] = {'loop': True, 'animation_length': 2.0, 'bones': {
        'head': {'rotation': [18, sin(360, 14), sin(180, 8)]}, 'body': {'rotation': [0, 0, sin(360, 4)]}}}
    anim('gatehead', a)


def mortar_mason():
    _, ants, a = ant('mortar_mason', {'body': '#9a6a48', 'head': '#a87854', 'dark': '#5a3a28', 'leg': '#6a4630', 'jaw': '#3a2416',
                                      'eye': '#160e0a', 'mortar': '#b4533a'}, 103, k=1.1, head=(6, 5, 5), mand=3, gaster=(8, 7, 8), kind='mason')
    a['attack.build'] = once(0.8, {'head': {'rotation': {'0.0': [0, 0, 0], '0.2': [30, 0, 0], '0.45': [-30, 0, 0], '0.8': [0, 0, 0]}}})
    anim('mortar_mason', a)


def cask_ant():
    legs, ants, a = ant('cask_ant', {'body': '#8a4a20', 'head': '#9a5626', 'dark': '#4a2410', 'leg': '#5a3018', 'jaw': '#2a1408',
                                     'eye': '#120a06', 'glow': '#ffb830'}, 104, k=0.9, head=(5, 4, 4), mand=2, gaster=(10, 10, 10), kind='cask', glow=True,
                        bounds=(2.4, 1.8, 0.6))
    a['misc.cling'] = {'loop': True, 'animation_length': 8.0, 'bones': dict(ants) | {
        'gaster': {'rotation': [sin(45, 4, 0, -8), 0, 0]}, 'nectar': {'scale': [f'1 + math.sin(query.anim_time * 90) * 0.04'] * 3}}}
    anim('cask_ant', a)


def trapjaw():
    legs, ants, a = ant('trapjaw', {'body': '#4a1a10', 'head': '#7a2818', 'dark': '#240c08', 'leg': '#3a140c', 'jaw': '#e0b070',
                                    'eye': '#ff5030', 'glow': '#ff5030'}, 105, k=1.15, head=(7, 4, 7), mand=6, gaster=(6, 5, 7), kind='trapjaw')
    a['attack.windup'] = hold(0.9, jaws(('0.0', 0), ('0.2', 62), ('0.28', 52), ('0.4', 68), ('0.5', 58), ('0.65', 76)) |
                              {'head': {'rotation': {'0.0': [0, 0, 0], '0.7': [-12, 0, 0]}},
                               'body': {'position': {'0.0': [0, 0, 0], '0.7': [0, -1, 1.5]}}})
    a['attack.strike'] = once(0.45, jaws(('0.0', 76), ('0.05', -22), ('0.45', 0)) |
                              {'body': {'position': {'0.0': [0, 0, 1.5], '0.06': [0, 0, -4], '0.45': [0, 0, 0]}}})
    anim('trapjaw', a)


def burstling():
    legs, ants, a = ant('burstling', {'body': '#b04a18', 'head': '#a04014', 'dark': '#6a2408', 'leg': '#6a2a0e', 'jaw': '#2a0e04',
                                      'eye': '#140804', 'glow': '#ffe070'}, 106, k=0.85, head=(5, 4, 4), mand=2, gaster=(8, 8, 8), kind='burst', glow=True)
    swell = {'scale': {'0.0': [1, 1, 1], '0.4': [1.2, 1.2, 1.12], '0.6': [1.15, 1.15, 1.1], '1.0': [1.45, 1.45, 1.25], '1.2': [1.38, 1.38, 1.2], '1.5': [1.75, 1.75, 1.45]}}
    a['attack.windup'] = hold(1.5, {'gaster': swell, 'body': {'rotation': [0, sin(1400, 4), 0]}})
    anim('burstling', a)


def red_marshal():
    legs, ants, a = ant('red_marshal', {'body': '#a81810', 'head': '#c02416', 'dark': '#400a06', 'leg': '#5a100a', 'jaw': '#1e0806',
                                        'eye': '#ffd040', 'plate': '#2c1c1a', 'glow': '#ff9a20'}, 107, k=2.7, head=(8, 6, 7), mand=4,
                        gaster=(8, 7, 9), kind='marshal', glow=True, bounds=(7, 5, 1.5))
    front = [l for l in legs if l[1] == 0]
    a['misc.dormant'] = {'loop': True, 'animation_length': 8.0, 'bones': {
        'body': {'position': [0, sin(45, 0.4, 0, -8), 0]}, 'head': {'rotation': [14, 0, 0]},
        **{n[0]: {'rotation': [0, 0, -22 * s]} for n, i, s in legs},
        **{f'antenna_{x}1': {'rotation': [0, 0, 35 * d]} for x, d in (('l', 1), ('r', -1))}}}
    a['misc.intro'] = hold(5.0, {
        'body': {'position': {'0.0': [0, -8, 0], '1.0': [0, -8, 0], '2.0': [0, 0, 0]}, 'rotation': {'2.0': [0, 0, 0], '2.4': [-14, 0, 0], '3.8': [-14, 0, 0], '4.4': [0, 0, 0]}},
        'head': {'rotation': {'0.0': [14, 0, 0], '1.2': [14, 0, 0], '2.0': [0, 0, 0], '2.4': [-25, 0, 0], '3.8': [-25, 0, 0], '4.4': [0, 0, 0]}},
        **{n[0]: {'rotation': {'0.0': [0, 0, -22 * s], '1.0': [0, 0, -22 * s], '2.0': [0, 0, 0]}} for n, i, s in legs},
        **jaws(('0.0', 0), ('2.2', 0), ('2.5', 55), ('2.8', -15), ('3.1', 55), ('3.4', -15), ('3.7', 55), ('4.4', 0))})
    a['attack.sweep'] = once(1.7, jaws(('0.0', 0), ('0.5', 70), ('0.85', 72), ('1.0', -20), ('1.7', 0)) |
                             {'head': {'rotation': {'0.0': [0, 0, 0], '0.8': [-8, 48, 0], '1.0': [8, -52, 0], '1.2': [8, -50, 0], '1.7': [0, 0, 0]}},
                              'body': {'rotation': {'0.0': [0, 0, 0], '0.8': [0, 16, 0], '1.0': [0, -18, 0], '1.7': [0, 0, 0]}}})
    a['attack.columns'] = once(2.5, {'body': {'rotation': {'0.0': [0, 0, 0], '0.5': [-22, 0, 0], '1.4': [-24, 0, 0], '1.6': [10, 0, 0], '2.5': [0, 0, 0]}},
                                     **{n[0]: {'rotation': {'0.0': [0, 0, 0], '0.5': [0, 25 * s, -50 * s], '1.4': [0, 25 * s, -55 * s], '1.6': [0, 0, 0]}} for n, i, s in front},
                                     **raise_antennae(0.5)})
    a['attack.call'] = once(1.2, {'head': {'rotation': {'0.0': [0, 0, 0], '0.4': [-35, 0, 0], '0.9': [-35, 0, 0], '1.2': [0, 0, 0]}},
                                  **jaws(('0.0', 0), ('0.4', 45), ('0.55', -10), ('0.7', 45), ('1.2', 0))})
    a['attack.burrow'] = once(0.8, {'body': {'rotation': {'0.0': [0, 0, 0], '0.35': [28, 0, 0], '0.8': [35, 0, 0]},
                                             'position': {'0.0': [0, 0, 0], '0.35': [0, -6, 0], '0.8': [0, -40, 0]}}})
    a['attack.erupt'] = once(0.9, {'body': {'rotation': {'0.0': [-35, 0, 0], '0.3': [-30, 0, 0], '0.9': [0, 0, 0]},
                                            'position': {'0.0': [0, -30, 0], '0.2': [0, 12, 0], '0.45': [0, 0, 0]}},
                                   **jaws(('0.0', 60), ('0.25', 60), ('0.45', -15), ('0.9', 0))})
    anim('red_marshal', a)


ALL = [scentrunner, gatehead, mortar_mason, cask_ant, trapjaw, burstling, red_marshal]
