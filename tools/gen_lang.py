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
    "Here the wand pays 84 vis of the cluster's primal, and the cluster is consumed without breaking the blocks around it. The core "
    "then gathers for twenty-five seconds, reading the aspects of every block in the nine-by-nine cube around it, so surround it "
    "with the element you want. At least 109 blocks with aspects are needed, and the winner is drawn by weight from the primals "
    "above the average. Too bare a place and the core comes back blank.")
# Page 4 of the original is seven alternating multiblock displays (blank core, cluster and wand); the host book draws blocks only,
# so each is a stage of its own with the cluster drawn and the wand and core named here (user, 2026-11-26).
SETUPS = [('air', 'an air'), ('fire', 'a fire'), ('water', 'a water'), ('earth', 'an earth'), ('order', 'an order'), ('entropy', 'an entropy')]
for i, (t, art) in enumerate(SETUPS):
    L[f'research.{NS}.aura_core.stage_{2 + i}'] = (
        f"Attuning {art} core. The cluster is drawn above, and the blank Aura Core lies on the ground beside it while your wand, held in "
        f"your hand, strikes the cluster. The wand must hold 84 vis of {t}.")
L[f'research.{NS}.aura_core.stage_8'] = (
    "Attuning with a balanced cluster. The cluster drawn above is a Balanced Crystal Cluster, known from the studies of Thaumic Horizons, "
    "and the blank Aura Core lies on the ground beside it while your wand strikes the cluster. The wand must hold 14 vis of each primal, "
    "of air, fire, water, earth, order and entropy alike. The core starts with a little of every primal, so the blocks around it decide "
    "which primal it becomes.")

# ---------------------------------------------------------------- Core Cleaning
L[f'research.{NS}.core_cleaning.title'] = o('tc.research_name.GADOMANCY.CLEAN_AURA_CORE')
L[f'research.{NS}.core_cleaning.stage_0'] = join(o('tc.research_text.GADOMANCY.CLEAN_AURA_CORE'), fix(o('gadomancy.research_page.CLEAN_AURA_CORE.1')))
L[f'research.{NS}.core_cleaning.stage_1'] = (
    "A crucible holding twelve praecantatio, twelve aqua and eighteen victus washes any attuned core back to blank. Whatever primal "
    "it had gathered is lost, and the core may then be attuned anew.")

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
    "To form the column, strike the peak, or a pylon beneath it, with a wand holding 150 vis of each primal. The top pylon becomes the master "
    "and the bottom one takes essentia from the jar or tube beneath it.")

# ---------------------------------------------------------------- Aura effects (G1-3)
L[f'research.{NS}.aura_effects.title'] = o('tc.research_name.GADOMANCY.AURA_EFFECTS')
L[f'research.{NS}.aura_effects.stage_0'] = join(
    o('tc.research_text.GADOMANCY.AURA_EFFECTS'),
    o('gadomancy.research_page.AURA_EFFECTS.1').replace('either way', 'Either way'),
    "Whenever you stand near a pylon while it diffuses an essentia whose aspect you know, its effect is written down here.")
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

# ---------------------------------------------------------------- Golems (G2-1)
L[f'item.{NS}.silverwood_golem_frame'] = 'Silverwood Golem Frame'
L[f'item.{NS}.runic_golem_girdle'] = 'Runic Golem Girdle'
L[f'golem.material.{NS}.silverwood'] = 'Silverwood'
L[f'golem.material.text.{NS}.silverwood'] = (
    'The golem is built on a frame of silverwood. It is light and quick like a wooden golem, a little sturdier, and silverwood '
    'carries a runic shield better than any other body.')
# GOLEMSILVERWOOD page: the original with the upgrade sentence and the "Upgrades: 3" line removed (user Q2); one sentence on the
# larger runic shield stands in their place.
page = o('gadomancy.research_page.GOLEMSILVERWOOD.1')
UPG_SENTENCE = ' The extra magical affinities of silverwood allow this golem to hold more upgrades.'
UPG_LINE = '<BR>§lUpgrades:§r 3'
# Host golems have no carry stat either (same rule as Q2: a stat with no host counterpart is dropped).
CARRY_LINE = '<BR>§lCarry Limit:§r 8'
assert UPG_SENTENCE in page and UPG_LINE in page and CARRY_LINE in page, 'the original silverwood page changed'
page = page.replace(UPG_SENTENCE, " Its runic shield (Golemic Shielding) is larger than that of any other golem.").replace(UPG_LINE, '')
page = page.replace(CARRY_LINE, '')
L[f'research.{NS}.golem_silverwood.title'] = o('tc.research_name.GADOMANCY.GOLEMSILVERWOOD')
L[f'research.{NS}.golem_silverwood.stage_0'] = join(o('tc.research_text.GADOMANCY.GOLEMSILVERWOOD'), fix(page))
L[f'research.{NS}.golem_silverwood.stage_1'] = (
    "The infusion makes a Silverwood Golem Frame. Used at the golem builder as the golem's body material, it builds a Silverwood golem.")
