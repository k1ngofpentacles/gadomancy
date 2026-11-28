"""Generates G4-4 data: the Gate of the Voidwalkers (the node manipulator's second mode): the Redirection Focus (block, item, model, loot, tag, art), its
infusion recipe, the research entry, and the optional Ancient Stones pack (entry and two recipes in a built-in data pack that is off by default).

Gadomancy 1.7.10 is LGPL (credit Makeo and the Gadomancy team, never monetise). Original sources: RegisteredRecipes.java:233-249 (the focus), :465-472
(the Ancient Pedestal: not ported, the host's own pedestal_ancient recipe is shown, user g4 Q8 a), :568-580 (Ancient Stones), RegisteredResearches.java
:203-232 (E_PORTAL_CREATOR) and :470-490 (ANCIENT_STONES), client/renderers/tile/RenderTileManipulationFocus.java (meta 3 = manipulation_focus_3.png).

TC4 -> Thaumaturge (every mapping is also a table in docs/agents/retro/g4-4-notes.md):
  Compound Recharge Focus (stone device 8) -> recharge_pedestal (user, g4 Q9 a); Eldritch Eye (eldritch object 0) -> eldritch_eye; Crystal Cluster
  (blockCrystal 5, entropy) -> crystal_perditio; Void metal ingot (resource 16) -> ingot_void; Arcane stone (cosmetic 6) -> stone_arcane; Arcane brick
  (cosmetic 7) -> stone_arcane_brick; Ancient Stone (cosmetic 11) -> stone_ancient; Ancient Stone Pedestal (cosmetic 15) -> pedestal_ancient.
Aspects: ELDRITCH -> alienis, VOID -> vacuos, MECHANISM -> machina, DARKNESS -> tenebrae, EXCHANGE -> permutatio, TRAVEL -> motus, AURA -> auram,
ENTROPY -> perditio, EARTH -> terra. Research parents: NODE_MANIPULATOR -> node_manipulator, Oculus -> thaumaturge:oculus (the host's eldritch eye entry).
Run from the module root after gen_g4_manipulator.py (the pickaxe tag is read back and extended; the focus model is read back from the randomization focus).
"""
import sys, os
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import genlib
from genlib import *

# ---------------------------------------------------------------- the focus
# Meta 3 is the same tile and model as meta 0 (RenderTileManipulationFocus picks the texture by meta): the randomization focus's elements, the other sheet.
model = r(f'assets/{NS}/models/block/randomization_focus.json')
model['textures'] = {'tex': f'{NS}:block/redirection_focus', 'particle': f'{NS}:block/redirection_focus'}
w(f'assets/{NS}/models/block/redirection_focus.json', model)
block_state_simple('redirection_focus')
w(f'assets/{NS}/models/item/redirection_focus.json', {'parent': f'{NS}:block/redirection_focus'})
drop_self_loot('redirection_focus')
tag = r('data/minecraft/tags/block/mineable/pickaxe.json')
if f'{NS}:redirection_focus' not in tag['values']:
    tag['values'].append(f'{NS}:redirection_focus')
w('data/minecraft/tags/block/mineable/pickaxe.json', tag)
copy_from_gad({'textures/models/manipulation_focus_3.png': 'block/redirection_focus.png'})   # Gadomancy's own art (LGPL), unaltered

# ---------------------------------------------------------------- recipe
# E_PORTAL_CREATOR: centre the compound recharge focus (-> recharge pedestal), instability 7, alienis 22 vacuos 38 machina 30 tenebrae 28 permutatio 38,
# eight components in the original's order: eye, perditio cluster, void ingot, perditio cluster, eye, perditio cluster, void ingot, perditio cluster.
EYE, PERD, VOID = it('eldritch_eye'), it('crystal_perditio'), it('ingot_void')
infusion('redirection_focus', 'e_portal_creator', [('alienis', 22), ('vacuos', 38), ('machina', 30), ('tenebrae', 28), ('permutatio', 38)],
         it('recharge_pedestal'), [EYE, PERD, VOID, PERD, EYE, PERD, VOID, PERD], 7, 'redirection_focus')

