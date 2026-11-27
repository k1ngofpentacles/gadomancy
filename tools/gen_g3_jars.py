"""Generates G3-1 data: the sticky jar and mirrored jar recipes and research, blockstates, models, loot tables.

Gadomancy 1.7.10 is LGPL (credit Makeo and the Gadomancy team, never monetise). Original sources: RecipeStickyJar.java (sticky recipe),
RegisteredRecipes.java:180-195 (mirrored jar), RegisteredResearches.java:684-715 (both entries), BlockRemoteJar.java:40-54 (drops).
TC4 -> Thaumaturge: blockJar meta 0 -> jar_normal, greatwood log -> log_greatwood, essentia mirror -> mirror_essentia, limus -> aqua (pack table).
The blockstate turns (x, y per face the jar hangs from) must equal JarOrientation.X_DEG / Y_DEG in Java; GadomancyJarTests checks it.
Run from the module root (gen_all.py runs it before gen_lang.py).
"""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

# ---------------------------------------------------------------- recipes
# Sticky jar: arcane, a stickable jar over a slimeball, nothing else; aqua 10 terra 10. The type is ours (components of the jar are kept
# and the mark is added); the JSON is the host's shaped arcane recipe. Stickable (Q1 a): the warded jar, the void jar and our mirrored jar.
STICKYABLE = [{'item': f'{T}:jar_normal'}, {'item': f'{T}:jar_void'}, {'item': f'{NS}:mirrored_jar'}]
w(f'data/{NS}/recipe/arcane_workbench/sticky_jar.json', {
    'type': f'{NS}:arcane_sticky_jar', **arcane_costs([('aqua', 10), ('terra', 10)]), 'research': gate('sticky_jar'),
    'pattern': ['J', 'S'], 'key': {'J': STICKYABLE, 'S': {'item': 'minecraft:slime_ball'}},
    'result': {'count': 1, 'id': f'{T}:jar_normal', 'components': {f'{NS}:sticky': {}}}})

# Mirrored jar: GJG / GMG, greatwood log, warded jar, essentia mirror; aqua 10, terra 10, ordo 10.
arcane_shaped('mirrored_jar', 'mirrored_jar', ['GJG', 'GMG'],
              {'G': it('log_greatwood'), 'J': it('jar_normal'), 'M': it('mirror_essentia')},
              [('aqua', 10), ('terra', 10), ('ordo', 10)], 'mirrored_jar')

# ---------------------------------------------------------------- research
# STICKYJAR: (-5, -5), complexity 2, hidden, limus 8 (-> aqua) terra 8, parent JARLABEL (-> warded_jars), pages text + recipe.
entry('sticky_jar', -5, -5, f'{T}:jar_normal', [f'{T}:warded_jars'], [('aqua', 8), ('terra', 8)],
      [f'{NS}:arcane_workbench/sticky_jar'], meta=['hidden'], complexity=2, stages=2)
# REMOTEJAR: (-4, -3), complexity 3, hidden, aqua 4 machina 8 terra 4 ordo 8, parents JARLABEL and MIRRORESSENTIA, pages .1, recipe, .2.
entry('mirrored_jar', -4, -3, f'{NS}:mirrored_jar', [f'{T}:warded_jars', f'{T}:mirror_essentia'],
      [('aqua', 4), ('machina', 8), ('terra', 4), ('ordo', 8)],
      [f'{NS}:arcane_workbench/mirrored_jar'], meta=['hidden'], complexity=3, stages=2)

# ---------------------------------------------------------------- blockstates: the jar turned onto the face it hangs from
# Vanilla blockstate turns (x about X, then y about Y) of a model whose base is DOWN: x 90 sends DOWN to SOUTH, y 90/180/270 on top sends it
# to WEST/NORTH/EAST; x 180 sends DOWN to UP. Same table as dev.movingcastle.gadomancy.jar.JarOrientation.
TURN = {'down': (0, 0), 'up': (180, 0), 'north': (90, 180), 'south': (90, 0), 'west': (90, 90), 'east': (90, 270)}

def jar_state(name, model):
    variants = {}
    for face, (x, y) in TURN.items():
        v = {'model': model}
        if x:
            v['x'] = x
        if y:
            v['y'] = y
        variants[f'facing={face}'] = v
    w(f'assets/{NS}/blockstates/{name}.json', {'variants': variants})

# The mirrored jar is the host jar standing in the original's pot (ModelJarPot, drawn by RenderTileRemoteJar:41-47 turned 180 degrees about Z:
# world x = 8 - model x, world y = 24 - model y, z = 8 + model z, in pixels). Five boxes, all mirrored (the left/right rectangles swap sides),
# texture models/jar_pot.png (32x64, LGPL, unaltered). Box: (u, v), world from, world to. A composite model keeps the host jar model by
# reference (translucent) beside the pot (cutout). The inner wall faces stand 0.02 px off the glass (the original scaled the pot by 1.002).
POT_FLOOR_Y = 0.03   # the original lifts the pot 0.002 of a block
POT = [((0, 28), (13, 0, 2), (14, 6, 14)),    # shape2
       ((0, 10), (2, 0, 2), (3, 6, 14)),      # shape3
       ((0, 53), (3, 0, 13), (13, 6, 14)),    # shape4
       ((0, 46), (3, 0, 2), (13, 6, 3))]      # shape5
INSET = {(13, 0, 2): ('from', 0, .02), (2, 0, 2): ('to', 0, -.02), (3, 0, 13): ('from', 2, .02), (3, 0, 2): ('to', 2, -.02)}

