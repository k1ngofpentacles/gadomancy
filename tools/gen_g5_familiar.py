"""G5-1 and G5-2: the Ethereal Familiar's data. Run from the module root (via gen_all.py).

G5-1: the Curios slot file that admits the familiar to the necklace slot, and its placeholder item model.
The familiar is kept OUT of the `curios:necklace` tag: the host's `thaumaturge:runic_shieldable` tag holds `#curios:necklace`, and the
original familiar could not take runic shielding (user Q5 b). Curios merges every data pack's slot file for one slot (the validators
accumulate in a set, and the set replaces the default `curios:tag` once any file names a validator, so `curios:tag` is listed too);
`gadomancy:familiar` is the predicate `FamiliarEvents.registerValidator` registers.

G5-2: the 20 infusion recipes (the base and the 19 upgrades; recipe type `gadomancy:familiar_infusion`, which reads the aspect from the
crystals and the centre at craft time, so one recipe covers every aspect: the original made a copy per aspect) and the 8 research entries.
Original: reference/src/gadomancy-1.7.10-1.0.7.3/makeo/gadomancy/common/registration/RegisteredRecipes.java:848-1397 (recipes) and
RegisteredResearches.java:251-402 (entries); decisions docs/design/g5-decisions.md (Q1 a, Q3 b, Q4 a, Q11 a).
TC4 -> Thaumaturge: MOTION motus, AURA auram, WEAPON aversio, AIR aer, FIRE ignis, ENERGY potentia, WATER aqua, POISON mortuus, DEATH mortuus,
ELDRITCH alienis, TRAP vinculum, ENTROPY perditio, MAGIC praecantatio, ORDER ordo, TAINT vitium, EARTH terra; WEATHER (tempestas) ->
thaumadditions:ventus with the host fallback aer = ceil(note x 1.5) (the add-on aspect fallback rule, 2026-11-27; the ventus file is the pack
resourcepacks/addon_thaumadditions, added only when Thaumic Additions is loaded). Items: alumentum, nitor_yellow, quicksilver, amber (also the
original's "balanced shard", itemResource 6), salis_mundus, primal_charm, void_seed, amber_block, the vis crystal blocks of aer/ignis/ordo/perditio
(shards 0/1/4/5), primordial_pearl, elemental_sword, void_sword; the rest vanilla. Each wisp essence is one essentia crystal ("wisp" below).
"""
import math, sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

w(f'data/{NS}/curios/slots/necklace.json', {'validators': ['curios:tag', f'{NS}:familiar']})

# G5-2 look (docs/consults/gadomancy-g5-familiar-look.md): the item is the wisp itself, drawn by client/FamiliarItemRenderer (a BEWLR); no
# texture of ours. The display block only places and sizes it (the renderer's own scale is the original's 1.3 x the glow's share of a slot).
def _disp(t, s, r=(0, 0, 0)):
    return {'rotation': list(r), 'translation': list(t), 'scale': [s, s, s]}
w(f'assets/{NS}/models/item/ethereal_familiar.json', {
    'parent': 'minecraft:builtin/entity',
    'gui_light': 'front',
    'textures': {'particle': 'minecraft:item/glowstone_dust'},
    'display': {
        'gui': _disp((0, 0, 0), 1.0),
        'ground': _disp((0, 3, 0), 0.4),
        'fixed': _disp((0, 0, 0), 1.0),
        'head': _disp((0, 13, 7), 1.0),
        'thirdperson_righthand': _disp((0, 3, 1), 0.4),
        'thirdperson_lefthand': _disp((0, 3, 1), 0.4),
        'firstperson_righthand': _disp((-1, 7.5, 2), 0.32),
        'firstperson_lefthand': _disp((-1, 7.5, 2), 0.32),
    }})

# ---------------------------------------------------------------- G5-2: translation tables
TC4 = {'MOTION': 'motus', 'AURA': 'auram', 'WEAPON': 'aversio', 'AIR': 'aer', 'FIRE': 'ignis', 'ENERGY': 'potentia', 'WATER': 'aqua',
       'POISON': 'mortuus', 'DEATH': 'mortuus', 'ELDRITCH': 'alienis', 'TRAP': 'vinculum', 'ENTROPY': 'perditio', 'MAGIC': 'praecantatio',
       'ORDER': 'ordo', 'TAINT': 'vitium', 'EARTH': 'terra'}
VENTUS = 'thaumadditions:ventus'

