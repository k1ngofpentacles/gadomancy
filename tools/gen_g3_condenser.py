"""Generates G3-3 data: the Essentia Condenser and the Element of Darkness (recipes, research, models converted from the original Techne
models, blockstate, loot, tags, art, item aspects).

Gadomancy 1.7.10 is LGPL (credit Makeo and the Gadomancy team, never monetise). Original sources: RegisteredRecipes.java:717-768 (the Element
infusion, the arcane recipe, the multiblock page), RegisteredResearches.java:609-633 (the entry), client/models/ModelEssentiaCompressor.java
and ModelPackedCompressorBlock.java (Techne boxes), RenderTileEssentiaCompressor.java:25-60 (the frame is drawn twice).
TC4 -> Thaumaturge: magical log (any meta) -> greatwood or silverwood log, crystal cluster meta 4 (order) -> crystal_ordo, tube meta 6
(directional) -> tube_oneway, void seed (resource 17) -> void_seed, void metal ingot (16) -> ingot_void, salis mundus (14), alumentum (0),
ESSENTIARESERVOIR -> essentia_reservoir, darkness -> tenebrae, eldritch -> alienis, aura -> auram, void -> vacuos, mechanism -> machina.
Run from the module root after gen_g3_logistics.py (imported: its Techne converter is the one shared tool; importing re-runs its idempotent writes).
"""
import sys, os
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *
import gen_g3_logistics as L

# ---------------------------------------------------------------- recipes
WATER_CORE = {'type': 'neoforge:components', 'items': f'{NS}:aura_core', 'components': {f'{NS}:core_type': 'water'}}
arcane_shaped('essentia_condenser', 'essentia_condenser', ['LRL', 'TET', 'LCL'],
              {'L': [it('log_greatwood'), it('log_silverwood')], 'R': it('crystal_ordo'), 'T': it('tube_oneway'),
               'E': {'item': f'{NS}:element_of_darkness'}, 'C': WATER_CORE},
              [('aqua', 190), ('ordo', 150), ('perditio', 120), ('ignis', 100), ('aer', 160), ('terra', 60)], 'essentia_condenser', count=3)
infusion('element_of_darkness', 'essentia_condenser', [('vacuos', 22), ('tenebrae', 18), ('alienis', 20), ('auram', 10)], it('void_seed'),
         [it('alumentum'), it('ingot_void'), it('ingot_void'), it('salis_mundus'), it('alumentum'), it('ingot_void'), it('ingot_void'),
          it('salis_mundus')], 6, 'element_of_darkness')

# ---------------------------------------------------------------- research
# ESSENTIA_COMPRESSOR: (-4, 7), complexity 2, hidden until a water core is held, warp 3; void 12 water 10 entropy 12 magic 6 mechanism 12;
# parents AURA_CORE and ESSENTIARESERVOIR. Stage 0: pages 1-2; stage 1: the Element and condenser recipes, pages 4, 6, 8, 9 and the construct.
entry('essentia_condenser', -4, 7, f'{NS}:essentia_condenser', [f'{NS}:aura_core', f'{T}:essentia_reservoir'],
      [('vacuos', 12), ('aqua', 10), ('perditio', 12), ('praecantatio', 6), ('machina', 12)],
      [f'{NS}:infusion/element_of_darkness', f'{NS}:arcane_workbench/essentia_condenser'], warp=3, meta=['hidden'], complexity=2, stages=2)
path = f'data/{NS}/thaumaturge/research_entry/essentia_condenser.json'
e = r(path)
e['stages'][1]['construct'] = {'x_size': 1, 'y_size': 3, 'z_size': 1, 'cells': [f'{NS}:essentia_condenser'] * 3,
                               'cost': aspects([('aqua', 140), ('terra', 80), ('aer', 150), ('ordo', 20), ('perditio', 140)])}
w(path, e)