# GOLEMRUNICSHIELD page: the original, plus a line on how it is worn on the host.
L[f'research.{NS}.golem_runic_shield.title'] = o('tc.research_name.GADOMANCY.GOLEMRUNICSHIELD')
L[f'research.{NS}.golem_runic_shield.stage_0'] = join(
    o('tc.research_text.GADOMANCY.GOLEMRUNICSHIELD'), fix(o('gadomancy.research_page.GOLEMRUNICSHIELD.1')),
    "The Runic Golem Girdle is worn like other golem accessories: use it on a golem, and it is returned when the golem is picked up.")
L[f'research.{NS}.golem_runic_shield.stage_1'] = (
    "A Fancy Belt, two Salis Mundus and the right aspects make a Runic Golem Girdle. You have found that the barrier does not "
    "hold back drowning, withering, starving or a fall out of the world.")
# GOLEMCOREBODYGUARD: the original's first sentence (the next two describe the core the port does not build), then how the host
# does it (user Q6: no item; text step 2026-12-01: stage_0 no longer promises the core).
BODYGUARD_P1 = fix(o('gadomancy.research_page.GOLEMCOREBODYGUARD.1'))
BODYGUARD_CORE = ' Adding a few modifications to a Golem Core: Guard easily remedies this issue.'
assert BODYGUARD_CORE in BODYGUARD_P1, 'the original bodyguard page changed'
L[f'research.{NS}.golem_bodyguard.title'] = o('tc.research_name.GADOMANCY.GOLEMCOREBODYGUARD')
L[f'research.{NS}.golem_bodyguard.stage_0'] = join(
    o('tc.research_text.GADOMANCY.GOLEMCOREBODYGUARD'),
    BODYGUARD_P1.split(BODYGUARD_CORE)[0] + " A few lessons with the Golemancer's Bell easily remedy this issue, and no new core is needed.")
L[f'research.{NS}.golem_bodyguard.stage_1'] = (
    "A golem touched with the Golemancer's Bell will be smart enough to follow you around in a manner similar to that of a tamed "
    "wolf. Given an Aggression Module, the fighter's addon, it also attacks whatever hurts you and whatever you attack.")
# GOLEMCOREBREAK: the original's first sentence, then the host's seal (decision 2: no item).
L[f'research.{NS}.golem_break.title'] = o('tc.research_name.GADOMANCY.GOLEMCOREBREAK')
L[f'research.{NS}.golem_break.stage_0'] = join(
    o('tc.research_text.GADOMANCY.GOLEMCOREBREAK'), o('gadomancy.research_page.GOLEMCOREBREAK.1').split('<BR>')[0])
L[f'research.{NS}.golem_break.stage_1'] = (
    "No new core is needed here. The Control Seal: Block Breaker (see its own entry) sends golems to break the blocks of its area.")

# ---------------------------------------------------------------- Sticky jars and the mirrored jar (G3-1)
L[f'block.{NS}.mirrored_jar'] = o('tile.BlockRemoteJar.name')
for n in ('sticky_jar_normal', 'sticky_jar_void', 'sticky_jar_mirrored'):
    L[f'block.{NS}.{n}'] = o('tile.BlockStickyJar.name')
L[f'{NS}.lore.stickyjar'] = o('gadomancy.lore.stickyjar')
L[f'{NS}.lore.remotejar'] = o('gadomancy.lore.remotejar')
# G6-1: the Jade claw line (label; the owner name follows it) and the config toggles (Jade 15 key form: config.jade.plugin_<namespace>.<provider path>)
L[f'{NS}.info.InfusionClaw.waila'] = o('gadomancy.info.InfusionClaw.waila')
L['config.jade.plugin_gadomancy'] = 'Gadomancy'
L['config.jade.plugin_gadomancy.infusion_claw'] = 'Infusion Claw owner'
L['config.jade.plugin_gadomancy.mirrored_jar'] = 'Mirrored jar network'
for k in ('new', 'clear', 'connected'):
    L[f'{NS}.info.RemoteJar.{k}'] = o(f'gadomancy.info.RemoteJar.{k}')