ITEMS = {
    'alum': it('alumentum'), 'amber': it('amber'), 'bal': it('amber'), 'qs': it('quicksilver'), 'nitor': it('nitor_yellow'),
    'salis': it('salis_mundus'), 'charm': it('primal_charm'), 'voidseed': it('void_seed'), 'ambblock': it('amber_block'),
    'airshard': it('crystal_aer'), 'fireshard': it('crystal_ignis'), 'ordoshard': it('crystal_ordo'), 'entshard': it('crystal_perditio'),
    'primpearl': it('primordial_pearl'), 'esword': it('elemental_sword'), 'voidsword': it('void_sword'),
    'glow': it('minecraft:glowstone_dust'), 'ghast': it('minecraft:ghast_tear'), 'ns': it('minecraft:nether_star'),
    'blaze': it('minecraft:blaze_powder'), 'redstone': it('minecraft:redstone'), 'coal': it('minecraft:coal_block'),
    'magma': it('minecraft:magma_cream'), 'spider': it('minecraft:spider_eye'), 'rotten': it('minecraft:rotten_flesh'),
    'fermented': it('minecraft:fermented_spider_eye'), 'pearl': it('minecraft:ender_pearl'), 'cane': it('minecraft:sugar_cane'),
    'pumpkin': it('minecraft:pumpkin_seeds'), 'wart': it('minecraft:nether_wart'), 'deadbush': it('minecraft:dead_bush'),
    'string': it('minecraft:string'), 'skull': it('minecraft:wither_skeleton_skull'), 'eye': it('minecraft:ender_eye'),
    'gunp': it('minecraft:gunpowder'),
}

# (augment, level, TC4 instability, [(TC4 aspect or 'a', amount)], components; 'W' = a wisp essence slot). Original lines in the comment.
def rep(parts, n): return parts * n
TIERS = [
    ('shock', 1, 3, [('MOTION', 14), ('a', 16), ('AIR', 20)], 'W alum W amber W alum W amber'.split()),                                  # :868-885
    ('shock', 2, 5, [('MOTION', 22), ('a', 28), ('AURA', 20), ('WEAPON', 18), ('AIR', 38)], rep('W alum glow W alum ghast'.split(), 2)),   # :891-912
    ('shock', 3, 8, [('MOTION', 40), ('AURA', 28), ('a', 38), ('WEAPON', 20), ('AIR', 36)], rep('W alum airshard alum qs alum ns alum'.split(), 2)),  # :919-944
    ('fire', 1, 4, [('FIRE', 12), ('a', 14), ('WEAPON', 8)], 'W blaze W blaze W blaze W blaze'.split()),                                # :948-965
    ('fire', 2, 6, [('FIRE', 38), ('a', 24), ('ENERGY', 32), ('WEAPON', 18)], rep('W redstone coal W magma blaze'.split(), 2)),        # :972-993
    ('fire', 3, 9, [('FIRE', 48), ('a', 32), ('ENERGY', 42), ('WEAPON', 32), ('AURA', 30)], rep('W blaze fireshard blaze ns blaze nitor blaze'.split(), 2)),  # :999-1024
    ('poison', 1, 5, [('WATER', 16), ('a', 14), ('POISON', 8), ('ELDRITCH', 4)], 'W spider W rotten W spider W rotten'.split()),    # :1029-1046
    ('poison', 2, 7, [('a', 26), ('POISON', 28), ('ELDRITCH', 12), ('WATER', 22), ('AURA', 8)], rep('W fermented pearl W cane pumpkin'.split(), 2)),  # :1054-1075
    ('poison', 3, 9, [('a', 36), ('POISON', 38), ('ELDRITCH', 22), ('WATER', 48), ('AURA', 36)], rep('W wart rotten wart spider wart ns wart'.split(), 2)),  # :1080-1105
    ('weakness', 1, 6, [('a', 12), ('DEATH', 18), ('AURA', 6), ('ELDRITCH', 18), ('ENTROPY', 8)], 'W deadbush W string W deadbush W string'.split()),  # :1110-1127
    ('weakness', 2, 8, [('a', 30), ('DEATH', 28), ('AURA', 26), ('ELDRITCH', 28), ('ENTROPY', 48), ('TRAP', 14)], rep('W rotten skull rotten'.split(), 2)),  # :1132-1149
    ('weakness', 3, 10, [('a', 46), ('DEATH', 42), ('AURA', 38), ('ELDRITCH', 20), ('ENTROPY', 56), ('TRAP', 32)], rep('W eye entshard entshard W eye ns entshard'.split(), 2)),  # :1155-1180
    ('damage', 1, 6, [('a', 14), ('WEAPON', 10), ('ENERGY', 12), ('FIRE', 16)], rep('W bal W gunp'.split(), 2)),                      # :1185-1202
    ('damage', 2, 10, [('a', 22), ('WEAPON', 28), ('ENERGY', 34), ('FIRE', 30), ('AURA', 14)], rep('W bal charm W voidseed ambblock'.split(), 2)),  # :1209-1230
    ('damage', 3, 10, [('a', 34), ('WEAPON', 38), ('ENERGY', 46), ('FIRE', 58), ('AURA', 38)], rep('W blaze voidsword blaze ns blaze alum blaze'.split(), 2)),  # :1235-1260
    ('range', 1, 6, [('a', 24), ('AURA', 30), ('ELDRITCH', 22), ('WEAPON', 12)], 'W ordoshard W charm W ordoshard W charm'.split()),    # :1264-1281
    ('range', 2, 9, [('a', 42), ('AURA', 36), ('ELDRITCH', 34), ('WEAPON', 28), ('AIR', 40)], rep('W nitor bal qs ns alum bal qs'.split(), 2)),  # :1285-1310
    ('speed', 1, 6, [('a', 30), ('AURA', 28), ('MOTION', 38), ('ELDRITCH', 20), ('AIR', 36)], 'esword bal W bal W bal W bal'.split()),    # :1314-1331
    ('speed', 2, 9, [('a', 46), ('AURA', 38), ('MOTION', 52), ('ELDRITCH', 38), ('AIR', 48), ('WEAPON', 28)], rep('W charm ns salis W charm primpearl salis'.split(), 2)),  # :1337-1362
]
ELEMENTS = ('shock', 'fire', 'poison', 'weakness')
FAMILIAR = f'{NS}:ethereal_familiar'
DISPLAY = 'praecantatio'   # the creative "magic" familiar: the aspect the book and JEI show