# ---------------------------------------------------------------- research
# E_PORTAL_CREATOR: (-10, 0), complexity 2, concealed + special (-> hidden, round, as the manipulator), warp 4; alienis 6 tenebrae 10 iter (-> motus) 8
# auram 10 vacuos 6 machina 4. Parents the manipulator and the Oculus. Pages: 1 | the Ancient Pedestal recipe (the host's), 3, 4, the focus recipe, 6 |
# the multiblock, 8 -> stage 0 = page 1, stage 1 = pages 3 and 4 with both recipes, stage 2 = the construct, pages 6 and 8.
entry('e_portal_creator', -10, 0, f'{NS}:redirection_focus', [f'{NS}:node_manipulator', f'{T}:oculus'],
      [('alienis', 6), ('tenebrae', 10), ('motus', 8), ('auram', 10), ('vacuos', 6), ('machina', 4)],
      [], warp=4, meta=['hidden', 'round'], complexity=2, stages=3)
path = f'data/{NS}/thaumaturge/research_entry/e_portal_creator.json'
e = r(path)
for s in e['stages']:
    s.pop('recipes', None)
e['stages'][1]['recipes'] = [f'{T}:arcane_workbench/pedestal_ancient', f'{NS}:infusion/redirection_focus']
# The pattern as the host book draws it (3 x 3 x 3, layers from the top, then z high to low, then x high to low): the node on top, the focus over the
# manipulator, the ancient stones and pedestals at the corners. The four pedestals the gate reads cannot be drawn: they stand anywhere within 8 blocks
# across and from 5 below to 10 above (the page's text says so).
cells = [''] * 27
cells[4] = f'{T}:node'
for i in (0, 2, 6, 8):
    cells[9 + i] = f'{T}:stone_ancient'
    cells[18 + i] = f'{T}:pedestal_ancient'
cells[13] = f'{NS}:redirection_focus'
cells[22] = f'{NS}:node_manipulator'
e['stages'][2]['construct'] = {'x_size': 3, 'y_size': 3, 'z_size': 3, 'cells': cells, 'cost': aspects([(p, 150) for p in PRIMALS])}
w(path, e)

# ---------------------------------------------------------------- Ancient Stones: a built-in data pack, off by default
# The original's config ancientStoneRecipes (default off) -> a data pack the player turns on (world creation, or /datapack enable; the research entry is a
# datapack registry, so a running world may need a restart to show it). Registered in code by AncientStonesPack (AddPackFindersEvent, PackSource.FEATURE).
PACK = 'src/main/resources/resourcepacks/ancient_stones'
saved_root = genlib.ROOT
genlib.ROOT = PACK
try:
    w('pack.mcmeta', {'pack': {'pack_format': 48, 'description': 'Gadomancy: Ancient Stones (the original\'s ancientStoneRecipes option)'}})
    # TC4: arcane SSS/SES/SSS, S arcane stone (cosmetic 6), E eldritch eye, 4 ancient stones, entropy 16 earth 8.
    arcane_shaped('ancient_stone', 'ancient_stones', ['SSS', 'SES', 'SSS'], {'S': it('stone_arcane'), 'E': it('eldritch_eye')},
                  [('perditio', 16), ('terra', 8)], 'stone_ancient', count=4)
    # TC4: crucible, arcane brick (cosmetic 7), eldritch 8 exchange 8 entropy 12 -> ancient pedestal (cosmetic 15).
    crucible('ancient_pedestal', 'ancient_stones', [('alienis', 8), ('permutatio', 8), ('perditio', 12)], it('stone_arcane_brick'), 'pedestal_ancient')
    # the two helpers name the result in our namespace: the stone and the pedestal are the host's
    for p, item in (('recipe/arcane_workbench/ancient_stone.json', 'stone_ancient'), ('recipe/crucible/ancient_pedestal.json', 'pedestal_ancient')):
        rec = r('data/' + NS + '/' + p)
        rec['result']['id'] = f'{T}:{item}'
        w('data/' + NS + '/' + p, rec)
    # (-12, 1), complexity 3, concealed (-> hidden), parent the Oculus; icons alternate the stone and the pedestal.
    entry('ancient_stones', -12, 1, f'{T}:stone_ancient', [f'{T}:oculus'], [('alienis', 10), ('terra', 8), ('permutatio', 6), ('perditio', 8)],
          [f'{NS}:arcane_workbench/ancient_stone', f'{NS}:crucible/ancient_pedestal'], meta=['hidden'], complexity=3, stages=2)
    p = f'data/{NS}/thaumaturge/research_entry/ancient_stones.json'
    e = r(p)
    e['icons'] = [f'{T}:stone_ancient', f'{T}:pedestal_ancient']
    w(p, e)
finally:
    genlib.ROOT = saved_root
