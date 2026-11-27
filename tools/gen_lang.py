"""Builds assets/gadomancy/lang/en_us.json. Original text (LGPL, Makeo and the Gadomancy team) comes from tools/original/en_US.lang
through o(); port-only strings are literals. Run from the module root (via gen_all.py, last)."""
import json, os
NS = 'gadomancy'
old = {}
for line in open('tools/original/en_US.lang', encoding='utf-8'):
    line = line.rstrip('\r\n')
    if '=' in line and not line.startswith('#'):
        k, v = line.split('=', 1); old[k.strip()] = v
def o(k): return old[k]
def fix(t):
    """The original's spelling slips corrected (as Concilium's 6c did); the wording is unchanged."""
    for a, b in (('fasion', 'fashion'), ('crystalized', 'crystallized'), ('bizzarre', 'bizarre'), ("it's original", 'its original'),
                 ('Aura cores', 'Aura Cores'), ('Aura core', 'Aura Core'), ('<BR> ', '<BR>')):
        t = t.replace(a, b)
    return t
def join(*parts): return '<BR><BR>'.join(x for x in parts if x)
L = {}
L[f'research_category.{NS}.gadomancy'] = o('tc.research_category.gadomancy')
L[f'itemGroup.{NS}'] = o('itemGroup.gadomancy')

# ---------------------------------------------------------------- Aura Core
L[f'item.{NS}.aura_core'] = o('item.ItemAuraCore.name')
L[f'{NS}.auracore.blank'] = o('gadomancy.auracore.blank')
L[f'message.{NS}.aura_core_no_vis'] = 'The cluster needs %s vis of its primal in your wand'
L[f'message.{NS}.aura_core_no_vis_balanced'] = 'The cluster needs %s vis of each primal in your wand'
L[f'research.{NS}.aura_core.title'] = o('tc.research_name.GADOMANCY.AURA_CORE')
L[f'research.{NS}.aura_core.stage_0'] = join(o('tc.research_text.GADOMANCY.AURA_CORE'), fix(o('gadomancy.research_page.AURA_CORE.1')))
L[f'research.{NS}.aura_core.stage_1'] = join(
    fix(o('gadomancy.research_page.AURA_CORE.3')),
    "Here: the wand pays 84 vis of the cluster's primal and the cluster is consumed (without breaking blocks around it). The core "
    "then gathers for twenty-five seconds, reading the aspects of every block in the nine-by-nine cube around it, so surround it "
    "with the element you want: at least 109 blocks with aspects are needed, and the winner is drawn by weight from the primals "
    "above the average. Too bare a place and the core comes back blank.")
# Page 4 of the original is seven alternating multiblock displays (blank core, cluster and wand); the host book draws blocks only,
# so each is a stage of its own with the cluster drawn and the wand and core named here (user, 2026-11-26).
SETUPS = [('air', 'an air'), ('fire', 'a fire'), ('water', 'a water'), ('earth', 'an earth'), ('order', 'an order'), ('entropy', 'an entropy')]
for i, (t, art) in enumerate(SETUPS):
    L[f'research.{NS}.aura_core.stage_{2 + i}'] = (
        f"Attuning {art} core. The cluster is drawn above; the blank Aura Core lies on the ground beside it, and your wand, held in "
        f"your hand, strikes the cluster. The wand must hold 84 vis of {t}.")
L[f'research.{NS}.aura_core.stage_8'] = (
    "Attuning with a balanced cluster. The cluster is drawn above (a Balanced Crystal Cluster, which comes from Thaumic Horizons); the "
    "blank Aura Core lies on the ground beside it, and your wand strikes the cluster. The wand must hold 14 vis of each primal (air, "
    "fire, water, earth, order and entropy). The core starts with a little of every primal, so the blocks around it decide which "
    "primal it becomes.")

