"""Generates G2-1 data (golems): the Silverwood Golem Frame (infusion, model, art), the Runic Golem Girdle (infusion, model, accessory
data map) and the four research entries (Silverwood Golems, Golemic Shielding, Golem Core: Bodyguard, Golem Core: Break).
Run from the module root (via gen_all.py), before gen_lang.py.

Original sources (reference/src/gadomancy-1.7.10-1.0.7.3): RegisteredRecipes.java:104-120 (silverwood infusion), :121-130 (runic shield),
RegisteredResearches.java:75-100 (silverwood, runic shield), :120-146 (break, bodyguard). Decisions: docs/design/g2-decisions.md (Q1-Q6).
TC4 -> Thaumaturge: motion -> motus, magic -> praecantatio, human -> humanus, senses -> sensus, tutamen -> praemunio, aura -> auram,
tree (arbor) -> herba, flesh -> forbiddenmagic:corpus note(6) = 2 with the fallback victus ceil(2 x 1.5) = 3 when Forbidden Magic is absent (the
add-on aspect fallback rule, 2026-11-27; the corpus file is the pack resourcepacks/addon_forbiddenmagic), exchange -> permutatio, armor -> praemunio,
tool -> instrumentum, mechanism -> machina, weapon -> aversio, entropy -> perditio. Knowledge fragment -> curio_knowledge
(Forbidden Magic / Concilium precedent). Infusion instability is the original's, divided by 2.5.
Art: the frame is our own, drawn with the art kit (tools/art-style); the girdle uses the host's fancy belt texture, tinted at runtime.
"""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

# ---------------------------------------------------------------- recipes
# Silverwood golem (original recipeGolemSilverwood): centre silverwood log; primal charm, salis mundus, knowledge fragment, quicksilver,
# salis mundus, knowledge fragment, quicksilver; motion, magic, human, senses 16 each; instability 7. The result is the builder component.
infusion('silverwood_golem_frame', 'golem_silverwood',
         [('motus', 16), ('praecantatio', 16), ('humanus', 16), ('sensus', 16)],
         it('log_silverwood'),
         [it('primal_charm'), it('salis_mundus'), it('curio_knowledge'), it('quicksilver'),
          it('salis_mundus'), it('curio_knowledge'), it('quicksilver')],
         7, 'silverwood_golem_frame')

# Golemic Shielding (original recipesGolemRunicShield): centre the Girdle of Runic Shielding, 2 salis mundus; magic 16, power 16,
# tutamen 8, aura 4; instability 5. The host has no runic girdle item (runic shielding is an augment on worn gear), so the host's
# fancy belt stands in as the centre (brief). The result is the golem accessory (user Q4).
infusion('runic_golem_girdle', 'golem_runic_shield',
         [('praecantatio', 16), ('potentia', 16), ('praemunio', 8), ('auram', 4)],
         it('girdle_fancy'), [it('salis_mundus'), it('salis_mundus')], 5, 'runic_golem_girdle')

# The accessory binding (host item data map thaumaturge:golem_accessory): the item is the accessory of the same id.
w('data/thaumaturge/data_maps/item/golem_accessory.json', {
    'values': {f'{NS}:runic_golem_girdle': {'accessory': f'{NS}:runic_golem_girdle'}}})

# ---------------------------------------------------------------- research
# GOLEMSILVERWOOD: cell (1,-2), complexity 3, concealed; motion 10, tree 10, magic 8, order 8, flesh 6, exchange 5.
# Parent: the host's wood material study in place of TC4's tallow golems.
entry('golem_silverwood', 1, -2, f'{NS}:silverwood_golem_frame', [f'{T}:mat_stud_wood'],
      [('motus', 10), ('herba', 10), ('praecantatio', 8), ('ordo', 8), ('victus', 6), ('permutatio', 5)],
      [f'{NS}:infusion/silverwood_golem_frame'], meta=['hidden'], complexity=3)