def familiar_stack(levels):
    """Display stack JSON of a praecantatio familiar with the given augment levels."""
    comps = {f'{NS}:familiar_aspect': asp(DISPLAY)}
    if levels:
        comps[f'{NS}:familiar_augments'] = dict(levels)
    return {'id': FAMILIAR, 'count': 1, 'components': comps}


def familiar_ingredient(levels):
    comps = {f'{NS}:familiar_aspect': asp(DISPLAY)}
    if levels:
        comps[f'{NS}:familiar_augments'] = dict(levels)
    return {'type': 'neoforge:components', 'items': FAMILIAR, 'components': comps}


def parts_json(parts):
    return ['wisp' if p == 'W' else ITEMS[p] for p in parts]


def recipe(key, research, augment, previous, catalyst, parts, listed, own, tc4_inst, result):
    """One familiar_infusion recipe: `listed` = [(host aspect, TC4 amount)] without the familiar's own aspect (own = its amount)."""
    merged = {}
    for a, n in listed:
        merged[a] = merged.get(a, 0) + n
    obj = {'type': f'{NS}:familiar_infusion', 'catalyst': catalyst, 'components': parts_json(parts), 'wisp': crystal(DISPLAY),
           'aspects': aspects(list(merged.items())), 'own_amount': own, 'display_aspect': asp(DISPLAY),
           'instability': instab(tc4_inst), 'research': gate(research, 1), 'result': result}
    if augment:
        obj['augment'] = augment
        obj['previous_level'] = previous
    w(f'data/{NS}/recipe/infusion/{key}.json', obj)


# Base (RegisteredRecipes.java:1368-1397): centre the amulet of runic shielding (here a Fancy Amulet carrying runic shielding, user Q4 a),
# wisp, salis mundus, nitor, wisp, salis mundus, nitor; the familiar's aspect 10, auram 12, praecantatio 18; instability 4.
recipe('familiar_base', 'ethereal_familiar', None, 0,
       {'type': 'neoforge:components', 'items': f'{T}:amulet_fancy', 'components': {f'{T}:runic_charge': 1}},
       'W salis nitor W salis nitor'.split(), [('auram', 12), ('praecantatio', 18)], 10, 4, familiar_stack({}))

