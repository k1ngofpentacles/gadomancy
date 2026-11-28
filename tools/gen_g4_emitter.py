"""Generates G4-1 data: the Enervation Field Emitter (recipe, research entry, baked block models converted from the original Techne model,
blockstate, loot, tag, art).

Gadomancy 1.7.10 is LGPL (credit Makeo and the Gadomancy team, never monetise). Original sources: RegisteredRecipes.java:475-568 (recipe),
RegisteredResearches.java:233-250 and :693-694 (entry, parent STICKYJAR), client/models/ModelBlockProtector.java (13 Techne boxes, 64 x 64 sheet),
client/renderers/tile/RenderTileBlockProtector.java:21-48 (how the model and the small jar are placed and turned).
TC4 -> Thaumaturge: blockJar -> jar_normal, blockTube -> tube, itemResource 1 (nitor) -> nitor_yellow (as G1), blockWoodenDevice 6 -> plank_greatwood,
ARMOR (tutamen) -> praemunio, potion metas 8200 / 8232 (weakness and its longer form) -> minecraft:weakness / minecraft:long_weakness.
Run from the module root (gen_all.py runs it after gen_g3_logistics.py: the pickaxe tag is read back and extended).
"""
import sys, os, math
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *
from techne import *

# ---------------------------------------------------------------- recipe
# WNW / PJP / GRG, ordo 120 terra 120. The original has four recipes (two potion metas, any mix of the two in the corners and the top right);
# one ingredient that accepts either potion in each W slot is the same set of grids.
def potion(name):
    return {'type': 'neoforge:components', 'items': 'minecraft:potion', 'components': {'minecraft:potion_contents': {'potion': f'minecraft:{name}'}}}
WEAKNESS = [potion('weakness'), potion('long_weakness')]
arcane_shaped('enervation_emitter', 'enervation_emitter', ['WNW', 'PJP', 'GRG'],
              {'W': WEAKNESS, 'N': it('nitor_yellow'), 'P': it('tube'), 'J': it('jar_normal'), 'G': it('plank_greatwood'),
               'R': {'item': 'minecraft:redstone'}},
              [('ordo', 120), ('terra', 120)], 'enervation_emitter')

# ---------------------------------------------------------------- research
# BLOCK_PROTECTOR: (-6, -2), complexity 2, concealed (-> hidden, as STICKYJAR); ordo 10, armor (-> praemunio) 8, terra 12, lux 10, auram 8;
# parent STICKYJAR (set after registration, RegisteredResearches.java:693-694); pages text 1, recipe, text 3, text 4.
entry('enervation_emitter', -6, -2, f'{NS}:enervation_emitter', [f'{NS}:sticky_jar'],
      [('ordo', 10), ('praemunio', 8), ('terra', 12), ('lux', 10), ('auram', 8)], [f'{NS}:arcane_workbench/enervation_emitter'],
      meta=['hidden'], complexity=2, stages=2)

# ---------------------------------------------------------------- the Techne model (ModelBlockProtector, 64 x 64)
# Rotations are radians as in the original (0.3490659 = 20 degrees: block models take 22.5, and one axis only, so the prongs' two tilts are
# rounded to the nearest single-axis turn: the printed "rotation rounded" lines).
T20 = 0.3490659
PROTECTOR = [
    B('shape1', 0, 0, 0, 0, 0, 16, 3, 16, -8, 21, -8),
    B('shape2', 0, 20, 0, 0, 0, 4, 1, 1, -2, 20, -8),
    B('shape3', 11, 20, 0, 0, 0, 4, 1, 3, -2, 20, -7, -T20, 0, 0),
    B('shape4', 27, 20, 0, 0, 0, 4, 1, 1, -2, 20, 7),
    B('shape5', 38, 20, 0, 0, -3, 4, 1, 3, -2, 20, 7, T20, 0, 0),
    B('shape6', 0, 25, 0, 0, 0, 1, 1, 4, -8, 20, -2),
    B('shape7', 11, 25, 0, 0, 0, 3, 1, 4, -7, 20, -2, 0, 0, T20),
    B('shape8', 38, 25, -3, 0, 0, 3, 1, 4, 7, 20, -2, 0, 0, -T20),
    B('shape9', 27, 25, 0, 0, 0, 1, 1, 4, 7, 20, -2),
    B('shape10', 0, 31, 0, -7, 0, 2, 8, 2, 3, 22, 3, T20, 0, -T20),
    B('shape11', 10, 31, -2, -7, -2, 2, 8, 2, -3, 22, -3, -T20, 0, T20),
    B('shape12', 20, 31, 0, -7, -2, 2, 8, 2, 3, 22, -3, -T20, 0, -T20),
    B('shape13', 30, 31, -2, -7, 0, 2, 8, 2, -3, 22, 3, T20, 0, T20)]