# ---------------------------------------------------------------- item aspects (the pack table; the original has none)
add_item_aspects('essentia_condenser', [('aqua', 10), ('vacuos', 8), ('praecantatio', 6), ('machina', 4)])
add_item_aspects('element_of_darkness', [('vacuos', 20), ('tenebrae', 15), ('alienis', 15)])

# ---------------------------------------------------------------- models
# The unformed block: ModelPackedCompressorBlock is one 16 px cube on a 16 px sheet (its faces wrap round the sheet), so a plain cube.
w(f'assets/{NS}/models/block/essentia_condenser.json', {'parent': 'minecraft:block/cube_all', 'render_type': 'minecraft:cutout',
                                                      'textures': {'all': f'{NS}:block/block_packed_compressor'}})
w(f'assets/{NS}/models/item/essentia_condenser.json', {'parent': f'{NS}:block/essentia_condenser'})
B = L.B
# ModelEssentiaCompressor, 128 x 32 sheet.
FRAME = [
    B('Plate1', 64, 0, 0, 0, 0, 16, 2, 16, -8, 22, -8), B('Plate2', 4, 0, 0, 0, 0, 14, 2, 14, -7, 20, -7),
    B('Plate3', 4, 16, 0, 0, 0, 12, 3, 12, -6, 17, -6),
    B('EdgePillar1', 0, 0, 0, 0, 0, 1, 22, 1, -8, 0, -8), B('EdgePillar2', 0, 0, 0, 0, 0, 1, 22, 1, 7, 0, -8),
    B('EdgePillar3', 0, 0, 0, 0, 0, 1, 22, 1, 7, 0, 7), B('EdgePillar4', 0, 0, 0, 0, 0, 1, 22, 1, -8, 0, 7),
    B('InnerLL1', 100, 18, 0, 0, 0, 2, 3, 10, -5, 14, -5), B('InnerLL2', 100, 18, 0, 0, 0, 2, 3, 10, 3, 14, -5),
    B('InnerLSh1', 84, 18, 0, 0, 0, 6, 3, 2, -3, 14, -5), B('InnerLSH2', 84, 18, 0, 0, 0, 6, 3, 2, -3, 14, 3),
    B('InnerUp1', 64, 18, 0, 0, 0, 1, 2, 6, -5, 12, -3), B('InnerUp2', 64, 18, 0, 0, 0, 1, 2, 6, 4, 12, -3),
    B('InnerUp3', 64, 18, 0, 0, 0, 6, 2, 1, -3, 12, 4), B('InnerUp4', 64, 18, 0, 0, 0, 6, 2, 1, -3, 12, -5),
    B('InnerEdgePiece1', 52, 18, 0, 0, 0, 2, 5, 2, 3, 9, -5), B('InnerEdgePiece2', 52, 18, 0, 0, 0, 2, 5, 2, 3, 9, 3),
    B('InnerEdgePiece3', 52, 18, 0, 0, 0, 2, 5, 2, -5, 9, 3), B('InnerEdgePiece4', 52, 18, 0, 0, 0, 2, 5, 2, -5, 9, -5),
    B('InnerPeak1', 124, 18, 0, 0, 0, 1, 5, 1, -5, 4, -5), B('InnerPeak2', 124, 18, 0, 0, 0, 1, 5, 1, -5, 4, 4),
    B('InnerPeak3', 124, 18, 0, 0, 0, 1, 5, 1, 4, 4, -5), B('InnerPeak4', 124, 18, 0, 0, 0, 1, 5, 1, 4, 4, 4),
    B('InnerPillar1', 0, 0, 0, 0, 0, 1, 17, 1, 5, 0, 5), B('InnerPillar2', 0, 0, 0, 0, 0, 1, 17, 1, 5, 0, -6),
    B('InnerPillar3', 0, 0, 0, 0, 0, 1, 17, 1, -6, 0, -6), B('InnerPillar4', 0, 0, 0, 0, 0, 1, 17, 1, -6, 0, 5)]