counts = {}
for aug, level, inst, asps, parts in TIERS:
    counts[aug] = counts.get(aug, 0) + 1
    assert counts[aug] == level
    own = [n for a, n in asps if a == 'a']
    assert len(own) == 1
    listed = [(TC4[a], n) for a, n in asps if a != 'a']
    # the centre one level below: damage, range and speed show a lightning familiar under them (they need an element)
    before = {}
    if aug not in ELEMENTS:
        before['shock'] = 1
    if level > 1:
        before[aug] = level - 1
    after = dict(before)
    after[aug] = level
    recipe(f'familiar_{aug}_{level}', f'familiar_{aug}', aug, level - 1, familiar_ingredient(before), parts, listed, own[0], inst,
           familiar_stack(after))

# ---------------------------------------------------------------- G5-2: research (RegisteredResearches.java:251-402)
# Base: (5, 1), complexity 2, concealed + special (-> hidden + spiky), parent runic shielding; magic 8, fire 6, aura 4.
entry('ethereal_familiar', 5, 1, FAMILIAR, [f'{T}:runic_shielding'], [('praecantatio', 8), ('ignis', 6), ('auram', 4)],
      [f'{NS}:infusion/familiar_base'], meta=['hidden', 'spiky'], complexity=2)


def aug_entry(name, col, row, icon, parents, notes, levels):
    entry(f'familiar_{name}', col, row, f'{NS}:textures/misc/fam_{icon}.png', parents, notes,
          [f'{NS}:infusion/familiar_{name}_{i}' for i in range(1, levels + 1)], meta=['hidden'], complexity=2)


BASE = f'{NS}:ethereal_familiar'
# Lightning Impact: original cell (4, -1) held the Alchemy Seals entry here (now gone), so (3, -1) (free, its parent line crosses no icon). Notes: WEATHER 4,
# WEAPON 4, AIR 8. Weather is thaumadditions:ventus note(4) = 2; the main data carries the host fallback aer = ceil(2 x 1.5) = 3 (merged with
# AIR's note 3 = 6), the ventus entry is the pack resourcepacks/addon_thaumadditions (same id, replaces the fallback when the add-on is loaded).
aug_entry('shock', 3, -1, 'lightning', [BASE], [('aer', 4), ('aversio', 4), ('aer', 8)], 3)
shock = r(f'data/{NS}/thaumaturge/research_entry/familiar_shock.json')
shock['note_aspects'] = [
    {'aspect': asp('aversio'), 'amount': note(4)},
    {'aspect': asp('aer'), 'amount': math.ceil(note(4) * 1.5) + note(8)}]
w(f'data/{NS}/thaumaturge/research_entry/familiar_shock.json', shock)
shock['note_aspects'] = [
    {'aspect': VENTUS, 'amount': note(4)},
    {'aspect': asp('aversio'), 'amount': note(4)},
    {'aspect': asp('aer'), 'amount': note(8)}]
w('resourcepacks/addon_thaumadditions/data/gadomancy/thaumaturge/research_entry/familiar_shock.json', shock)
w('resourcepacks/addon_thaumadditions/pack.mcmeta', {'pack': {'pack_format': 48, 'description': 'Gadomancy: Thaumic Additions aspects (the ventus aspect in a research entry)'}})

aug_entry('fire', 6, -1, 'fire', [BASE], [('ignis', 8), ('aversio', 4), ('praecantatio', 4)], 3)
aug_entry('poison', 3, 2, 'poison', [BASE], [('mortuus', 8), ('aversio', 4), ('perditio', 4)], 3)
aug_entry('weakness', 2, 0, 'enervation', [BASE], [('vinculum', 8), ('aversio', 8), ('vitium', 6)], 3)
# Damage and range are visible only once any one of the four elements is researched (IfAnyParentResearchItem): the rule is registered in code,
# familiar/FamiliarResearch (the host data has only "all parents"). Damage's data parents: the base and void metal (VOIDMETAL = base_eldritch).
aug_entry('damage', 8, 2, 'damage', [BASE, f'{T}:base_eldritch'], [('aversio', 8), ('potentia', 8), ('praecantatio', 4)], 3)
aug_entry('range', 6, 4, 'range', [BASE], [('praecantatio', 8), ('alienis', 8), ('ordo', 4)], 2)
aug_entry('speed', 8, 5, 'speed', [f'{NS}:familiar_damage', f'{NS}:familiar_range', f'{T}:primordial_pearl'],
          [('motus', 10), ('praecantatio', 4), ('auram', 4)], 2)

# The original's research icons (Gadomancy's own art, LGPL), unaltered.
copy_from_gad({f'textures/misc/Fam_{n}.png': f'misc/fam_{n.lower()}.png'
               for n in ('Lightning', 'Fire', 'Poison', 'Enervation', 'Damage', 'Range', 'Speed')})