L[f'research.{NS}.sticky_jar.title'] = o('tc.research_name.GADOMANCY.STICKYJAR')
L[f'research.{NS}.sticky_jar.stage_0'] = join(o('tc.research_text.GADOMANCY.STICKYJAR'), fix(o('gadomancy.research_page.STICKYJAR.1')))
L[f'research.{NS}.sticky_jar.stage_1'] = (
    "It is made in the arcane workbench from a warded jar, a void jar or a mirrored jar with a slimeball in the slot directly below it. "
    "Placed against any face, it hangs there with its base on that face. Essentia tubes join its lid, the side away from the surface. "
    "Its contents, label and brace go with it when it is broken, and the adhesive stays.")
L[f'research.{NS}.mirrored_jar.title'] = o('tc.research_name.GADOMANCY.REMOTEJAR')
L[f'research.{NS}.mirrored_jar.stage_0'] = join(o('tc.research_text.GADOMANCY.REMOTEJAR'), fix(o('gadomancy.research_page.REMOTEJAR.1')))
L[f'research.{NS}.mirrored_jar.stage_1'] = join(
    fix(o('gadomancy.research_page.REMOTEJAR.2')),
    "A mirrored jar used on a placed one takes that jar's network, and joins it when it is placed in turn. "
    "Used in the air while you crouch, it forgets the network again.")

# ---------------------------------------------------------------- Arcane Dropper, Arcane Packager and the packages (G3-2)
def fix3(t):
    """fix() plus the spelling slips of the G3-2 pages ("disintergrates", "among of things") and the <LINE> break."""
    return (fix(t).replace('<LINE>', '<BR>').replace('disintergrate', 'disintegrate').replace('among of things', 'amount of things').replace('Pannus', 'Fabrico'))
L[f'block.{NS}.arcane_dropper'] = o('tile.BlockArcaneDropper.name')
L[f'block.{NS}.arcane_packager'] = o('tile.BlockStoneMachine.4.name')
L[f'item.{NS}.arcane_package'] = o('item.ItemArcanePackage.name')
L[f'{NS}.info.ArcanePackage'] = o('gadomancy.info.ArcanePackage')
for k in ('useEssentia', 'autoStart', 'disguisePackage'):
    L[f'{NS}.info.ArcanePackager.{k}'] = o(f'gadomancy.info.ArcanePackager.{k}')
L[f'research.{NS}.arcane_dropper.title'] = o('tc.research_name.GADOMANCY.ARCANEDROPPER')
# the original's joke subtitle (research_text) is kept
L[f'research.{NS}.arcane_dropper.stage_0'] = join(o('tc.research_text.GADOMANCY.ARCANEDROPPER'), fix3(o('gadomancy.research_page.ARCANEDROPPER.1')))
L[f'research.{NS}.arcane_dropper.stage_1'] = (
    "Placed against a block, it opens away from the face you click. Its three flat sides take hoppers and pipes, which see the items "
    "lying in the box as slots, and ten empty slots that drop what they are given at the open face. A comparator reads how full the box is. "
    "Dropped over a crucible, an item goes in as if its owner (whoever placed the dropper, while online) had thrown it.")
L[f'research.{NS}.arcane_packager.title'] = o('tc.research_name.GADOMANCY.ARCANE_PACKAGER')
L[f'research.{NS}.arcane_packager.locked'] = 'You have not yet held a core attuned to air'
L[f'research.{NS}.arcane_packager.stage_0'] = join(o('tc.research_text.GADOMANCY.ARCANE_PACKAGER'), fix3(o('gadomancy.research_page.ARCANE_PACKAGER.1')))
L[f'research.{NS}.arcane_packager.stage_1'] = join(fix3(o('gadomancy.research_page.ARCANE_PACKAGER.3')), fix3(o('gadomancy.research_page.ARCANE_PACKAGER.4')))

# ---------------------------------------------------------------- Essentia Condenser and Element of Darkness (G3-3)
# The capacities in the original text (200 base, 3000 at most) are the user's Q3 a figures here: 800 base, 12000 at most.
L[f'block.{NS}.essentia_condenser'] = o('tile.BlockEssentiaCompressor.name')
L[f'item.{NS}.element_of_darkness'] = o('item.ItemElement.0.name')
L[f'message.{NS}.condenser_no_vis'] = 'The condenser needs more vis in your wand'
L[f'research.{NS}.essentia_condenser.title'] = o('tc.research_name.GADOMANCY.ESSENTIA_COMPRESSOR')
L[f'research.{NS}.essentia_condenser.locked'] = 'You have not yet held a core attuned to water'
L[f'research.{NS}.essentia_condenser.stage_0'] = join(
    o('tc.research_text.GADOMANCY.ESSENTIA_COMPRESSOR'),
    fix3(o('gadomancy.research_page.ESSENTIA_COMPRESSOR.1')).strip(), fix3(o('gadomancy.research_page.ESSENTIA_COMPRESSOR.2')))