def frame_model(flin, off):
    """The converter assumes a square sheet: convert at width 128, then stretch v by 128 / 32."""
    elements = L.convert(FRAME, 128, flin, off)
    for el in elements:
        for face in el['faces'].values():
            face['uv'] = [face['uv'][0], round(face['uv'][1] * 4, 4), face['uv'][2], round(face['uv'][3] * 4, 4)]
    model = L.model_json(elements, 'essentia_compressor')
    model['ambientocclusion'] = False
    return model

# RenderTileEssentiaCompressor draws the model twice: through Rx(180) . T(0, -2, 0) (the lower copy, y 0..24 px above the master's floor, z flipped)
# and again unflipped above it (y 24..48 px). A block model cannot reach past 32 px, so the lower copy is the master's model, the upper copy
# the top block's model (its y relative to the top block: py - 8), and the middle block draws nothing (both copies overlap it).
w(f'assets/{NS}/models/block/essentia_condenser_bottom.json', frame_model([[1, 0, 0], [0, -1, 0], [0, 0, -1]], (8, 24, 8)))
w(f'assets/{NS}/models/block/essentia_condenser_top.json', frame_model(L.IDENT, (8, -8, 8)))
w(f'assets/{NS}/models/block/essentia_condenser_middle.json', {'textures': {'particle': f'{NS}:block/essentia_compressor'}, 'elements': []})
w(f'assets/{NS}/blockstates/essentia_condenser.json', {'variants': {
    'part=none': {'model': f'{NS}:block/essentia_condenser'},
    'part=bottom': {'model': f'{NS}:block/essentia_condenser_bottom'},
    'part=middle': {'model': f'{NS}:block/essentia_condenser_middle'},
    'part=top': {'model': f'{NS}:block/essentia_condenser_top'}}})
gen('element_of_darkness')

# ---------------------------------------------------------------- loot, tags, art
drop_self_loot('essentia_condenser')
w('data/minecraft/tags/block/mineable/axe.json', {'replace': False, 'values': [f'{NS}:essentia_condenser']})
copy_from_gad({'textures/models/essentia_compressor.png': 'block/essentia_compressor.png',
               'textures/blocks/block_packed_compressor.png': 'block/block_packed_compressor.png',
               'textures/items/element.png': 'item/element_of_darkness.png'})

# ---------------------------------------------------------------- art: the void orb (the chief's look pass, 2026-11-27)
# The original drew Thaumcraft's textures/misc/vortex.png (tier C: not used). This swirl is our own drawing, by formula: a black
# heart, five violet-to-blue arms wound inward, a pale lilac rim fading out. client/CondenserRenderer turns and scales it.
def vortex_art(n=128):
    px = []
    for y in range(n):
        for x in range(n):
            dx = (x + 0.5) / n * 2 - 1; dy = (y + 0.5) / n * 2 - 1
            d = math.hypot(dx, dy); th = math.atan2(dy, dx)
            if d >= 0.97:
                px.append((0, 0, 0, 0)); continue
            arm = 0.5 + 0.5 * math.sin(5 * th + 7.5 * d)
            fine = 0.5 + 0.5 * math.sin(11 * th - 13 * d + 1.3)
            k = 0.7 * arm + 0.3 * fine                          # 0 = blue trough, 1 = violet crest
            lit = max(0.0, min(1.0, (d - 0.16) / 0.5))          # black heart, colour comes in with the radius
            pale = max(0.0, (d - 0.62) / 0.35) ** 1.5           # lilac wash at the rim
            r = (25 + 175 * k) * lit; g = (20 + 60 * k) * lit; b = (165 + 75 * k) * lit
            r += (228 - r) * pale; g += (212 - g) * pale; b += (255 - b) * pale
            a = 1.0 if d < 0.55 else max(0.0, 1 - (d - 0.55) / 0.42) ** 1.6
            a *= (0.45 + 0.55 * arm) if d > 0.5 else 1.0
            px.append((int(r), int(g), int(b), int(255 * a)))
    return px

write_png(os.path.join(A, 'textures', 'fx', 'vortex.png'), 128, 128, vortex_art())
