#!/usr/bin/env python3
"""G1-3: the Aura Pylon's effects. Run from the module root (via gen_all.py).

Writes the data map gadomancy:aura_effect (aspect -> effect), the optional lightning tag, the Aura Effects entry and one hidden entry
per bound aspect, and docs/AURA_EFFECTS.md (every effect with its numbers, and ready-made bindings for the unbound ones).

The numbers are the original's, literally: reference/src/gadomancy-1.7.10-1.0.7.3/makeo/gadomancy/common/aura/AuraEffects.java (line
ranges beside each row). Defaults of every type: interval 8 ticks, range 8 blocks (api/AuraEffect.java:20-26).
User decisions (docs/design/g1-design.md, answers 1 and 2): one effect per host aspect; iter, fames, perfodio, pannus, sano, venenum
(and limus, arbor, which collapse onto aqua and herba) stay unbound; tempestas goes to Thaumic Additions' ventus when that mod is there.
"""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

MIN = 60 * 20  # MiscUtils.ticksForMinutes


def potion(effect, amp, interval, add, cap_min, **extra):
    """PotionDistributionEffect(potion, tickInterval, addedDuration, durationCap, amplifier)."""
    d = {'type': f'{NS}:potion', 'interval': interval, 'effect': effect if ':' in effect else f'minecraft:{effect}',
         'amplifier': amp, 'add': add, 'cap': cap_min * MIN}
    d.update(extra)
    return d


# SOUL's ITEMS_SOUL (:51-64): hand, boots, leggings, chestplates, head (1.7.10 "pumpkin" is today's carved pumpkin).
SOUL_GEAR = {
    'hand': ['minecraft:bow', 'minecraft:wooden_sword', 'minecraft:stone_sword', 'minecraft:iron_sword', 'minecraft:stone_axe',
             'minecraft:iron_axe'],
    'feet': ['minecraft:leather_boots', 'minecraft:chainmail_boots', 'minecraft:iron_boots'],
    'legs': ['minecraft:leather_leggings', 'minecraft:chainmail_leggings', 'minecraft:iron_leggings'],
    'chest': ['minecraft:leather_chestplate', 'minecraft:chainmail_chestplate', 'minecraft:iron_chestplate'],
    'head': ['minecraft:jack_o_lantern', 'minecraft:carved_pumpkin'],
}

