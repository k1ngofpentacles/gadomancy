"""Generates G3-4 data: the Infusion Claw and the Book of Knowledge (recipes, research, models converted from the original Techne model,
blockstates, loot, tags, art, item aspects).

Gadomancy 1.7.10 is LGPL (credit Makeo and the Gadomancy team, never monetise). Original sources: RegisteredRecipes.java:161-179 (the claw
infusion) and :692-713 (the book recipe), RegisteredResearches.java:155-172 and :582-607 (entries), client/models/ModelInfusionClawPart.java and
RenderTileInfusionClaw.java:60-120 (the rest pose of the claw: four side plates, four circling plates, the top plate), the claw's GUI sheet.
TC4 -> Thaumaturge: wand pedestal -> recharge_pedestal, cosmetic solid 6 -> stone_arcane, void metal ingot -> ingot_void, primal charm ->
primal_charm, zombie brain -> brain, inkwell -> scribing_tools, mnemonic matrix (metal device 12) -> brain_box, goggles -> goggles_revealing,
book -> minecraft:book; ELDRITCH -> alienis, MECHANISM -> machina, MAGIC -> praecantatio, ORDER -> ordo, DARKNESS -> tenebrae, MIND -> cognitio,
MOTION -> motus, CRAFT -> fabrico.
Run from the module root after gen_g3_logistics.py (imported: its Techne converter is the one shared tool; importing re-runs its idempotent writes).

Research parents: FOCUSPRIMAL -> focus_primal, WANDPED -> recharge_pedestal, VCoreUse -> seal_use, THAUMATORIUM -> thaumatorium, researchAuraCore -> our
aura_core, VOIDMETAL -> base_eldritch (the only host entry that gates the void ingot recipe). GOGGLES -> base_artifice
(user, g3-4 Q5 a; the other candidate was unlock_artifice).
"""
import sys, os, math
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *
import gen_g3_logistics as L

# ---------------------------------------------------------------- recipes
# user, g3-4 Q1 a (2026-11-27): the claw's "Wand Focus: Primal" is the host's blank Greater focus (the host has no primal focus item).
CLAW_FOCUS = 'focus_3'
# user, g3-4 Q2 a (2026-11-27): the claw's "Golem Animation Core: Use" is the host's Control Seal: Use (the host has no golem cores).
CLAW_GOLEM_CORE = 'seal_use'
# Original ring order: primal focus, arcane stone, golem core, void ingot, arcane stone, primal charm, arcane stone, zombie brain, void ingot, arcane stone.
infusion('infusion_claw', 'infusion_claw', [('alienis', 25), ('machina', 20), ('praecantatio', 16), ('ordo', 20), ('tenebrae', 12)],
         it('recharge_pedestal'),
         [it(CLAW_FOCUS), it('stone_arcane'), it(CLAW_GOLEM_CORE), it('ingot_void'), it('stone_arcane'), it('primal_charm'), it('stone_arcane'),
          it('brain'), it('ingot_void'), it('stone_arcane')], 10, 'infusion_claw')
ORDER_CORE = {'type': 'neoforge:components', 'items': f'{NS}:aura_core', 'components': {f'{NS}:core_type': 'order'}}
arcane_shaped('knowledge_book', 'knowledge_book', ['STS', 'BOB', 'MGM'],
              {'S': it('scribing_tools'), 'T': it('thaumonomicon'), 'B': it('minecraft:book'), 'O': ORDER_CORE, 'M': it('brain_box'),
               'G': it('goggles_revealing')},
              [('ordo', 70), ('perditio', 20), ('aer', 20), ('ignis', 30)], 'knowledge_book')