def pot_uv(u1, v1, u2, v2):
    return [u1 / 2, v1 / 4, u2 / 2, v2 / 4]

def pot_elements():
    out = [{'from': [3, POT_FLOOR_Y, 3], 'to': [13, POT_FLOOR_Y, 13],     # shape1: a 10x0x10 sheet, painted on one rectangle
            'faces': {f: {'uv': pot_uv(20, 0, 30, 10), 'texture': '#pot'} for f in ('up', 'down')}}]
    for (u, v), lo, hi in POT:
        dx, dy, dz = (hi[k] - lo[k] for k in range(3))
        faces = {
            'west': pot_uv(u, v + dz, u + dz, v + dz + dy),                     # the box's first side rectangle (model +x after mirroring)
            'east': pot_uv(u + dz + dx, v + dz, u + dz + dx + dz, v + dz + dy),
            'north': pot_uv(u + dz, v + dz, u + dz + dx, v + dz + dy),
            'south': pot_uv(u + dz + dx + dz, v + dz, u + dz + dx + dz + dx, v + dz + dy),
            'up': pot_uv(u + dz, v, u + dz + dx, v + dz),
            'down': pot_uv(u + dz + dx, v, u + dz + dx + dx, v + dz)}
        el = {'from': list(lo), 'to': list(hi), 'faces': {f: {'uv': uv, 'texture': '#pot'} for f, uv in faces.items()}}
        el['faces']['down']['cullface'] = 'down'
        side, axis, d = INSET[lo]
        el[side][axis] += d
        out.append(el)
    return out

w(f'assets/{NS}/models/block/mirrored_jar.json', {
    'parent': f'{T}:block/jar_normal', 'loader': 'neoforge:composite', 'textures': {'particle': f'{NS}:block/jar_remote_side'},
    'children': {
        'pot': {'ambientocclusion': False, 'render_type': 'minecraft:cutout',
                'textures': {'pot': f'{NS}:block/jar_pot', 'particle': f'{NS}:block/jar_pot'}, 'elements': pot_elements()},
        # the original's own glass side (BlockRemoteJar.java:35: jar_remote_side; LGPL, unaltered) on the host jar's geometry. Its
        # jar_remote_top is NOT copied: the asset audit shows it pixel-identical to Thaumcraft 4's jar_top (All Rights Reserved), so the
        # host's top stays, by reference.
        'jar': {'parent': f'{T}:block/jar_normal', 'textures': {'side': f'{NS}:block/jar_remote_side',
                                                              'particle': f'{NS}:block/jar_remote_side'}}},
    'item_render_order': ['pot', 'jar']})
copy_from_gad({'textures/models/jar_pot.png': 'block/jar_pot.png',
               'textures/blocks/jar_remote_side.png': 'block/jar_remote_side.png'})
jar_state('mirrored_jar', f'{NS}:block/mirrored_jar')
jar_state('sticky_jar_normal', f'{T}:block/jar_normal')
jar_state('sticky_jar_void', f'{T}:block/jar_void')
jar_state('sticky_jar_mirrored', f'{NS}:block/mirrored_jar')

# Item models. The mirrored jar item is drawn like the host's jar items (the host's base model for items drawn by code, by reference):
# client/MirroredJarItemRenderer draws the block, the liquid or the mirror (original ItemRenderRemoteJar). The hidden twins use the block model.
w(f'assets/{NS}/models/item/mirrored_jar.json', {'parent': f'{T}:item/special_block_item_base'})
w(f'assets/{NS}/models/item/sticky_jar_normal.json', {'parent': f'{T}:block/jar_normal'})
w(f'assets/{NS}/models/item/sticky_jar_void.json', {'parent': f'{T}:block/jar_void'})
w(f'assets/{NS}/models/item/sticky_jar_mirrored.json', {'parent': f'{NS}:block/mirrored_jar'})

# ---------------------------------------------------------------- loot tables
# Host: copy the block entity's contents and label onto the dropped jar (TTBlockLootSubProvider.jarLootTable). A sticky twin drops the
# plain jar item with the sticky mark ("Breaking the jar does not remove the adhesive"); the mirrored jars also keep their network id
# (BlockRemoteJar.getDrops). The brace is popped by the host's own playerWillDestroy.
def jar_loot(name, item, sticky, network):
    include = [f'{T}:essentia_contents', f'{T}:aspect_filter'] + ([f'{NS}:network_id'] if network else [])
    functions = [{'function': 'minecraft:copy_components', 'source': 'block_entity', 'include': include}]
    if sticky:
        functions.append({'function': 'minecraft:set_components', 'components': {f'{NS}:sticky': {}}})
    w(f'data/{NS}/loot_table/blocks/{name}.json', {
        'type': 'minecraft:block', 'random_sequence': f'{NS}:blocks/{name}',
        'pools': [{'rolls': 1.0, 'bonus_rolls': 0.0, 'conditions': [{'condition': 'minecraft:survives_explosion'}],
                   'entries': [{'type': 'minecraft:item', 'name': item, 'functions': functions}]}]})

jar_loot('mirrored_jar', f'{NS}:mirrored_jar', False, True)
jar_loot('sticky_jar_normal', f'{T}:jar_normal', True, False)
jar_loot('sticky_jar_void', f'{T}:jar_void', True, False)
jar_loot('sticky_jar_mirrored', f'{NS}:mirrored_jar', True, True)
