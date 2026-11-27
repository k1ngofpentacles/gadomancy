"""Generates G3-E1 data (essentia golems): the Essentia Draw and Essentia Fill seals (infusion recipes, item models, art, aspects) and the
research entry "Alchemy Seals". Run from the module root (via gen_all.py), before gen_lang.py.

Original: TC4's Alchemy golem core (COREALCHEMY, ConfigResearch.java:2405-2422; recipe "CoreAlchemy", ConfigRecipes.java:3331-3347):
infusion, instability 2, centre the decanting core, ring a warded jar and 3 glass bottles; praecantatio 15, aqua 15, motus 15. The host has
no decanting seal, so the centres are the host's Empty seal (gives Draw) and Store seal (gives Fill) (decision Q6 a, user 2026-11-27).
Research (decision Q7 a): entry in the Gadomancy tab, parents the host's seal_empty and infusion (the original's CORELIQUID and INFUSION),
complexity 2, concealed; aspects aqua 3, iter 3 (travel: motus on the host), praecantatio 3, potentia 3.
Decisions: docs/design/g3-golems-decisions.md. Art: our own, drawn with the art kit (tools/art-style).
"""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

# ---------------------------------------------------------------- recipes
RING = [it('jar_normal'), it('minecraft:glass_bottle'), it('minecraft:glass_bottle'), it('minecraft:glass_bottle')]
ASPECTS = [('praecantatio', 15), ('aqua', 15), ('motus', 15)]
infusion('seal_essentia_draw', 'alchemy_seals', ASPECTS, it('seal_empty'), RING, 2, 'seal_essentia_draw')
infusion('seal_essentia_fill', 'alchemy_seals', ASPECTS, it('seal_fill'), RING, 2, 'seal_essentia_fill')

# ---------------------------------------------------------------- research
# Cell (4,-1) in the golem corner of the tab, beside the Bodyguard and Break entries.
entry('alchemy_seals', 4, -1, f'{NS}:seal_essentia_draw', [f'{T}:seal_empty', f'{T}:infusion'],
      [('aqua', 3), ('motus', 3), ('praecantatio', 3), ('potentia', 3)],
      [f'{NS}:infusion/seal_essentia_draw', f'{NS}:infusion/seal_essentia_fill'], meta=['hidden'], complexity=2)

# ---------------------------------------------------------------- aspects of the seal items (the pack table)
add_item_aspects('seal_essentia_draw', [('aqua', 10), ('instrumentum', 5), ('vacuos', 5)])
add_item_aspects('seal_essentia_fill', [('aqua', 10), ('instrumentum', 5), ('motus', 5)])

# ---------------------------------------------------------------- models and art
gen('seal_essentia_draw')
gen('seal_essentia_fill')

# A round brass seal with a warded jar of aqua-blue essentia in its middle. Draw: an arrow rises out of the jar above it (take);
# Fill: an arrow points down into the jar (give). Light from the top left.
ROOT_WS = os.path.abspath(os.path.join('..', '..'))
KIT = os.path.join(ROOT_WS, 'tools', 'art-style')
if os.path.isdir(KIT):
    sys.path.insert(0, KIT)
    from artkit import tone
    # Look pass (chief, 2026-11-27): the disc is the host's blank golem seal (Thaumaturge's `seal_blank.png`, used with its author's
    # permission, user 2026-11-27; our copy in tools/original/thaumaturge/), so the pair sits in the host's set. The mark is ours:
    # a pressed gold arrow with a drop of essentia in aqua blue. Draw is made from the Empty seal: the arrow rises at the top, away
    # from the drop below it. Fill is made from the Store seal: the drop is at the top and the arrow points down under it. The two
    # are mirror images top to bottom, so they tell apart at hotbar size by where the gold sits. Three frames: the mark glows and
    # dims (the strip's .mcmeta).
    with open(os.path.join('tools', 'original', 'thaumaturge', 'seal_blank.png'), 'rb') as f:
        _, _, DISC = read_png(f.read())
    UP = ['.......Gg.......', '......GGgg......', '.....GGGggg.....', '.......Gg.......', '.......gd.......']
    DOWN = ['.......Gg.......', '.......Gg.......', '.....GGGggg.....', '......GGgd......', '.......gd.......']
    DROP = ['.......Aa.......', '......AAab......', '......Aaab......', '.......ab.......']
    BLANK = ['................']
    MARKS = {'draw': BLANK * 3 + UP + BLANK + DROP + BLANK * 3, 'fill': BLANK * 3 + DROP + BLANK + DOWN + BLANK * 3}

    def seal(name, seed):
        px = []
        for glow in (0, 1, 2):
            frame = list(DISC)
            col = {'G': tone('gold', 3 + glow), 'g': tone('gold', 2 + glow), 'd': tone('gold', 1 + glow),
                   'A': tone('crystal_aqua', 3 + glow), 'a': tone('crystal_aqua', 2 + glow), 'b': tone('crystal_aqua', 1 + glow)}
            for y, row in enumerate(MARKS[name]):
                for x, ch in enumerate(row):
                    if ch != '.':
                        frame[y * 16 + x] = col[ch]
            px += frame
        path = os.path.join(A, 'textures', 'item', f'seal_essentia_{name}.png')
        write_png(path, 16, 48, px)
        with open(path + '.mcmeta', 'w', newline='\n') as f:
            f.write('{\n  "animation": {\n    "frametime": 4,\n    "frames": [0, 1, 2, 1]\n  }\n}\n')

    seal('draw', 11)
    seal('fill', 12)
else:
    print('art kit not found, seal icons not redrawn:', KIT)
