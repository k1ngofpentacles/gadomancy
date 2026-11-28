"""G5-4: Armour Disguise. Run from the module root (via gen_all.py).

Original: reference/src/gadomancy-1.7.10-1.0.7.3/makeo/gadomancy/common/crafting/InfusionDisguiseArmor.java (components 2 slime balls + 2 quicksilver,
SLIME 12 + ARMOR 10 + MAGIC 8, instability -20, the disguise = the fifth pedestal item), crafting/InfusionVisualDisguiseArmor.java (two book pages:
armour, then the invisibility potion), registration/RegisteredResearches.java:663-676 (entry ARMORDISGUISE, col -2 row 0, complexity 1, SLIME 8 +
MAGIC 4 + ARMOR 4, parent INFUSIONENCHANTMENT, concealed). Decisions: docs/design/g5-decisions.md Q8 a, Q9 a (own research gate), Q10 a, "Disguise numbers
and removal".

TC4 -> Thaumaturge: SLIME -> aqua (the pack's host mapping for limus: no add-on provides it), ARMOR -> praemunio, MAGIC -> praecantatio. No add-on
fallback applies, so the amounts stay 12 / 10 / 8. Instability: the original's -20 cannot be expressed (the host's InfusionCraftingTransaction.java:78-79
throws on a negative), so 0, the decision's fallback.

The recipe is one working recipe (any piece for any piece of the same slot, or an invisibility potion, read at craft time) plus a display-only twin whose
display disguise is an invisibility potion: the book draws one page per recipe id, and the original had two pages (armour, potion).
"""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

ASPECTS = [('aqua', 12), ('praemunio', 10), ('praecantatio', 8)]
COMPONENTS = [it('minecraft:slime_ball'), it('quicksilver'), it('minecraft:slime_ball'), it('quicksilver')]
INVISIBILITY = {'type': 'neoforge:components', 'items': 'minecraft:potion', 'components': {'minecraft:potion_contents': 'minecraft:invisibility'}}


def recipe(key, disguise, display_only):
    obj = {
        'type': f'{NS}:armor_disguise',
        'components': COMPONENTS,
        'aspects': aspects(ASPECTS),
        'display_centre': it('minecraft:iron_chestplate'),
        'display_disguise': disguise,
        'instability': 0,
        'research': gate('armor_disguise', 1),
    }
    if display_only:
        obj['display_only'] = True
    w(f'data/{NS}/recipe/infusion/{key}.json', obj)


recipe('armor_disguise', it('minecraft:golden_chestplate'), False)
recipe('armor_disguise_transparent', INVISIBILITY, True)

# Cell col -2 row 0 (free, checked with the research audit). Parent: the host's infusion enchantment entry; concealed as the other G5 entries.
entry('armor_disguise', -2, 0, 'minecraft:iron_chestplate', [f'{T}:infusion_enchantment'],
      [('aqua', 8), ('praecantatio', 4), ('praemunio', 4)],
      [f'{NS}:infusion/armor_disguise', f'{NS}:infusion/armor_disguise_transparent'], meta=['hidden'], complexity=1)
