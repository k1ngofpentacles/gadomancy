"""Generates G4-3 data: the five growing-node research entries (and their two icons).

Gadomancy 1.7.10 is LGPL (credit Makeo and the Gadomancy team, never monetise). Original: RegisteredResearches.java:404-468 (the entries), :678 (the clue's
warp 3). The four witnessed entries (GROWING, GROWING_GROWTH, GROWING_ATTACK, GROWING_AGGRESSION) are all `setLost` in the original: not bought, shown
only once granted. Here they are `hidden` entries that wait on a flag nothing raises (growing/GrowingResearch.NEVER, registered in code on both sides),
and the game gives them out when the thing is witnessed (GrowingResearch.witness: radius 12 / 6 / 16 / 6). The clue is bought normally once the three are done.
Positions are the original's. Icons: the original's TC4 node icons (r_nodes.png, the airy node item) are Thaumcraft 4 art, so the host's node item
(`thaumaturge:creative_node_placer`, a small node) stands in by reference; ATTACK keeps the original's own Gadomancy sprite r_node_dark.png
(LGPL, copied). The original's r_node_star.png (GROWTH) is NOT used: the asset audit finds it DERIVED from TC4's r_nodes.png (correlation 0.99).
Aspects of the clue: AURA -> auram 10, MAGIC -> praecantatio 15, ELDRITCH -> alienis 5, VOID -> vacuos 12, ENERGY -> potentia 12, ENTROPY -> perditio 8,
DEATH -> mortuus 3, GREED -> desiderium 10 and HUNGER -> desiderium 10 (the host has one aspect for both, as in Concilium: one entry of 20),
MECHANISM -> machina 12, DARKNESS -> tenebrae 12 (genlib divides each by 2.5). Warp 3 (G4-2's entry carries the original's warp too).
Run from the module root, after gen_g4_manipulator.py.
"""
import sys, os
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

copy_from_gad({'textures/misc/r_node_dark.png': 'misc/r_node_dark.png'})

NODE_ICON = f'{T}:creative_node_placer'
MANIP = f'{NS}:node_manipulator'

# The witnessed entries: no aspects (an empty AspectList in the original), one stage (a witnessed entry is complete when given).
entry('growing', -8, -1, NODE_ICON, [MANIP], [], meta=['hidden', 'round'], stages=1)
entry('growing_aggression', -5, 0, NODE_ICON, [f'{NS}:growing'], [], meta=['hidden'], stages=1)
entry('growing_growth', -7, 2, NODE_ICON, [f'{NS}:growing'], [], meta=['hidden'], stages=1)
entry('growing_attack', -6, 1, f'{NS}:textures/misc/r_node_dark.png', [f'{NS}:growing'], [], meta=['hidden'], stages=1)

# The clue: special + round + concealed, bought normally, complexity 2, warp 3; its two pages are its two stages.
entry('growing_growthclue', -4, 3, NODE_ICON, [f'{NS}:growing_aggression', f'{NS}:growing_growth', f'{NS}:growing_attack'],
      [('auram', 10), ('praecantatio', 15), ('alienis', 5), ('vacuos', 12), ('potentia', 12), ('perditio', 8), ('mortuus', 3),
       ('desiderium', 20), ('machina', 12), ('tenebrae', 12)],
      warp=3, meta=['hidden', 'round'], complexity=2, stages=2)