# Flesh is forbiddenmagic:corpus (note(6) = 2) when Forbidden Magic is loaded: the main data carries the fallback victus = ceil(2 x 1.5) = 3 and
# the pack resourcepacks/addon_forbiddenmagic (added only when that mod is loaded, AddonAspectPacks) holds the same entry with corpus.
silver = r(f'data/{NS}/thaumaturge/research_entry/golem_silverwood.json')
for n in silver['note_aspects']:
    if n['aspect'] == f'{T}:victus':
        n['amount'] = -(-note(6) * 3 // 2)
w(f'data/{NS}/thaumaturge/research_entry/golem_silverwood.json', silver)
for n in silver['note_aspects']:
    if n['aspect'] == f'{T}:victus':
        n['aspect'] = 'forbiddenmagic:corpus'
        n['amount'] = note(6)
w('resourcepacks/addon_forbiddenmagic/data/gadomancy/thaumaturge/research_entry/golem_silverwood.json', silver)
w('resourcepacks/addon_forbiddenmagic/pack.mcmeta', {'pack': {'pack_format': 48, 'description': 'Gadomancy: Forbidden Magic aspects (the corpus aspect in a research entry)'}})

# GOLEMRUNICSHIELD: cell (0,0), complexity 4 (the host's range is 1-3, so 3), concealed; aura 16, armor 6, magic 4, motion 8.
entry('golem_runic_shield', 0, 0, f'{NS}:runic_golem_girdle',
      [f'{NS}:golem_silverwood', f'{T}:runic_shielding', f'{T}:golem_accessories'],
      [('auram', 16), ('praemunio', 6), ('praecantatio', 4), ('motus', 8)],
      [f'{NS}:infusion/runic_golem_girdle'], meta=['hidden'], complexity=3)

# GOLEMCOREBODYGUARD: cell (5,-3), complexity 2, concealed; tool 8, order 8, mechanism 10, armor 8, weapon 8. Information only (Q6):
# the host's golem bell follow mode with the fighter addon does the work; no item, no recipe.
entry('golem_bodyguard', 5, -3, f'{T}:seal_guard', [f'{T}:seal_guard', f'{T}:golem_direct', f'{T}:elemental_tools', f'{T}:boots_traveller'],
      [('instrumentum', 8), ('ordo', 8), ('machina', 10), ('praemunio', 8), ('aversio', 8)],
      meta=['hidden'], complexity=2)

# GOLEMCOREBREAK: cell (3,-3), complexity 3, concealed; tool 8, entropy 8, mechanism 8. Information only (decision 2): the host's
# Block Breaker seal.
entry('golem_break', 3, -3, f'{T}:seal_breaker', [f'{T}:seal_harvest', f'{T}:elemental_tools'],
      [('instrumentum', 8), ('perditio', 8), ('machina', 8)],
      meta=['hidden'], complexity=3)

# ---------------------------------------------------------------- models
gen('silverwood_golem_frame')
# The girdle: the host's fancy belt texture by reference; GClient tints layer 0 (tintindex 0 of item/generated).
w(f'assets/{NS}/models/item/runic_golem_girdle.json', {
    'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{T}:item/girdle_fancy'}})

# ---------------------------------------------------------------- art: the Silverwood Golem Frame
# A golem's torso frame: pale silverwood beams (top and bottom bar, two posts, crossed braces) with quicksilver studs at the
# bar ends, standing upright with the brace crossing in the middle, light from the top left.
ROOT_WS = os.path.abspath(os.path.join('..', '..'))
KIT = os.path.join(ROOT_WS, 'tools', 'art-style')
if os.path.isdir(KIT):
    sys.path.insert(0, KIT)
    from artkit import Sprite, tone
    frame = Sprite([
        '................',
        '.ssssssssssssss.',
        '.sqssssssssssqs.',
        '.ss.ss....ss.ss.',
        '.ss..ss..ss..ss.',
        '.ss...ssss...ss.',
        '.ss....ss....ss.',
        '.ss...ssss...ss.',
        '.ss..ss..ss..ss.',
        '.ss.ss....ss.ss.',
        '.ssssssssssssss.',
        '.sqssssssssssqs.',
        '.ss..........ss.',
        '.ss..........ss.',
        '.ss..........ss.',
        '................',
    ], {'s': 'silverwood', 'q': 'quicksilver'}, seed=7, grain=0.12)
    frame.save(os.path.join(A, 'textures', 'item', 'silverwood_golem_frame.png'))
else:
    print('art kit not found, silverwood_golem_frame.png not redrawn:', KIT)
