"""G5-3: Thaumic Sight. Run from the module root (via gen_all.py).

Original: reference/src/gadomancy-1.7.10-1.0.7.3/makeo/gadomancy/common/enchantments/EnchantmentRevealer.java (armor_head, weight 1, min 15, max level
cost +50, never from the table), registration/RegisteredRecipes.java:773-781 (infusion enchantment: instability 4, SENSES 16 + MAGIC 8, goggles + 2 salis
mundus), registration/RegisteredResearches.java:655-662 (entry REVEALER, col 1 row 3, complexity 1, SENSES 4 + MAGIC 4, parents INFUSIONENCHANTMENT and
GOGGLES, concealed). Decisions: docs/design/g5-decisions.md Q7 a, "Thaumic Sight numbers".

The enchantment is in no vanilla enchantment tag (in_enchanting_table, non_treasure, treasure, tradeable, on_random_loot, on_traded_equipment,
on_mob_spawn_equipment, trades/*): a pack mod can only add it to a tag by naming it. The reveal itself is mixin/GogglesAccessMixin.
"""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

# ---- the enchantment (1.21 data enchantment): head armour, level 1, costs as the record of the original (min 15, max 15 + 50), no effects
w(f'data/{NS}/enchantment/thaumic_sight.json', {
    'description': {'translate': f'enchantment.{NS}.thaumic_sight'},
    'supported_items': '#minecraft:enchantable/head_armor',
    'weight': 1,
    'max_level': 1,
    'min_cost': {'base': 15, 'per_level_above_first': 0},
    'max_cost': {'base': 65, 'per_level_above_first': 0},
    'anvil_cost': 8,  # vanilla's weight-1 enchantments (silk touch, thorns, binding curse) cost 8
    'slots': ['head'],
})

# ---- the infusion: centre any head armour, goggles of revealing + salis mundus x2, sensus 16 + praecantatio 8, instability 4 (TC4 4 -> instab(4))
w(f'data/{NS}/recipe/infusion_enchantment/thaumic_sight.json', {
    'type': f'{NS}:thaumic_sight_infusion',
    'components': [it('goggles_revealing'), it('salis_mundus'), it('salis_mundus')],
    'aspects': aspects([('sensus', 16), ('praecantatio', 8)]),
    'display_catalyst': it('minecraft:iron_helmet'),
    'instability': instab(4),
    'research': gate('revealer', 1),
})

# ---- research REVEALER: col 1 row 3 is free. Parents: the host's infusion enchantment entry and the entry whose stage 1 hands out the goggles
# (unlock_artifice: the goggles recipe's gate; base_artifice only lists the recipe again). The host's icon format is an item id or a texture, no
# components, so the icon is the plain goggles (no glint).
entry('revealer', 1, 3, f'{T}:goggles_revealing', [f'{T}:infusion_enchantment', f'{T}:unlock_artifice'],
      [('sensus', 4), ('praecantatio', 4)], [f'{NS}:infusion_enchantment/thaumic_sight'], meta=['hidden'], complexity=1)