# ---------------------------------------------------------------- research
# user, g3-4 Q4 a (2026-11-27): the original's complexity is 5, the host accepts 1..3 only ("Value 5 outside of range [1:3]" stopped the
# test server). 3 = the host's highest, (it also scales the note puzzle's size).
CLAW_COMPLEXITY = 3
# INFUSIONCLAW: (-6, -7), complexity 5 originally, concealed; alienis 8 machina 8 praecantatio 8 ordo 8 tenebrae 4.
entry('infusion_claw', -6, -7, f'{NS}:infusion_claw',
      [f'{T}:focus_primal', f'{T}:base_eldritch', f'{T}:recharge_pedestal', f'{T}:seal_use'],
      [('alienis', 8), ('machina', 8), ('praecantatio', 8), ('ordo', 8), ('tenebrae', 4)], [f'{NS}:infusion/infusion_claw'], complexity=CLAW_COMPLEXITY, stages=2)
# KNOWLEDGE_BOOK: (-2, 8), complexity 2, hidden until an order core is held, warp 1; cognitio 12 praecantatio 8 motus 6 ordo 10 machina 8 fabrico 8.
# user, g3-4 Q5 a (2026-11-27): GOGGLES has two host candidates; base_artifice is the entry whose page shows the goggles recipe (as TC4's GOGGLES).
GOGGLES_PARENT = 'base_artifice'
entry('knowledge_book', -2, 8, f'{NS}:knowledge_book', [f'{NS}:aura_core', f'{T}:{GOGGLES_PARENT}', f'{T}:thaumatorium'],
      [('cognitio', 12), ('praecantatio', 8), ('motus', 6), ('ordo', 10), ('machina', 8), ('fabrico', 8)],
      [f'{NS}:arcane_workbench/knowledge_book'], warp=1, meta=['hidden'], complexity=2, stages=2)

# ---------------------------------------------------------------- item aspects (the pack table; the original has none)
add_item_aspects('infusion_claw', [('machina', 12), ('praecantatio', 10), ('ordo', 6), ('alienis', 8)])
add_item_aspects('knowledge_book', [('cognitio', 20), ('praecantatio', 10), ('ordo', 10), ('fabrico', 6)])

# ---------------------------------------------------------------- the claw's rest pose (Techne parts -> block model elements)
# ModelInfusionClawPart(num): one box (-3, -1, -3) 6 x 2 x 6 at texture (0, 8 * num) on a 32 x 64 layout (the sheet is 64 x 128: same fractions),
# mirrored, drawn with no flip (y up) after glTranslate(0.5, 0.5, 0.5). The renderer draws it 9 times (RenderTileInfusionClaw):
#   sides:  part 5, translate 0.453125 x direction, rotate 90 about (-dz, 0, dx), scale 0.75         (4, one per horizontal face)
#   circle: part i, translate (0.25 sin a, 0.0625 sin(a / 1.4) + 0.0625 - 0.27, 0.25 cos a), rotate 45 about (cos a, 0, -sin a), scale 0.75,
#           a = i x 90 degrees at rest (the original turns it slowly; the chief animates)
#   top:    part 4, translate (0, 0.453125, 0), scale 0.75
CLAW_SCALE = 0.75

def part(num):
    return [L.B(f'part{num}', 0, 8 * num, -3, -1, -3, 6, 2, 6, 0, 0, 0)]

def place(num, rot, centre_blocks):
    """The converted elements of part num turned by the GL rotation matrix rot, scaled 0.75, centred at the block-space offset."""
    elements = L.convert(part(num), 32, rot, (0, 0, 0))
    off = [8 + 16 * c for c in centre_blocks]
    def mp(p):
        return [round(CLAW_SCALE * p[i] + off[i], 4) for i in range(3)]
    for el in elements:
        el['from'] = mp(el['from']); el['to'] = mp(el['to'])
        if 'rotation' in el:
            el['rotation']['origin'] = mp(el['rotation']['origin'])
        for f in el['faces'].values():
            uv = f['uv']; f['uv'] = [uv[0], round(uv[1] * 0.5, 4), uv[2], round(uv[3] * 0.5, 4)]   # 32 x 64: v spans 64, not 32
    return elements

claw = []
for dx, dz in ((0, -1), (0, 1), (-1, 0), (1, 0)):
    claw += place(5, L.glrot(90, (-dz, 0, dx)), (0.453125 * dx, 0.0, 0.453125 * dz))
