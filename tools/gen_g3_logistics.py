"""Generates G3-2 data: the arcane dropper and arcane packager (recipes, research, models converted from the original Techne models,
blockstates, loot, tags, art) and the four package items (models, aspects).

Gadomancy 1.7.10 is LGPL (credit Makeo and the Gadomancy team, never monetise). Original sources: RegisteredRecipes.java:133-150 and
:668-689 (recipes), RegisteredResearches.java:101-113 and :634-654 (entries), client/models/ModelArcaneDropper.java and
ModelArcanePackager.java (Techne boxes), RenderTileArcaneDropper.java:31-45 and RenderTileArcanePackager.java:16-20 (how each model is turned).
TC4 -> Thaumaturge: cosmetic solid 6 (arcane stone) -> stone_arcane, metal device 9 -> alchemical_construct, wooden device 0 -> bellows,
wooden device 6 -> planks_greatwood, warded glass -> warded_glass, blockJar -> jar_normal, arcane worktable -> arcane_workbench,
DISTILESSENTIA -> essentia_smelter (the host entry whose text is TC4's distillation page), pannus -> fabrico, tutamen -> praemunio.
Run from the module root after gen_g1_pylon.py (the pickaxe tag is read back and extended).
"""
import sys, os, math, itertools
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

# ---------------------------------------------------------------- recipes
arcane_shaped('arcane_dropper', 'arcane_dropper', ['SDS', 'BAB', 'SSS'],
              {'S': it('stone_arcane'), 'D': it('minecraft:dropper'), 'B': it('bellows'), 'A': it('alchemical_construct')},
              [('ordo', 14), ('aer', 14), ('terra', 10)], 'arcane_dropper')
AIR_CORE = {'type': 'neoforge:components', 'items': f'{NS}:aura_core', 'components': {f'{NS}:core_type': 'air'}}
arcane_shaped('arcane_packager', 'arcane_packager', ['PSP', 'GCG', 'JTJ'],
              {'P': it('plank_greatwood'), 'S': it('minecraft:piston'), 'G': it('warded_glass'), 'C': AIR_CORE, 'J': it('jar_normal'),
               'T': it('arcane_workbench')},
              [('aer', 100), ('ordo', 60), ('perditio', 50)], 'arcane_packager')

# ---------------------------------------------------------------- research
# ARCANEDROPPER: (-1, -3), complexity 2, concealed (the host's default: shown once its parents are done); ordo 4 aer 6 terra 5 sensus 5 machina 7;
# parents DISTILESSENTIA (essentia_smelter) and BELLOWS.
entry('arcane_dropper', -1, -3, f'{NS}:arcane_dropper', [f'{T}:essentia_smelter', f'{T}:bellows'],
      [('ordo', 4), ('aer', 6), ('terra', 5), ('sensus', 5), ('machina', 7)], [f'{NS}:arcane_workbench/arcane_dropper'], complexity=2, stages=2)
# ARCANE_PACKAGER: (2, 7), complexity 2, hidden until an aer core is held; aer 12 machina 16 vacuos 10 praecantatio 10;
# parents AURA_CORE and WARDEDARCANA.
entry('arcane_packager', 2, 7, f'{NS}:arcane_packager', [f'{NS}:aura_core', f'{T}:warded_arcana'],
      [('aer', 12), ('machina', 16), ('vacuos', 10), ('praecantatio', 10)], [f'{NS}:arcane_workbench/arcane_packager'],
      meta=['hidden'], complexity=2, stages=2)

# ---------------------------------------------------------------- item aspects (pannus -> fabrico, tutamen -> praemunio)
add_item_aspects('arcane_package_essentia', [('fabrico', 4)])
add_item_aspects('arcane_package', [('fabrico', 2), ('bestia', 2), ('praemunio', 1)])

from techne import *