# host aspect -> (original tag, source lines, effect). Order: the original's registration order.
BOUND = [
    ('aer', 'aer', '65-66', potion('speed', 1, 4, 6, 6)),
    ('aqua', 'aqua', '67-68', potion('water_breathing', 0, 4, 10, 10)),
    ('terra', 'terra', '69-70', potion('resistance', 0, 4, 8, 5)),
    ('ordo', 'ordo', '71-72', potion('regeneration', 0, 4, 6, 3)),
    ('perditio', 'perditio', '73-74', potion('weakness', 0, 4, 8, 3)),
    ('aversio', 'telum', '75-76', potion('strength', 2, 4, 6, 6)),
    ('praemunio', 'tutamen', '77-78', potion('resistance', 1, 4, 6, 6)),
    ('motus', 'motus', '79-80', potion('speed', 2, 4, 6, 2)),
    ('sensus', 'sensus', '85-86', potion('night_vision', 0, 2, 8, 8)),
    ('volatus', 'volatus', '87-88', potion('jump_boost', 0, 2, 5, 4)),
    ('potentia', 'potentia', '89-90', potion('strength', 0, 4, 6, 4)),
    ('tenebrae', 'tenebrae', '91-92', potion('blindness', 0, 4, 6, 1)),
    ('mortuus', 'mortuus', '95-96', potion('wither', 1, 4, 6, 3)),
    ('humanus', 'humanus', '97-98', potion('health_boost', 1, 2, 5, 4)),
    ('instrumentum', 'instrumentum', '99-100', potion('haste', 0, 2, 7, 6)),
    ('vinculum', 'vinculum', '105-106', potion('slowness', 0, 4, 6, 3)),
    ('desiderium', 'lucrum', '107-108', potion(f'{NS}:mining_luck', 1, 4, 6, 5)),
    ('victus', 'victus', '109-124', {'type': f'{NS}:grow_babies', 'chance': 20}),
    ('lux', 'lux', '144-166', {'type': f'{NS}:deny_monster_spawns', 'interval': 4, 'range': 64.0}),
    ('vitium', 'vitium', '183-224', {'type': f'{NS}:taint', 'range': 14.0, 'poison_chance': 20, 'poison_ticks': 20 * 20, 'blocks': 5,
                                    'biome_chance': 12}),
    ('gelum', 'gelum', '225-270', {'type': f'{NS}:freeze', 'interval': 2, 'amplifier': 1, 'add': 5, 'cap': 3 * MIN, 'min_blocks': 10,
                                  'extra_blocks': 10}),
    ('exanimis', 'exanimis', '271-315', {
        'type': f'{NS}:undead', 'interval': 4, 'range': 10.0, 'add': 30, 'cap': 3 * MIN,
        'buffs': [{'effect': 'minecraft:strength', 'amplifier': 1}, {'effect': 'minecraft:speed', 'amplifier': 0},
                  {'effect': 'minecraft:regeneration', 'amplifier': 0}],
        'chance': 60, 'entities': [f'{T}:brainy_zombie'], 'spawn_rules': True}),
    ('auram', 'auram', '316-345', {'type': f'{NS}:wand_charge', 'interval': 1, 'centivis': 4}),
    ('cognitio', 'cognitio', '346-371', {'type': f'{NS}:insight', 'interval': 40, 'chance': 40, 'warp_chance': 20, 'points': 1}),
    ('fabrico', 'fabrico', '372-398', {'type': f'{NS}:golem_buff', 'add': 10, 'cap': 6 * MIN}),
    ('herba', 'herba', '399-414', {'type': f'{NS}:tick_blocks', 'interval': 1, 'blocks': 180, 'tile_ticks': 10}),
    ('ignis', 'ignis', '431-443', {'type': f'{NS}:ignite', 'seconds': 10}),
    ('alienis', 'alienis', '444-487', {'type': f'{NS}:eldritch_ladder', 'interval': 20, 'chance': 4, 'duration': 1 * MIN, 'top': 4,
                                      'min_health': 10.0}),
    ('spiritus', 'spiritus', '488-532', {
        'type': f'{NS}:spawn_mob', 'interval': 4, 'chance': 60, 'entities': ['minecraft:skeleton', 'minecraft:zombie'],
        'non_peaceful': True, 'gear': SOUL_GEAR,
        'effects': [{'effect': 'minecraft:invisibility', 'amplifier': 1, 'duration': 525600 * MIN, 'ambient': True}]}),
    ('praecantatio', 'praecantatio', '533-534', potion(f'{NS}:vis_affinity', 1, 4, 6, 5)),
    ('bestia', 'bestia', '562-594', {'type': f'{NS}:spawn_mob', 'interval': 4, 'chance': 60,
                                    'entities': ['minecraft:sheep', 'minecraft:cow', 'minecraft:chicken', 'minecraft:pig']}),
    ('vitreus', 'vitreus', '595-600', potion(f'{NS}:achromatic', 0, 4, 6, 5, players_only=True)),
]
# tempestas (:167-182): bound through a tag whose only member is optional (no error without Thaumic Additions).
LIGHTNING_TAG = f'{NS}:aura/lightning'
LIGHTNING = {'type': f'{NS}:lightning', 'chance': 10}
VENTUS = 'thaumadditions:ventus'
# original tag -> (host aspect it would collapse onto, lines, effect): in code and data-ready, bound to nothing.
UNBOUND = [
    ('iter', 'motus', '81-82', potion('speed', 0, 2, 10, 15)),
    ('fames', 'desiderium', '83-84', potion('hunger', 0, 4, 6, 2)),
    ('sano', 'victus', '93-94', potion('regeneration', 1, 8, 10, 5)),
    ('perfodio', 'instrumentum', '101-102', potion('haste', 2, 2, 7, 5)),
    ('venenum', 'mortuus', '103-104', potion('poison', 0, 2, 6, 1)),
    ('pannus', 'fabrico', '125-143', {'type': f'{NS}:regrow_wool', 'interval': 10, 'chance': 10}),
    ('arbor', 'herba', '415-430', {'type': f'{NS}:tick_blocks', 'interval': 3, 'blocks': 120, 'tile_ticks': 10}),
    ('limus', 'aqua', '535-561', {'type': f'{NS}:spawn_mob', 'interval': 4, 'chance': 40, 'entities': ['minecraft:slime'],
                                 'non_peaceful': True, 'nbt': {'Size': 0}}),
]

# ---------------------------------------------------------------- data map and tag
values = {asp(a): e for a, _, _, e in BOUND}
values['#' + LIGHTNING_TAG] = LIGHTNING
w(f'data/{NS}/data_maps/{T}/aspect/aura_effect.json', {'values': values})
w(f'data/{NS}/tags/{T}/aspect/aura/lightning.json', {'values': [{'id': VENTUS, 'required': False}]})
# waterLocation's second half (:608-615): Thaumic Tinkerer's infused crop tile, here Thaumaturge Tinker's (by id, optional).
w(f'data/{NS}/tags/block/aura/crop_tiles.json', {'values': [{'id': 'thaumaturgetinker:infused_grain', 'required': False}]})