for i in range(4):
    a = i * math.pi / 2
    claw += place(i, L.glrot(45, (math.cos(a), 0, -math.sin(a))),
                  (0.25 * math.sin(a), 0.0625 * math.sin(a / 1.4) + 0.0625 - 0.27, 0.25 * math.cos(a)))
claw += place(4, L.IDENT, (0.0, 0.453125, 0.0))
# Look (chief): the original drew every plate from its tile renderer, always moving (the plates wobble and the ring turns even at rest),
# so the block's own model is empty and client/ClawRenderer draws the seven plates from standalone part models (each centred on the block's
# middle, already at 0.75). The rest pose stays as the item's model.
w(f'assets/{NS}/models/block/infusion_claw_rest.json', L.model_json(claw, 'infusion_claw'))
w(f'assets/{NS}/models/block/infusion_claw.json', {'textures': {'particle': f'{NS}:block/infusion_claw'}})
for num in range(7):   # 0-3 the ring, 4 the top, 5 a side, 6 a side with redstone into it
    w(f'assets/{NS}/models/block/infusion_claw/part{num}.json', L.model_json(place(num, L.IDENT, (0.0, 0.0, 0.0)), 'infusion_claw'))
w(f'assets/{NS}/models/item/infusion_claw.json', {'parent': f'{NS}:block/infusion_claw_rest'})
block_state_simple('infusion_claw')
drop_self_loot('infusion_claw')
tag = r('data/minecraft/tags/block/mineable/pickaxe.json')
if f'{NS}:infusion_claw' not in tag['values']:
    tag['values'].append(f'{NS}:infusion_claw')
w('data/minecraft/tags/block/mineable/pickaxe.json', tag)
copy_from_gad({'textures/models/infusion_claw.png': 'block/infusion_claw.png',
               'textures/gui/gui_infusion_claw.png': 'gui/gui_infusion_claw.png'})

# ---------------------------------------------------------------- the book: no static look
# The floating book is a block entity renderer (the chief's); the block model is empty with a particle texture only (a vanilla texture by
# reference). The item uses the vanilla book icon (the original's research icon is the vanilla book; its 3D item renderer is the chief's).
w(f'assets/{NS}/models/block/knowledge_book.json', {'textures': {'particle': 'minecraft:block/bookshelf'}})
block_state_simple('knowledge_book')
# Look (chief): the item is the open book itself, drawn by client/KnowledgeBookItemRenderer (original ItemRenderTEKnowledgeBook: inventory
# scale 1.4, dropped 2.0, held 1.8). The book is drawn round the middle of the item's cube, lying back at 80 degrees, spine toward -x.
w(f'assets/{NS}/models/item/knowledge_book.json', {
    'parent': 'minecraft:builtin/entity', 'gui_light': 'front', 'textures': {'particle': 'minecraft:block/bookshelf'},
    'display': {
        'gui': {'rotation': [20, 250, 0], 'translation': [0, -1, 0], 'scale': [1.25, 1.25, 1.25]},
        'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.8, 0.8, 0.8]},
        'fixed': {'rotation': [0, 90, 0], 'translation': [0, 0, 0], 'scale': [1.0, 1.0, 1.0]},
        'thirdperson_righthand': {'rotation': [15, -50, 0], 'translation': [0, 2, 1], 'scale': [0.7, 0.7, 0.7]},
        'thirdperson_lefthand': {'rotation': [15, 130, 0], 'translation': [0, 2, 1], 'scale': [0.7, 0.7, 0.7]},
        'firstperson_righthand': {'rotation': [0, 150, 15], 'translation': [2, 3, 0], 'scale': [0.7, 0.7, 0.7]},
        'firstperson_lefthand': {'rotation': [0, -30, 15], 'translation': [2, 3, 0], 'scale': [0.7, 0.7, 0.7]}}})
drop_self_loot('knowledge_book')