# ModelArcaneDropper (64 x 64 layout): drawn with no flip, y up: block pixels = (8 + x, y - 8, 8 + z).
DROPPER = [
    B('shape1', 44, 0, 0, 0, 0, 2, 14, 8, -1, 10, -4),
    B('shape2', 0, 0, 0, 0, 0, 16, 16, 4, -8, 8, 4),
    B('shape3', 0, 20, 0, 0, 0, 16, 16, 4, -8, 8, -8),
    B('shape4', 34, 22, 0, 0, 0, 7, 2, 8, 1, 10, -4),
    B('shape5', 34, 32, 0, 0, 0, 7, 4, 8, 1, 20, -4),
    B('shape6', 34, 52, 0, 0, 0, 7, 4, 8, -8, 20, -4),
    B('shape7', 0, 40, 0, 0, 0, 7, 2, 8, -8, 10, -4),
    B('shape8', 21, 50, 0, 0, 0, 5, 2, 8, 3, 8, -4),
    B('shape9', 0, 50, 0, 0, 0, 5, 2, 8, -8, 8, -4),
    B('shape10', 0, 61, 0, 0, 0, 6, 2, 1, -3, 8, -4),
    B('shape11', 14, 61, 0, 0, 0, 6, 2, 1, -3, 8, 3)]
# ModelArcanePackager (64 x 64 layout on a 128 px sheet), without the piston (ModelPackagerPiston, the chief's renderer):
# drawn through glRotate(180, x) + translate: block pixels = (8 + x, 24 - y, 8 - z), before the facing turn.
PACKAGER = [
    B('shape1', 0, 0, 0, 0, 0, 16, 3, 16, -8, 21, -8),
    B('shape2', 0, 20, 0, 0, 0, 16, 3, 16, -8, 12, -8),
    B('shape3', 0, 40, 0, 0, 0, 1, 5, 5, 7, 13.5, -2.5),
    B('shape4', 13, 40, -2, 0, 0, 3, 2, 2, 7, 15, -1, 0, 0, math.pi / 4),
    B('shape5', 13, 45, 0.3, 0.12, 0, 1, 1, 2, 6, 16, -1),
    B('shape6', 7, 40, 0, 0, 0, 1, 6, 16, -8, 15, -8),
    B('shape7', 24, 40, 0, 0, 0, 1, 6, 16, 7, 15, -8),
    # shape8 (u = -9: the original's texture wraps round the sheet; block models cannot, so it is cut where it wraps): the first 7 pixels as they
    # are, the 9 that wrap onto the right-hand end of the sheet (u 55..64) for the -z face, and the +z face (u 14..23) apart.
    B('shape8a', 0, 56, 0, 0, 0, 7, 6, 0, -8, 15, 8),
    B('shape8b', 55, 56, 0, 0, 0, 9, 6, 0, -1, 15, 8, keep={(0, 0, -1)}),
    B('shape8c', 5, 56, 0, 0, 0, 9, 6, 0, -1, 15, 8, keep={(0, 0, 1)}),
    B('shape9', 6, 55, 0, 0, 0, 16, 6, 1, -8, 15, -8)]

def model_json(elements, tex):
    return {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'textures': {'tex': f'{NS}:block/{tex}', 'particle': f'{NS}:block/{tex}'},
            'elements': elements}

IDENT = [[1, 0, 0], [0, 1, 0], [0, 0, 1]]
DROPPER_OFF = (8, -8, 8)
w(f'assets/{NS}/models/block/arcane_dropper.json', model_json(convert(DROPPER, 64, IDENT, DROPPER_OFF), 'arcane_dropper'))
# The packager's four window panels. The sheet gives each panel box its picture on ONE of its two big faces and nothing on the other,
# and for three of the four boxes the picture is on the inside face. The original drew the model blended and both sides of a face showed
# (reference shot packager_four_sides: a framed window on every side, the spout's panel on one), so each panel gets its picture on both
# big faces (the copy mirrored, as a face seen from behind is), and the model is translucent for the glass.
def two_sided(elements, index, textured, bare):
    f = dict(elements[index]['faces'][textured])
    f['uv'] = [f['uv'][2], f['uv'][1], f['uv'][0], f['uv'][3]]
    elements[index]['faces'][bare] = f

packager = convert(PACKAGER, 64, [[1, 0, 0], [0, -1, 0], [0, 0, -1]], (8, 24, 8))
names = [b[0] for b in PACKAGER]
two_sided(packager, names.index('shape6'), 'east', 'west')
two_sided(packager, names.index('shape7'), 'west', 'east')
two_sided(packager, names.index('shape9'), 'south', 'north')
packager_model = model_json(packager, 'arcane_packager')
packager_model['render_type'] = 'minecraft:translucent'
w(f'assets/{NS}/models/block/arcane_packager.json', packager_model)
w(f'assets/{NS}/models/item/arcane_dropper.json', {'parent': f'{NS}:block/arcane_dropper'})
w(f'assets/{NS}/models/item/arcane_packager.json', {'parent': f'{NS}:block/arcane_packager'})