# ---------------------------------------------------------------- Core Cleaning
L[f'research.{NS}.core_cleaning.title'] = o('tc.research_name.GADOMANCY.CLEAN_AURA_CORE')
L[f'research.{NS}.core_cleaning.stage_0'] = join(o('tc.research_text.GADOMANCY.CLEAN_AURA_CORE'), fix(o('gadomancy.research_page.CLEAN_AURA_CORE.1')))
L[f'research.{NS}.core_cleaning.stage_1'] = (
    "A crucible holding 12 praecantatio, 12 aqua and 18 victus washes any attuned core back to blank.")

# ---------------------------------------------------------------- Aura Pylon (G1-2a)
def fix2(t):
    """Two slips more than fix() knows: doubled phrases in the Aura Pylon pages."""
    return fix(t).replace('is able to be able to', 'is able to').replace('you think you think you can', 'you think you can')
L[f'block.{NS}.aura_pylon'] = o('tile.BlockAuraPylon.0.name')
L[f'block.{NS}.pylon_peak'] = o('tile.BlockAuraPylon.1.name')
L[f'message.{NS}.pylon_no_vis'] = 'The column needs %s vis of each primal in your wand'
L[f'research.{NS}.aura_pylon.title'] = o('tc.research_name.GADOMANCY.AURA_PYLON')
L[f'research.{NS}.aura_pylon.locked'] = 'You have not yet held a core attuned to fire'
L[f'research.{NS}.aura_pylon.stage_0'] = join(o('tc.research_text.GADOMANCY.AURA_PYLON'), fix2(o('gadomancy.research_page.AURA_PYLON.1')))
L[f'research.{NS}.aura_pylon.stage_1'] = join(
    fix2(o('gadomancy.research_page.AURA_PYLON.4')),
    "Forming: strike the peak (or a pylon beneath it) with a wand holding 150 vis of each primal. The top pylon becomes the master "
    "and the bottom one takes essentia from the jar or tube beneath it.")

# ---------------------------------------------------------------- Aura effects (G1-3)
L[f'research.{NS}.aura_effects.title'] = o('tc.research_name.GADOMANCY.AURA_EFFECTS')
L[f'research.{NS}.aura_effects.stage_0'] = join(
    o('tc.research_text.GADOMANCY.AURA_EFFECTS'),
    o('gadomancy.research_page.AURA_EFFECTS.1').replace('either way', 'Either way'),
    "Stand near a pylon while it diffuses an essentia whose aspect you know, and its effect is written down here.")
L[f'{NS}.aura.research.unlock'] = o('gadomancy.aura.research.unlock')
for key, name in (('luck', 'mining_luck'), ('buffGolem', 'golem_buff'), ('achromatic', 'achromatic'), ('eldritch', 'eldritch'),
                  ('visdiscount', 'vis_affinity')):
    L[f'effect.{NS}.{name}'] = o(f'potion.{key}')
def effect_text(tag):
    """The original's line(s) for an aspect: gadomancy.aura.effect.<tag>, or <tag>_0, _1... joined."""
    if f'gadomancy.aura.effect.{tag}' in old:
        return o(f'gadomancy.aura.effect.{tag}')
    parts, i = [], 0
    while f'gadomancy.aura.effect.{tag}_{i}' in old:
        parts.append(o(f'gadomancy.aura.effect.{tag}_{i}')); i += 1
    return ' '.join(parts)
for e in json.load(open('tools/g1_effect_entries.json', encoding='utf-8')):
    L[f'research.{NS}.{e["entry"]}.title'] = e['aspect'].capitalize()
    L[f'research.{NS}.{e["entry"]}.stage_0'] = effect_text(e['original']) + '.'

out = f'src/main/resources/assets/{NS}/lang/en_us.json'
os.makedirs(os.path.dirname(out), exist_ok=True)
json.dump(dict(sorted(L.items())), open(out, 'w', encoding='utf-8'), indent=2, ensure_ascii=False)
print(len(L), 'keys')