# ---------------------------------------------------------------- research
# AURA_EFFECTS (RegisteredResearches.java:569-581): (1, 10), complexity 2, concealed + secondary, parent AURA_PYLON,
# aspects AURA 6, MIND 8, MAGIC 4, ORDER 4. The original icon is TC4's r_aspects.png; here the host's auram image by reference.
entry('aura_effects', 1, 10, f'{T}:textures/aspects/auram.png', [f'{NS}:aura_pylon'],
      [('auram', 6), ('cognitio', 8), ('praecantatio', 4), ('ordo', 4)], meta=['hidden', 'round'], complexity=2, stages=1)

# One hidden entry per effect (user, answer 4a), completed by standing in range (aura/AuraResearch); the original showed them as
# pages of AURA_EFFECTS, four per page, sorted by tag (ResearchPageAuraAspects.java:35-49).
# User decision G1-3-Q3 (2026-11-27): the block's place and shape: six columns from (3, 8), sorted by tag.
GRID_COL, GRID_ROW, GRID_WIDTH = 3, 8, 6


def effect_entry(name, aspect_id, index, conditions=None):
    ns, path = aspect_id.split(':')
    obj = {'category': CAT, 'name': f'research.{NS}.{name}.title', 'parents': [f'{NS}:aura_effects'],
           'column': GRID_COL + index % GRID_WIDTH, 'row': GRID_ROW + index // GRID_WIDTH,
           'icons': [f'{ns}:textures/aspects/{path}.png'], 'stages': [{'text': f'research.{NS}.{name}.stage_0'}],
           'note_aspects': [], 'complexity': 1, 'meta': ['hidden', 'round']}
    if conditions:
        obj['neoforge:conditions'] = conditions
    w(f'data/{NS}/thaumaturge/research_entry/{name}.json', obj)


ENTRIES = sorted([(a, f'aura/{a}', asp(a), tag) for a, tag, _, _ in BOUND] + [('ventus', 'aura/thaumadditions/ventus', VENTUS, 'tempestas')])
for i, (_, name, aspect_id, _) in enumerate(ENTRIES):
    effect_entry(name, aspect_id, i, [{'type': 'neoforge:mod_loaded', 'modid': 'thaumadditions'}] if aspect_id == VENTUS else None)
# gen_lang.py reads this list for the titles and the original's effect lines
with open('tools/g1_effect_entries.json', 'w', encoding='utf-8') as f:
    json.dump([{'aspect': a, 'entry': name, 'original': tag} for a, name, _, tag in ENTRIES], f, indent=1)
    f.write('\n')

# ---------------------------------------------------------------- docs/AURA_EFFECTS.md
def describe(e):
    return ', '.join(f'{k} {json.dumps(v)}' for k, v in e.items() if k not in ('type', 'gear', 'effects', 'buffs', 'nbt'))


lines = ['# Aura effects (generated by tools/gen_g1_effects.py: edit the generator, not this file)', '',
         'Which aspect does what at a burning Aura Pylon. The table is the data map `gadomancy:aura_effect` on the aspect registry:',
         '`data/gadomancy/data_maps/thaumaturge/aspect/aura_effect.json` (any mod or datapack may ship the same path; entries merge,',
         'a later entry for an aspect replaces the earlier one, and `"remove": ["thaumaturge:ignis"]` unbinds one). Effect types are the',
         'code registry `gadomancy:aura_effect_type`. Every type takes `interval` (ticks, default 8) and `range` (blocks, default 8).', '',
         '## Bound', '', '| Aspect | Original aspect | Type | Numbers | Source lines |', '|---|---|---|---|---|']
for a, tag, src, e in BOUND:
    lines.append(f'| {a} | {tag} | `{e["type"]}` | {describe(e)} | {src} |')
lines.append(f'| `#{LIGHTNING_TAG}` (holds `{VENTUS}` when Thaumic Additions is installed) | tempestas | `{LIGHTNING["type"]}` | '
             f'{describe(LIGHTNING)} | 167-182 |')
lines += ['', '## Unbound (the original aspect has no host aspect of its own; user decision 1a)', '',
          'Each is ready to bind: put the value under any aspect id in a datapack\'s copy of the data map file.', '']
for tag, host, src, e in UNBOUND:
    lines += [f'### {tag} (source lines {src}; its host counterpart `{host}` already has an effect)', '', '```json',
              json.dumps({'values': {'<namespace>:<aspect>': e}}, indent=2), '```', '']
os.makedirs('docs', exist_ok=True)
with open('docs/AURA_EFFECTS.md', 'w', encoding='utf-8', newline='\n') as f:
    f.write('\n'.join(lines))
print(len(BOUND) + 1, 'bindings,', len(ENTRIES), 'effect entries,', len(UNBOUND), 'unbound')