L[f'research.{NS}.essentia_condenser.stage_1'] = join(
    fix3(o('gadomancy.research_page.ESSENTIA_COMPRESSOR.4')).replace('200 essentia', '800 essentia'),
    fix3(o('gadomancy.research_page.ESSENTIA_COMPRESSOR.6')) +
    " A golem with an Essentia Fill seal on one of the four sides of the middle block can pour essentia in (see Alchemy Seals).",
    fix3(o('gadomancy.research_page.ESSENTIA_COMPRESSOR.8')),
    fix3(o('gadomancy.research_page.ESSENTIA_COMPRESSOR.9')).replace('3000 per aspect', '12000 per aspect'))

# ---------------------------------------------------------------- Alchemy Seals: the essentia golems (G3-E1)
# New English (the original's Alchemy golem core text is Thaumcraft's and is not copied; the mechanic is credited in CREDITS.md).
L[f'item.{NS}.seal_essentia_draw'] = 'Control Seal: Essentia Draw'
L[f'item.{NS}.seal_essentia_fill'] = 'Control Seal: Essentia Fill'
L[f'research.{NS}.alchemy_seals.title'] = 'Alchemy Seals'
L[f'research.{NS}.alchemy_seals.stage_0'] = (
    "A golem's hands were made for things you can hold, but its body can be taught to carry a measure of essentia as well. "
    "Two seals carry the lesson: one marks where the golem draws essentia from, and the other where it pours it out. "
    "The golem carries one aspect at a time, only with its hands empty, and a sturdier golem, or one fitted with the hauler "
    "addon, carries more. What it carries is shown as a jar in front of it, and is lost with the golem if it is destroyed or picked up.")
L[f'research.{NS}.alchemy_seals.stage_1'] = join(
    "Essentia Draw goes on a jar, a reservoir, or any block that gives essentia on the face it is set on. Set on the block "
    "below a stack of alembics, it takes from the whole stack, the topmost first. It takes as much as the golem can carry of "
    "one aspect.",
    "Essentia Fill goes on a jar or on any block that takes essentia on that face, such as the middle of a condenser. A sealed jar "
    "fills every jar connected to it as well. It first seeks a labeled jar of that aspect that is not full, then an empty labeled "
    "jar, then a full labeled void jar. After those come an unlabeled jar of that aspect that is not full, an empty unlabeled jar, "
    "an unlabeled void jar holding that aspect, and last an empty void jar. Of each kind the nearest is filled first.",
    "Each seal is an infusion: a Control Seal: Empty (Draw) or a Control Seal: Store (Fill) in the middle, around it a warded jar "
    "and three glass bottles.")

# ---------------------------------------------------------------- Infusion Claw and Book of Knowledge (G3-4)
CLAW_DROPPED = '<BR>This device can also be used to automate production of Thaumonomicons and Crucibles'
L[f'block.{NS}.infusion_claw'] = o('tile.BlockInfusionClaw.name')
L[f'{NS}.info.InfusionClaw.owner'] = o('gadomancy.info.InfusionClaw.owner')
L[f'{NS}.info.InfusionClaw.lock'] = o('gadomancy.info.InfusionClaw.lock')
L[f'research.{NS}.infusion_claw.title'] = o('tc.research_name.GADOMANCY.INFUSIONCLAW')
L[f'research.{NS}.infusion_claw.stage_0'] = join(o('tc.research_text.GADOMANCY.INFUSIONCLAW'), fix3(o('gadomancy.research_page.INFUSIONCLAW.1')))
# The last sentence of page 2 (Thaumonomicons and Crucibles) is back (user, gp4 Q1 a: the claw's click turns a bookshelf and an empty
# cauldron into a Thaumonomicon and a crucible again, free; g3 Q5 a had dropped it).
page2 = fix3(o('gadomancy.research_page.INFUSIONCLAW.2'))
assert CLAW_DROPPED in page2, 'claw page 2 changed'
L[f'research.{NS}.infusion_claw.stage_1'] = page2
L[f'block.{NS}.knowledge_book'] = o('tile.BlockKnowledgeBook.name')
L[f'research.{NS}.knowledge_book.title'] = o('tc.research_name.GADOMANCY.KNOWLEDGE_BOOK')
L[f'research.{NS}.knowledge_book.locked'] = 'You have not yet held a core attuned to order'
L[f'research.{NS}.knowledge_book.stage_0'] = join(o('tc.research_text.GADOMANCY.KNOWLEDGE_BOOK'), fix3(o('gadomancy.research_page.KNOWLEDGE_BOOK.1')))
L[f'research.{NS}.knowledge_book.stage_1'] = join(fix3(o('gadomancy.research_page.KNOWLEDGE_BOOK.3')), fix3(o('gadomancy.research_page.KNOWLEDGE_BOOK.4')))