# RenderTileBlockProtector:34-40: glTranslate(0.5, 1.5, 0.5), glRotate(180, x): block pixels = (8 + x, 24 - y, 8 - z), before the facing turn.
FLIP_X = [[1, 0, 0], [0, -1, 0], [0, 0, -1]]
base_elements = convert(PROTECTOR, 64, FLIP_X, (8, 24, 8))

# The small jar inside (RenderTileBlockProtector:21-33, 41-47): the host's jar drawn at scale 0.4 about the block corner, lowered 0.155 of a block:
# a point p of the jar's own block (pixels) lands at 0.4 * (p + 12) + (0, -2.48, 0). Its two boxes are the host jar model's (ArcanaEx, CC0) with the
# host's side, top and bottom textures by reference; each face keeps the picture the host jar gives the same face (the host's automatic uv of the
# full-size box), so the miniature shows the whole glass, not a corner of it.
def jar_point(p):
    return [round(0.4 * (p[0] + 12), 4), round(0.4 * (p[1] + 12) - 2.48, 4), round(0.4 * (p[2] + 12), 4)]

def auto_uv(f, t, face):
    return {'up': [f[0], f[2], t[0], t[2]], 'down': [f[0], 16 - t[2], t[0], 16 - f[2]],
            'north': [16 - t[0], 16 - t[1], 16 - f[0], 16 - f[1]], 'south': [f[0], 16 - t[1], t[0], 16 - f[1]],
            'west': [f[2], 16 - t[1], t[2], 16 - f[1]], 'east': [16 - t[2], 16 - t[1], 16 - f[2], 16 - f[1]]}[face]

def jar_box(f, t, up, down):
    faces = {}
    for face in ('up', 'down', 'north', 'south', 'west', 'east'):
        tex = {'up': up, 'down': down}.get(face, '#side')
        faces[face] = {'uv': [round(c, 4) for c in auto_uv(f, t, face)], 'texture': tex}
    return {'from': jar_point(f), 'to': jar_point(t), 'faces': faces}

JAR = [jar_box([3, 0, 3], [13, 12, 13], '#top', '#bottom'),    # the body
       jar_box([5, 12, 5], [11, 14, 11], '#top', '#top')]      # the neck

def model(texture):
    return {'parent': 'minecraft:block/block', 'loader': 'neoforge:composite', 'textures': {'particle': f'{NS}:block/{texture}'},
            'children': {
                'base': {'ambientocclusion': False, 'render_type': 'minecraft:cutout',
                         'textures': {'tex': f'{NS}:block/{texture}', 'particle': f'{NS}:block/{texture}'}, 'elements': base_elements},
                'jar': {'ambientocclusion': False, 'render_type': 'minecraft:translucent',
                        'textures': {'side': f'{T}:block/jar_side', 'top': f'{T}:block/jar_top', 'bottom': f'{T}:block/jar_bottom',
                                     'particle': f'{T}:block/jar_side'}, 'elements': JAR}},
            'item_render_order': ['base', 'jar']}

w(f'assets/{NS}/models/block/enervation_emitter_off.json', model('enervation_emitter_off'))
w(f'assets/{NS}/models/block/enervation_emitter_on.json', model('enervation_emitter_on'))
w(f'assets/{NS}/models/item/enervation_emitter.json', {'parent': f'{NS}:block/enervation_emitter_off'})

# ---------------------------------------------------------------- blockstate
# RenderTileBlockProtector:17-19: glRotate(90 * facing, y) about the block centre, facing 0 = our NORTH (the side toward the placer, as the packager:
# facing 1 = west, 2 = south, 3 = east). A blockstate y turns clockwise, GL's turn is counter-clockwise: y = -90 * facing.
TURN = {'north': 0, 'west': 270, 'south': 180, 'east': 90}
variants = {}
for face, y in TURN.items():
    for powered in ('false', 'true'):
        v = {'model': f'{NS}:block/enervation_emitter_{"on" if powered == "true" else "off"}'}
        if y:
            v['y'] = y
        variants[f'facing={face},powered={powered}'] = v
w(f'assets/{NS}/blockstates/enervation_emitter.json', {'variants': variants})

# ---------------------------------------------------------------- loot, tag, art
drop_self_loot('enervation_emitter')
tag = r('data/minecraft/tags/block/mineable/pickaxe.json')
if f'{NS}:enervation_emitter' not in tag['values']:
    tag['values'].append(f'{NS}:enervation_emitter')
w('data/minecraft/tags/block/mineable/pickaxe.json', tag)
# Gadomancy's own art (LGPL), unaltered.
copy_from_gad({'textures/models/block_protector_off.png': 'block/enervation_emitter_off.png',
               'textures/models/block_protector_on.png': 'block/enervation_emitter_on.png'})