# Dropper (RenderTileArcaneDropper:31-45): UP = Rx(180); a side = R(-90 about (offZ, 0, -offX)); then, when flipped (inverted for west and
# east), Ry(90) applied to the model first. DOWN = identity.
OFF = {'down': (0, -1, 0), 'up': (0, 1, 0), 'north': (0, 0, -1), 'south': (0, 0, 1), 'west': (-1, 0, 0), 'east': (1, 0, 0)}
variants = {}
for side, (ox, oy, oz) in OFF.items():
    if side == 'down':
        base = IDENT
    elif side == 'up':
        base = glrot(180, (1, 0, 0))
    else:
        base = glrot(-90, (oz, 0, -ox))
    for flipped in (False, True):
        eff = flipped != (side in ('west', 'east'))
        A = mm(base, glrot(90, (0, 1, 0))) if eff else base
        # A is not always a vanilla (x, y) turn (the original turns about any cube axis), so each state gets its own baked model:
        # block pixels = A * (base block pixels - 8) + 8
        name = f'arcane_dropper_{side}_{"flipped" if flipped else "straight"}'
        off = [sum(A[i][k] * (DROPPER_OFF[k] - 8) for k in range(3)) + 8 for i in range(3)]
        w(f'assets/{NS}/models/block/{name}.json', model_json(convert(DROPPER, 64, A, off), 'arcane_dropper'))
        variants[f'facing={side},flipped={str(flipped).lower()}'] = {'model': f'{NS}:block/{name}'}
w(f'assets/{NS}/blockstates/arcane_dropper.json', {'variants': variants})

# Packager (RenderTileArcanePackager:16-20): the model is drawn through Rx(180) . T . Ry(-90 f + 270) with f the tile's facing (0 north-side,
# 1 west, 2 south, 3 east are the sides the automation face maps to). The base model above is f = 0 with the turn undone, so each side's
# turn is F . Ry(theta_f) . F (F = Rx(180)) relative to the base.
FRONT = {0: 'north', 1: 'west', 2: 'south', 3: 'east'}
F = glrot(180, (1, 0, 0))
variants = {}
for f, side in FRONT.items():
    # Checked 2026-11-27 against the original shot from four sides (tools/reference-harness/scenes/g32_packager_faces.json: the default
    # tile, facing 2, has its spout on the south face): the spout's panel is on the automation face, which is FACING.
    A = mm(F, mm(glrot(-90 * f + 270, (0, 1, 0)), F))
    x, y = blockstate_turn(A)
    for powered in ('true', 'false'):
        variants[f'facing={side},powered={powered}'] = variant(f'{NS}:block/arcane_packager', x, y)
w(f'assets/{NS}/blockstates/arcane_packager.json', {'variants': variants})

# ---------------------------------------------------------------- loot, tags, art
drop_self_loot('arcane_dropper')
drop_self_loot('arcane_packager')
tag = r('data/minecraft/tags/block/mineable/pickaxe.json')
for b in ('arcane_dropper', 'arcane_packager'):
    if f'{NS}:{b}' not in tag['values']:
        tag['values'].append(f'{NS}:{b}')
w('data/minecraft/tags/block/mineable/pickaxe.json', tag)
copy_from_gad({'textures/models/arcane_dropper.png': 'block/arcane_dropper.png',
               'textures/models/arcane_packager.png': 'block/arcane_packager.png',
               'textures/gui/gui_packager.png': 'gui/gui_packager.png'})

# ---------------------------------------------------------------- the packages: the host loot bags by reference (no new art)
# leather and its disguise: the common bag; essentia and its disguise: the uncommon bag
for name, bag in (('arcane_package', 'common'), ('disguised_package', 'common'), ('arcane_package_essentia', 'uncommon'),
                  ('disguised_package_essentia', 'uncommon')):
    w(f'assets/{NS}/models/item/{name}.json', {'parent': f'{T}:item/loot_bag_{bag}'})