# ---------------------------------------------------------------- Enervation Field Emitter (G4-1)
# The research is named "Enervation Field Emitter", the block "Arcane Enervation Emitter" (both the original's). The original's pages: creepers and
# ordo gunpowder (1), the device and its slow start (3), the range and the comparator, the other mob behaviours, players unaffected (4).
L[f'block.{NS}.enervation_emitter'] = o('tile.BlockStoneMachine.2.name')
L[f'research.{NS}.enervation_emitter.title'] = o('tc.research_name.GADOMANCY.BLOCK_PROTECTOR')
L[f'research.{NS}.enervation_emitter.stage_0'] = join(o('tc.research_text.GADOMANCY.BLOCK_PROTECTOR'), fix3(o('gadomancy.research_page.BLOCK_PROTECTOR.1')))
L[f'research.{NS}.enervation_emitter.stage_1'] = join(fix3(o('gadomancy.research_page.BLOCK_PROTECTOR.3')), fix3(o('gadomancy.research_page.BLOCK_PROTECTOR.4')))

# ---------------------------------------------------------------- Node Manipulator (G4-2)
# Pages: 1 (the idea), 3 (the device and the focus), 6 (the 70 vis), as the original; the forming line is the port's (as the pylon's).
L[f'block.{NS}.node_manipulator'] = o('tile.BlockNodeManipulator.5.name')
L[f'block.{NS}.randomization_focus'] = o('tile.BlockStoneMachine.0.name')
L[f'block.{NS}.manipulator_pillar'] = o('tile.BlockStoneMachine.15.name')
L[f'block.{NS}.manipulator_pillar_top'] = o('tile.BlockStoneMachine.11.name')
L[f'message.{NS}.manipulator_no_vis'] = 'The manipulator needs %s vis of each primal in your wand'
L[f'research.{NS}.node_manipulator.title'] = o('tc.research_name.GADOMANCY.NODE_MANIPULATOR')
L[f'research.{NS}.node_manipulator.stage_0'] = join(o('tc.research_text.GADOMANCY.NODE_MANIPULATOR'), fix3(o('gadomancy.research_page.NODE_MANIPULATOR.1')))
L[f'research.{NS}.node_manipulator.stage_1'] = fix3(o('gadomancy.research_page.NODE_MANIPULATOR.3'))
L[f'research.{NS}.node_manipulator.stage_2'] = join(
    "To form it, set the manipulator on the ground with the randomization focus on top of it and a free node above the focus, one that is "
    "neither energized nor being jarred. An ancient pedestal stands at each of the four corners of the manipulator, with an ancient stone on "
    "each pedestal. A wand holding 100 vis of each primal, struck against the manipulator or the focus, turns the pedestals and stones into pillars.",
    fix3(o('gadomancy.research_page.NODE_MANIPULATOR.6')))

# ---------------------------------------------------------------- Gate of the Voidwalkers (G4-4)
# Pages 1 (the abyss), 3 and 4 (the road, the focus), 6 (how to build it), 8 (the one passage) are the original's. Page 8's "return via the same portal will be
# impossible" holds: the way back is the host's own return portal in the conquered maze. The forming line is the port's, and the page-6 wording
# "a staff/wand containing at least 120 vis" is kept (it is the run's start level).
L[f'block.{NS}.redirection_focus'] = o('tile.BlockStoneMachine.3.name')
L[f'message.{NS}.gate_fizzle'] = 'The gate shudders and falls still: too many ways already stand open'
L[f'research.{NS}.e_portal_creator.title'] = o('tc.research_name.GADOMANCY.E_PORTAL_CREATOR')
L[f'research.{NS}.e_portal_creator.stage_0'] = join(o('tc.research_text.GADOMANCY.E_PORTAL_CREATOR'), fix3(o('gadomancy.research_page.E_PORTAL_CREATOR.1')))
L[f'research.{NS}.e_portal_creator.stage_1'] = join(fix3(o('gadomancy.research_page.E_PORTAL_CREATOR.3')), fix3(o('gadomancy.research_page.E_PORTAL_CREATOR.4')))
L[f'research.{NS}.e_portal_creator.stage_2'] = join(
    "To form it, build the node manipulator as before, with the redirection focus in place of the randomization focus, and put four "
    "ancient pedestals anywhere within eight blocks of the manipulator, from five blocks below to ten above, not two in the same column. A wand "
    "holding 150 vis of each primal, struck against the manipulator or the focus, wakes the gate. The pedestals are not drawn in the pattern.",
    fix3(o('gadomancy.research_page.E_PORTAL_CREATOR.6')), fix3(o('gadomancy.research_page.E_PORTAL_CREATOR.8')))
