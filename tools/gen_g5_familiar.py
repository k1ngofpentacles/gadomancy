"""G5-1: the Ethereal Familiar's data: the Curios slot file that admits it to the necklace slot, and its placeholder item model.
Run from the module root (via gen_all.py).

The familiar is kept OUT of the `curios:necklace` tag: the host's `thaumaturge:runic_shieldable` tag holds `#curios:necklace`, and the
original familiar could not take runic shielding (user Q5 b). Curios merges every data pack's slot file for one slot (the validators
accumulate in a set, and the set replaces the default `curios:tag` once any file names a validator, so `curios:tag` is listed too);
`gadomancy:familiar` is the predicate `FamiliarEvents.registerValidator` registers.
"""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

w(f'data/{NS}/curios/slots/necklace.json', {'validators': ['curios:tag', f'{NS}:familiar']})

# Placeholder look (G5-1, docs/consults/gadomancy-g5-familiar-look.md): the host's fancy amulet texture by reference, no tint.
w(f'assets/{NS}/models/item/ethereal_familiar.json', {
    'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{T}:item/amulet_fancy'}})
