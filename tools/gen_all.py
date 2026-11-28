#!/usr/bin/env python3
"""Run every generator (run from the module root: python -I tools/gen_all.py): the research category, then each gen_g*_*.py, then lang.

Add new gen_gN_*.py generators to NAMES before gen_lang.py; they `from genlib import *`.
"""
import os
import subprocess
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

# Tab (user, 2026-11-26): appears after Infusion; formula auram 20, praecantatio 12, ordo 8, machina 5. Art from the original (LGPL).
w(f'data/{NS}/thaumaturge/research_category/gadomancy.json', {
    'background': f'{NS}:textures/researchback.png',
    'overlay_background': f'{T}:textures/gui/gui_research_back_over.png',
    'icon': f'{NS}:textures/category.png',
    'index': 22,
    'required_research': f'{T}:infusion',
    'formula': [
        {'aspect': f'{T}:auram', 'amount': 20},
        {'aspect': f'{T}:praecantatio', 'amount': 12},
        {'aspect': f'{T}:ordo', 'amount': 8},
        {'aspect': f'{T}:machina', 'amount': 5},
    ],
})

HERE = os.path.dirname(os.path.abspath(__file__))
NAMES = ['gen_g1_cores.py', 'gen_g1_pylon.py', 'gen_g1_effects.py', 'gen_g2_golems.py', 'gen_g2_girdle.py', 'gen_g3_jars.py', 'gen_g3_logistics.py', 'gen_g3_condenser.py', 'gen_g3_golems.py', 'gen_g3_claw_book.py', 'gen_g4_emitter.py', 'gen_g4_manipulator.py', 'gen_g4_gate.py', 'gen_g4_growing.py', 'gen_g5_familiar.py', 'gen_g5_sight.py', 'gen_g5_disguise.py','gen_lang.py']
for name in NAMES:
    print('==', name, flush=True)
    rc = subprocess.run([sys.executable, '-I', os.path.join(HERE, name)]).returncode
    if rc != 0:
        sys.exit(f'{name} failed with exit code {rc}')
print('gadomancy generators done')