L[f'research.{NS}.ancient_stones.title'] = o('tc.research_name.GADOMANCY.ANCIENT_STONES')
L[f'research.{NS}.ancient_stones.stage_0'] = join(o('tc.research_text.GADOMANCY.ANCIENT_STONES'), fix3(o('gadomancy.research_page.ANCIENT_STONES.1')))
L[f'research.{NS}.ancient_stones.stage_1'] = ("Eight arcane stones around an eldritch eye, at the arcane workbench, make four ancient stones; arcane bricks in the "
                                               "cauldron make an ancient pedestal.")

# ---------------------------------------------------------------- Growing nodes (G4-3)
# The original's pages (a fix3 spelling pass). Four are given when witnessed (research/GrowingResearch), the clue is bought. Text deviation (user, g4 Q2 c):
# the code is the original's, and the few sentences that do not describe it (the Ethereal Essence item the host lacks, "only accepts pure aspects", "doesn't
# react") are reworded in the pages' own voice by GROW_TEXT below; old and new wording in docs/agents/retro/g4-3-notes.md "Text after Q2 (c)".
# What the code does: orbs, wisps, mana beans, vis crystals and primal crystals of any aspect are eaten; orbs (0.7) and wisps (0.8) sate the node least per
# feed, beans and crystals most (1.4), primals x1.4; a refused feed is eaten for nothing.
GROW_TEXT = {
    # text step 2026-12-01: "pure aspects" read as "primal only" against the code; the user's Q2 c reading (the aspects themselves) said plainly
    'GROWING_GROWTH.1': [("only attracts things containing pure aspects, such as Wisps or Ethereal Essence.",
                          "only attracts things made of the aspects themselves, such as Wisps or Aspect Orbs. Primal or compound, any aspect will do.")],
    'GROWING_GROWTH.2': [("like Mana Beans, Ethereal Essence, or Crystallized Essentia may work too",
                          "like Mana Beans, Vis Crystals, or the crystals of the primal aspects may work too")],
    'GROWING_GROWTHCLUE.1': [("It only accepts pure aspects though.", "It favors pure aspects though."),
                             ("Ethereal Essence, Crystallized Essence, and Mana beans are weak forms of materialized Vis.",
                              "Mana Beans, Vis Crystals, and primal crystals are weak forms of materialized Vis."),
                             ("The node doesn't react to them very much...",
                              "They sate the node quickly, and before long it swallows them without growing at all...")],
    'GROWING_GROWTHCLUE.2': [("Despite the fact that the node will consume ethereal essence,",
                              "Despite the fact that the node will consume such solid Vis,")],
}
def grow_page(tc, i):
    t = fix3(o(f'gadomancy.research_page.{tc}.{i}'))
    for a, b in GROW_TEXT.get(f'{tc}.{i}', ()):
        assert a in t, f'{tc}.{i}: {a!r} not in the original page'
        t = t.replace(a, b)
    return t
L[f'{NS}.nodes.growing'] = o('gadomancy.nodes.GROWING')
L[f'research.{NS}.growing.locked'] = 'This is learned by watching a growing node, not by study'
for key, tc in (('growing', 'GROWING'), ('growing_aggression', 'GROWING_AGGRESSION'), ('growing_growth', 'GROWING_GROWTH'),
                ('growing_attack', 'GROWING_ATTACK')):
    L[f'research.{NS}.{key}.title'] = o(f'tc.research_name.GADOMANCY.{tc}')
pages = lambda tc, n: [grow_page(tc, i) for i in range(1, n + 1)]
L[f'research.{NS}.growing.stage_0'] = join(o('tc.research_text.GADOMANCY.GROWING'), *pages('GROWING', 2))
L[f'research.{NS}.growing_aggression.stage_0'] = join(o('tc.research_text.GADOMANCY.GROWING_AGGRESSION'), *pages('GROWING_AGGRESSION', 1))
L[f'research.{NS}.growing_growth.stage_0'] = join(o('tc.research_text.GADOMANCY.GROWING_GROWTH'), *pages('GROWING_GROWTH', 2))
L[f'research.{NS}.growing_attack.stage_0'] = join(o('tc.research_text.GADOMANCY.GROWING_ATTACK'), *pages('GROWING_ATTACK', 1))
L[f'research.{NS}.growing_growthclue.title'] = o('tc.research_name.GADOMANCY.GROWING_GROWTHCLUE')
L[f'research.{NS}.growing_growthclue.stage_0'] = join(o('tc.research_text.GADOMANCY.GROWING_GROWTHCLUE'), pages('GROWING_GROWTHCLUE', 2)[0])
L[f'research.{NS}.growing_growthclue.stage_1'] = pages('GROWING_GROWTHCLUE', 2)[1]

