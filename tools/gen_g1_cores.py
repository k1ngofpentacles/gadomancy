"""Generates G1-1 data: the Aura Core (infusion for the blank core, six crucible washes, the shapeless undo recipes, research
entries Aura Core and Core Cleaning, item models, art, item aspects). Moved here from Concilium's gen_phase6c_data.py (0.17.1).
Run from the module root after gen_all.py has written the category; gen_lang.py after it.

Gadomancy 1.7.10 is LGPL (credit Makeo and the Gadomancy team, never monetise). Art is copied from the extracted reference
folder (reference/src/gadomancy-1.7.10-1.0.7.3, never committed except the textures listed in CREDITS.md).
TC4 -> Thaumaturge: aura -> auram, magic -> praecantatio, eldritch -> alienis, void -> vacuos, water -> aqua, heal -> victus,
balanced shard -> tag c:balanced_shards, thaumium ingot -> ingot_thaumium, primal charm -> primal_charm. Instability 6 / 2.5.
Original sources: RegisteredRecipes.java:584-601 (washes, undo), :785-840 (the seven attunement displays), RegisteredResearches.java:501-547.
"""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

TYPES = {'air': 'aer', 'fire': 'ignis', 'water': 'aqua', 'earth': 'terra', 'order': 'ordo', 'entropy': 'perditio'}
# AuraCoreType.isUnused() (ItemAuraCore.java:119-125): EARTH and ENTROPY. Their shapeless "undo" recipes give back a blank core.
UNUSED = ['earth', 'entropy']
# Host crystal cluster blocks (items thaumaturge:crystal_<primal>).
CLUSTER = {t: f'{T}:crystal_{p}' for t, p in TYPES.items()}

# ---------------------------------------------------------------- recipes
# RegisteredRecipes.recipeAuraCore: catalyst primal charm; 4 balanced shards and 8 thaumium ingots; aura 9, magic 19, eldritch 17, void 34.
infusion('aura_core', 'aura_core',
         [('auram', 9), ('praecantatio', 19), ('alienis', 17), ('vacuos', 34)],
         it('primal_charm'), [{'tag': 'c:balanced_shards'}] * 4 + [it('ingot_thaumium')] * 8, 6, 'aura_core')

def core(kind):
    return {'type': 'neoforge:components', 'items': f'{NS}:aura_core', 'components': {f'{NS}:core_type': kind}}

# recipesWashAuraCore: any attuned core + magic 12, water 12, heal 18 -> blank core (one recipe per type), gated on Core Cleaning.
for t in TYPES:
    crucible(f'aura_core_clean_{t}', 'core_cleaning', [('praecantatio', 12), ('aqua', 12), ('victus', 18)], core(t), 'aura_core')

# recipesUndoAuraCore: a shapeless crafting recipe per unused type, no research (as the original). User 2026-11-26 (answer 18): loaded only
# without Thaumic Concilium, whose gems use the earth and entropy cores (so they are not "unused" there).
for t in UNUSED:
    w(f'data/{NS}/recipe/crafting/aura_core_undo_{t}.json', {
        'neoforge:conditions': [{'type': 'neoforge:not', 'value': {'type': 'neoforge:mod_loaded', 'modid': 'thaumicconcilium'}}],
        'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [core(t)],
        'result': {'count': 1, 'id': f'{NS}:aura_core'}})

# ---------------------------------------------------------------- research
# AURA_CORE (original: tab (-1,6), complexity 2, concealed, special; aura 22, magic 10, each primal 8; parents INFUSION, THAUMIUM).
# Stages: 0 page 1, 1 page 3 and the infusion recipe, 2..8 page 4 (the seven attunement displays, one construct each; the host
# draws blocks only, so only the cluster is drawn; the wand and the blank core are named in each stage's text).
AURA_STAGES = 2 + 7
entry('aura_core', -1, 6, f'{NS}:aura_core', [f'{T}:infusion', f'{T}:metallurgy'],
      [('auram', 22), ('praecantatio', 10)] + [(p, 8) for p in PRIMALS], [f'{NS}:infusion/aura_core'],
      meta=['hidden', 'round'], complexity=2, stages=AURA_STAGES)
path = f'data/{NS}/thaumaturge/research_entry/aura_core.json'
e = r(path)
# the infusion recipe belongs to stage 1 (the original's page 2), not to the last stage
for s in e['stages']:
    s.pop('recipes', None)
e['stages'][1]['recipes'] = [f'{NS}:infusion/aura_core']
# page 4: RegisteredRecipes.createAuraCoreRecipes. Cost 84 of the cluster's primal, or 14 of each for the seventh (balanced) display.
# Layout 3 x 2 x 3 as the original; the host lists cells top layer first, then z high to low, then x high to low: the cluster is the
# middle of the top layer (original cell 13); the wand (cell 4) and the blank core (cell 14) are items, which the host does not draw.
def display(cluster, cost):
    cells = [''] * 18
    cells[4] = cluster
    return {'x_size': 3, 'y_size': 2, 'z_size': 3, 'cells': cells, 'cost': aspects(cost)}
displays = [display(CLUSTER[t], [(TYPES[t], 84)]) for t in TYPES]
displays.append(display('#c:balanced_crystal_clusters', [(p, 14) for p in PRIMALS]))
for i, d in enumerate(displays):
    e['stages'][2 + i]['construct'] = d
w(path, e)

# CLEAN_AURA_CORE (original: tab (1,5), complexity 0 -> 1 here (host range 1-3), concealed, secondary; heal 8, aura 6, magic 8, water 10).
entry('core_cleaning', 1, 5, f'{NS}:aura_core', [f'{NS}:aura_core'],
      [('victus', 8), ('auram', 6), ('praecantatio', 8), ('aqua', 10)],
      [f'{NS}:crucible/aura_core_clean_{t}' for t in TYPES],
      meta=['hidden'], complexity=1)

# ---------------------------------------------------------------- aspects (scanning)
add_item_aspects('aura_core', [('auram', 10), ('praecantatio', 10), ('vacuos', 5)])

# ---------------------------------------------------------------- models and art
w(f'assets/{NS}/models/item/aura_core.json', {
    'parent': 'minecraft:item/generated',
    'textures': {'layer0': f'{NS}:item/aura_core_core', 'layer1': f'{NS}:item/aura_core_border'},
    'overrides': [{'predicate': {f'{NS}:blank': 1}, 'model': f'{NS}:item/aura_core_blank'}]})
w(f'assets/{NS}/models/item/aura_core_blank.json', {
    'parent': 'minecraft:item/generated',
    'textures': {'layer0': f'{NS}:item/aura_core_core_blank', 'layer1': f'{NS}:item/aura_core_border'}})
copy_from_gad({
    'textures/items/core_border.png': 'item/aura_core_border.png',
    'textures/items/core_core.png': 'item/aura_core_core.png',
    'textures/items/core_core.png.mcmeta': 'item/aura_core_core.png.mcmeta',
    'textures/items/core_core_blank.png': 'item/aura_core_core_blank.png',
    'textures/items/core_core_blank.png.mcmeta': 'item/aura_core_core_blank.png.mcmeta',
    'textures/items/category_icon.png': 'category.png',
    'textures/gui/gui_researchback.png': 'researchback.png'})

# The wands that must not start an attunement are listed by the mods that add them (Concilium: its casting bracelets).
w(f'data/{NS}/tags/item/no_core_attunement.json', {'replace': False, 'values': []})