# ---------------------------------------------------------------- Ethereal Familiar (G5-1; the entries' text is G5-2)
L[f'item.{NS}.ethereal_familiar'] = o('item.ItemEtherealFamiliar.name')
L[f'{NS}.lore.hasAdditionalLore'] = o('gadomancy.lore.hasAdditionalLore')
for a in ('shock', 'poison', 'fire', 'weakness', 'damage', 'speed', 'range'):
    L[f'familiar.augment.{a}.name'] = o(f'familiar.augment.{a}.name')

# ---------------------------------------------------------------- Ethereal Familiar: the entries (G5-2)
# User Q1 a (2026-11-27): titles, subtitles and page 1 from the original; the pages that describe what the familiar does are reworded to describe the
# code as built, in the entries' voice (the original lang file stays untouched). Per-level costs are the original's, as fuel from the wearer's wands.
L[f'research.{NS}.ethereal_familiar.title'] = o('tc.research_name.GADOMANCY.ETHEREAL_FAMILIAR')
L[f'research.{NS}.ethereal_familiar.stage_0'] = join(o('tc.research_text.GADOMANCY.ETHEREAL_FAMILIAR'), fix(o('gadomancy.research_page.ETHEREAL_FAMILIAR.1')))
L[f'research.{NS}.ethereal_familiar.stage_1'] = join(
    'By infusing large amounts of magic and a few binding agents into the essentia crystals that wisps leave behind, an artificial wisp can be '
    'created. This Ethereal "Familiar" will anchor to its wearer\'s aura and act similarly to a turret when it is worn in the necklace slot, '
    'shooting sparks at any hostile creature it can see near its wearer, not only those that attack. What it kills counts as the wearer\'s '
    'kill, with the experience and the drops, and a struck creature may turn on the wearer. Only the first familiar worn acts. It draws a '
    'little vis from the aura where its wearer stands; when that aura is drained it rests. It is considerably weaker and slower than its wild '
    'counterparts, however you feel that there are definitely methods of strengthening it.',
    'Its plain sparks cost nothing more, but every upgrade\'s strike, one in three, is paid for from the wands the wearer carries: those '
    'in the pack first, the last of them first, then one held in the other hand, then one worn on the body. It should be noted that the familiar is also not strong enough to survive '
    'any power, range or speed modifications until it has an elemental upgrade to bolster its strength.',
    'The infusion takes a Fancy Amulet that carries runic shielding on the central pedestal, with essentia crystals that all hold one aspect: '
    'that aspect is the familiar\'s.')
MSG_RECIPE = ('Every level has a recipe of its own, in the order of the pages. The crystals must hold the familiar\'s own aspect, and a recipe '
              'takes only a familiar exactly one level below it.')
FAMILIAR_PAGES = {
    'shock': ('SHOCK', 'A Familiar with this upgrade will have a significantly more powerful arc when attacking, dealing more damage and with a '
              'chance of knocking its target back.', 'Consumes 0.03 Aer and 0.02 Perditio vis per strike and level.'),
    'fire': ('FIRE', 'When upgraded with Flash Burn, a familiar\'s energy is repurposed to generate a ridiculous amount of heat on attacking, '
             'lighting its foes on fire in addition to its damage. At the third level they are also left scorched and weak to the light of the sun.',
             'Consumes 0.04 Ignis and 0.02 Ordo vis per strike and level.'),
    'poison': ('POISON', 'A Familiar with this upgrade will inject a large dose of highly concentrated venom into its victims in addition to its '
               'damage, inflicting severe poisoning on any hostile creature it strikes, and it reaches a little further. At the third level the '
               'poison is joined by a ravenous hunger.', 'Consumes additionally 0.03 Aqua and 0.04 Perditio vis per strike and level.'),
    'weakness': ('WEAKNESS', 'This upgrade weakens the familiar\'s sparks and gives it the ability to suddenly drain large amounts of energy from '
                 'targets. Enemies that are struck by Enervation familiars will become weak, lethargic, and very, very manageable with a plain '
                 'old sword. At the third level it strikes three foes at once.', 'Consumes 0.03 Terra and 0.03 Perditio vis per strike and level.'),
    'damage': ('DAMAGE', 'By concentrating more arcane energy into the wisp, its attack power is effectively increased.',
               'Consumes 0.03 Ignis vis per strike and level.'),
    'range': ('RANGE', 'By enhancing the wisp\'s sensitivity to external influence, you can slightly increase its range.',
              'Consumes additionally 0.02 Aer vis and 0.01 Ordo vis per strike and level.'),
    'speed': ('SPEED', 'Some variants of familiars can have a considerable amount of difficulty dealing with large numbers of foes at once. This '
              'upgrade enhances an Ethereal Familiar so that it can strike faster than before, and faster again at the second level.',
              'Consumes 0.02 Ordo and 0.01 Ignis vis per strike and level.'),
}
for name, (tc, text, cost) in FAMILIAR_PAGES.items():
    L[f'research.{NS}.familiar_{name}.title'] = o(f'tc.research_name.GADOMANCY.FAMILIAR_{tc}')
    L[f'research.{NS}.familiar_{name}.stage_0'] = join(o(f'tc.research_text.GADOMANCY.FAMILIAR_{tc}'), text + '<BR><BR>' + cost)
    L[f'research.{NS}.familiar_{name}.stage_1'] = MSG_RECIPE
L[f'message.{NS}.familiar_any_element'] = 'Needs one of the four elemental upgrades first: Lightning Impact, Flash Burn, Corrosive Venom or Enervation'

# ---------------------------------------------------------------- Thaumic Sight (G5-3)
# Title, subtitle and the name of the enchantment from the original; page 1 adapted to what the build does (any head armour, also one worn in a Curios
# head slot; the original text's "ant helmet" typo corrected). The original lang file stays untouched.
L[f'enchantment.{NS}.thaumic_sight'] = o('gadomancy.enchantment.revealer')
L[f'research.{NS}.revealer.title'] = o('tc.research_name.GADOMANCY.REVEALER')
L[f'research.{NS}.revealer.stage_0'] = join(o('tc.research_text.GADOMANCY.REVEALER'),
    'After extensively studying the Goggles of Revealing, you have devised an enchantment that can give any helmet the same properties.<BR>'
    'This enchantment lets the wearer of any head armor, also one worn as a charm upon the head, see what the goggles show: aura nodes and the amounts '
    'of essentia in jars. It does not give the vis discount of the goggles though.')
L[f'research.{NS}.revealer.stage_1'] = ('The enchantment is placed by infusion: the helmet stands at the center, with the Goggles of Revealing and two '
    'Salis Mundus around it. It cannot be found in the enchanting table, in loot or from a villager, and a helmet takes it only once.')

# ---------------------------------------------------------------- Armour Disguise (G5-4)
# Title, subtitle and the two tooltip lines from the original (LANG:179, 180, 196, 197); pages 1 and 4 (LANG:181, 182) adapted to what the build does: any
# piece worn in an armour slot (also the carved pumpkin, mob heads and other mods' armour), for a piece of the same slot, never the elytra; the potion
# makes it transparent; a Purifying Fluid source takes it off. The original lang file stays untouched.
L[f'research.{NS}.armor_disguise.title'] = o('tc.research_name.GADOMANCY.ARMORDISGUISE')
L[f'research.{NS}.armor_disguise.stage_0'] = join(o('tc.research_text.GADOMANCY.ARMORDISGUISE'),
    'You have found a way to change the appearance of your armor. The effects of the original armor will remain, while the appearance of the armor '
    'when worn will be that of the disguise.<BR>The original armor is placed on the central pedestal of the infusion, and the armor that will disguise '
    'the original is placed on the outer ring of pedestals. It can be any piece worn in an armor slot, also a carved pumpkin, a mob head or armor of '
    'foreign make, as long as both pieces are worn in the same slot. Wings of an elytra cannot be hidden or used.<BR>However, the item that will be used '
    'as disguise will merge into the other armor and its appearance will be the only thing left of it.')
L[f'research.{NS}.armor_disguise.stage_1'] = (
    'After giving it a second thought, you think if you replace the armor you want to have as new appearance with an invisibility potion, the potion '
    'might just merge with the armor, causing it to be fully transparent when worn.<BR>Throwing the disguised armor into a source of Purifying Fluid '
    'causes a reaction that removes the disguise effect, and uses the fluid up. The armor used as disguise will be ripped off the other armor and '
    'reappears miraculously near the previously disguised armor.')
L[f'{NS}.lore.disguise.item'] = o('gadomancy.lore.disguise.item')
L[f'{NS}.lore.disguise.none'] = o('gadomancy.lore.disguise.none')

out = f'src/main/resources/assets/{NS}/lang/en_us.json'
os.makedirs(os.path.dirname(out), exist_ok=True)
json.dump(dict(sorted(L.items())), open(out, 'w', encoding='utf-8'), indent=2, ensure_ascii=False)
print(len(L), 'keys')
