# Gadomancy port status

Source: Gadomancy 1.0.7.3 (1.7.10, LGPL, Makeo and the Gadomancy team). Design: `docs/design/g1-design.md` (workspace).

**The port is complete (2026-11-28):** G1-G5 and G6-1 (0.16.0); GP4 (0.17.0, 2026-11-30) closed the last small gaps. What was not ported, and why, is under "Not ported" at the end.
Untested in game: everything from 0.5.0 on (QA chapter `qa_gadomancy`).

## G1-1: skeleton and the Aura Core move (0.1.0)

| Area | Status | Notes |
|---|---|---|
| Mod skeleton | done | `dev.movingcastle.gadomancy`, LGPL-3.0-or-later (`LICENSE`, `COPYING`), generators in `tools/` from Horizons' `genlib.py` |
| Research tab | done | `gadomancy:gadomancy`, after `thaumaturge:infusion`, index 22, formula auram 20, praecantatio 12, ordo 8, machina 5; icon and background are the original's (LGPL) |
| Aura Core | moved from Concilium 0.17.1 | item `gadomancy:aura_core`, component `gadomancy:core_type`, entity `gadomancy:aura_core`, property `gadomancy:blank`; behaviour unchanged (84 vis, 9x9x9 scan over 500 ticks, six primals or blank) |
| Aura Core entry | done | cell (-1,6), parents `thaumaturge:infusion` and `thaumaturge:metallurgy`, hidden and round; stage 0 original page 1, stage 1 original page 3 with the infusion recipe, stages 2-8 the original's page 4 as seven constructs (see below) |
| Core Cleaning entry | done | cell (1,5), parent Aura Core, hidden; the six crucible washes are gated on it; two shapeless "undo" crafting recipes (earth and entropy cores to blank, ungated) as the original's `isUnused()` types, loaded only when Thaumic Concilium is NOT installed (`neoforge:not` + `neoforge:mod_loaded`; user answer 18) |
| Wand exclusion | tag | `gadomancy:no_core_attunement` (empty here; Concilium lists its casting bracelets) replaces the old `instanceof CastingBracelet` |
| Aura Pylon (blocks and logic) | done in 0.2.0 | see "G1-2a" below |
| Pylon visuals, effects | not yet | G1-2b (wisps, trail, orbitals, floating crystal, forming sparkle), G1-3 |

## G1-2a: Aura Pylon and Peak, blocks and logic (0.2.0)

Blocks `gadomancy:aura_pylon` (state `role` none/input/middle/master, `base`) and `gadomancy:pylon_peak` (state `formed`), each with a
block entity; arcane recipes (Pylon ORDER 80 WATER 50 FIRE 50 AIR 50, Peak ORDER 90 FIRE 120 AIR 70) gated on the new entry
`gadomancy:aura_pylon` at (0,9), hidden, parents Aura Core and `thaumaturge:tubes`, unlocked by picking up a FIRE aura core (a flag
the entry's unlock condition waits for). Forming: wand on the peak or a pylon under it, research done, three unformed pylons, 150 vis of
each primal (`payCosts`, crafting), master = top pylon, input = bottom. A formed master is the column's only ticker (scan and pull every
tick while no crystal is held, the input's draw every 16th tick, the burn every 32nd, the effect hook every tick while the input holds
essentia); unformed parts have none. Hook: `aura/AuraEffectDispatch` installed through `AuraEffectHooks.install` (no-op until G1-3).
Client fields (synced) and `clientTick` stubs are in place for G1-2b; nothing moves on the client.

Deviations from the original: see `docs/agents/retro/g1-2a-notes.md` in the workspace (held crystal is data, not an item entity; no
no-clip pull; unforming keeps the other parts; model rotations rounded to 22.5 degrees).

### Page 4 (the seven attunement displays)

The original shows seven alternating 3x2x3 displays (a gold-capped greatwood wand, a crystal cluster, a blank core). The host book draws
blocks only and takes one construct per stage, so each is its own stage (user, 2026-11-26): the cluster is drawn, the construct's cost is
the original's (84 of the primal, or 14 of each for the seventh), and the stage text names the wand and the core. Stages with no
requirements advance by themselves when the entry is opened (the book sends the advance request), so nothing is paid or clicked; the
finished entry lets the reader page back through all stages. The seventh (balanced cluster, original cluster meta 6) draws
`#c:balanced_crystal_clusters` (Horizons' Balanced Crystal Cluster); see "Balanced attunement" below.

### Deviations from the original

- Core Cleaning complexity is 1, not 0 (host range 1-3).
- "concealed" is `hidden`, "special" is `round`; "secondary" has no equivalent.
- The wand exclusion tag; the original had no bracelets.
- Earth and entropy cores are not marked "unused" (Concilium's gems use them). Their undo recipes exist as in the original but load only without Concilium (answer 18); the Core Cleaning page therefore lists the six washes only.
- With Thaumic Horizons the infusion takes four of its Balanced Shards (tag `c:balanced_shards`); without it (`infusion/aura_core_no_horizons`) any four Thaumaturge essentia crystals (USER 2026-12-03, Forbidden Magic's pattern). Gadomancy does not require Horizons.

### Needs in-game testing

QA spec `tools/qa-quests/specs/gadomancy.json` (workspace): the entry's unlock, forming cost and refusal messages, the crystal pull and
getting it back, a jar feeding the column, the block models (render-harness scene `pylon_unformed`).

QA spec `tools/qa-quests/specs/gadomancy.json` (workspace): the tab appears after Infusion, the entries' places, paging the seven
stages, Core Cleaning unlocking the washes, the seventh (balanced) attunement stage and its in-game strike (QA check `core_balanced`), the tab background (the original is 700 px, the host assumes 1024 px).

## G1-3: aura effects (0.4.0)

Built: a burning column applies the aspect effect bound in the data map `gadomancy:aura_effect` (on the aspect registry; the table is in
`docs/AURA_EFFECTS.md`, generated by `tools/gen_g1_effects.py`), through 15 effect types in the code registry `gadomancy:aura_effect_type`
(`aura/effect/`, `registry/GAuraEffects`) and the handler `aura/AuraEffectHandler` (the original's `distributeEffects`). 33 aspect bindings
(32 host aspects plus the tag `#gadomancy:aura/lightning`, which holds Thaumic Additions' ventus), five mob effects (`registry/GMobEffects`:
Mining Luck, Vis Affinity, Golem Buff, Achromatic, Eldritch), Achromatic sync and render (`network/AchromaticPayload`,
`client/AchromaticClient`), effect icons, and per-effect research: hidden entries `gadomancy:aura/<aspect>`, completed by standing in range
(`aura/AuraResearch`), laid out in a six-wide block from (3, 8) right of the new entry Aura Effects (1, 10).
Unbound tags (eight, user decisions 1a and Q4a): iter, fames, sano, perfodio, venenum, pannus, arbor, limus (JSON ready in `docs/AURA_EFFECTS.md`).
Unbound by data: the tags `#gadomancy:aura/lightning` and `#gadomancy:aura/crop_tiles` (optional members).

Decided changes from the original (user, 2026-11-27, `docs/design/g1-3-decisions.md`):
- **Q1** Golem Buff applies speed +40%, max health +50%, attack damage +100% (`GMobEffects.GOLEM_BUFF_APPLIES = true`); the original applies
  nothing (`PotionBuffGolem.java:31-50`).
- **Q2** Lux denies spawns only in the pylon's own dimension (`DenySpawnsEffect.PER_DIMENSION = true`); the original reaches every dimension.
- **Q3** The effect entries' layout (`gen_g1_effects.py` `GRID_*`). **Q4** limus and arbor stay unbound.

Recorded host mappings (no gameplay difference): herba's scheduled tick is today's `randomTick` (run at once); infused crops through the tag
`#gadomancy:aura/crop_tiles`; exanimis' regeneration never takes on undead (as 1.7.10); alienis adds the champion trait the way the host picks
one (`markRolled` + `MobTraits.add`); vitium fibres through `TaintApi.spreadFibres`, biome through `taintColumn`; the Aura Effects icon is the
host's auram image; exanimis' spawn check uses `getWalkTargetValue` instead of the placement rules.

Tests: batch `gadomancy_g1` 35 of 35 (`GadomancyEffectTests` adds 11). Look: render-harness `pylon_effect_vitreus`: the body goes see-through,
the iron armour stays opaque (not fixed).

Needs in-game testing: feel and rates of every effect; Achromatic look and arrows; the research notice and entries; lux spawn denial in a cave;
the infused-grain path. QA draft `tools/qa-quests/specs/gadomancy_g1_3.draft.json` (13 checks) in the workspace.
Concilium's seven sin effects are built by its lane on this table (spec in `docs/agents/retro/g1-3-notes.md`).

## G1-2 (2a + 2b together): Aura Pylon visuals, held crystal, breaking (0.3.0)

- Held crystal is an entity (entity/PylonCrystalEntity, original EntityPermNoClipItem): pinned under the peak, pickup delay 60, informs the master; the master clears the column after 9 silent ticks.
- Breaking any part breaks every other part and drops each as its item; extra pylons below the three pop off when forming; unformable click is silent; scan box is the original.
- Visuals (client only): wisps, essentia trail, orbitals, forming burst, crystal rays.
- Wand costs use the original arithmetic (aura/VisCost).
- Open for the user: the original pull never passed walls (see docs/agents/retro/g1-2b-notes.md); not built.
- Tests: batch gadomancy_g1 22 of 22. QA: gadomancy.json.

## Balanced attunement (0.5.0)

- Decided (user 2026-11-27, `docs/design/g1-balanced-cluster-decisions.md`): a wand struck on any block in `#c:balanced_crystal_clusters` with a blank core nearby pays 14 vis of each primal and starts a core with 10 of each primal (no new core type; the surroundings pick the primal). Primal case unchanged (84 vis, 60).
- Built against the tag only: `aura/AuraCores.BALANCED_CLUSTERS`; Gadomancy ships no tag entries. The block is Horizons' `thaumichorizons:balanced_crystal_cluster` (Horizons 0.11.7 and later; without Horizons the tag is empty and the stage is cost only). Research Aura Core stage 8 draws `#c:balanced_crystal_clusters` and says the cluster comes from Thaumic Horizons.
- Tests: `GadomancyCoreTests` balanced_cluster_attunes, balanced_cluster_needs_vis, primal_cluster_still_starts_at_60, on the real Horizons block (the test-only amethyst tag is gone). Batch `gadomancy_` 46 of 46, RESULT PASS.

## G2-1: golems (0.5.0)

- Built (`docs/design/g2-decisions.md`, all answers (a)): material `gadomancy:silverwood` on the host `GolemMaterial` registry (`registry/GGolems`; health 6, armour 4, damage 1, trait light, research `gadomancy:golem_silverwood`, texture the host silverwood planks, base component the new Silverwood Golem Frame). Frame item and infusion (the original ring, instability 7 -> 3). Runic Golem Girdle item, infusion (fancy belt + 2 salis mundus, instability 5 -> 2), the host accessory binding (data map `thaumaturge:golem_accessory`) and the shield (`golem/RunicGolemShield`, `golem/GolemShieldEvents`). Entries Silverwood Golems, Golemic Shielding, Golem Core: Bodyguard and Golem Core: Break (the last two are information only). Generator `tools/gen_g2_golems.py`.
- Shield: state = last discharge game tick (no per-tick work); 0.02 per tick; limit max health (silverwood) or max health / 2.6; whole points absorb first, the rest passes; hook `LivingIncomingDamageEvent` (the original's pre-armour hurt event). A newly fitted girdle starts empty.
- User-chosen deviations: Q2 no upgrade count (the page's line and sentence removed, one sentence on the larger shield instead); Q5 the shield skips drowning, wither, falling out of the world and starvation (the code absorbed everything); Q6 no Bodyguard item (the entry explains the Golemancer's Bell and the Aggression Module).
- Host-forced deviations: Golemic Shielding research complexity 4 -> 3 (the host codec accepts 1-3; 4 stops the server loading);
  the Silverwood page's "Carry Limit: 8" line removed (host golems have no carry stat; same rule as Q2).
- Mappings: knowledge fragment -> `curio_knowledge`; centre of the girdle infusion `girdle_fancy` (the host has no runic girdle item); FLESH note aspect -> victus. Worn render of the girdle: `client/GolemGirdleRenderer` + `tools/gen_g2_girdle.py` (Fable; harness shots `golem_runic_girdle`, `golem_silverwood_front`); the Armoured addon hides most of it.
- Tests: batch `gadomancy_g2` 11 tests; `gadomancy_` 46 of 46 PASS.
- Needs in-game testing: build a silverwood golem at the golem builder from frames; fit the girdle and watch the shield flash; the girdle's tint; the research pages.

## G3-1: sticky jars and the mirrored jar (0.6.0)

- Built (`docs/design/g3-decisions.md` Q1 a, Q2 a): the **sticky jar** (the sticky twins of the host's warded jar and void jar and of our mirrored jar: `gadomancy:sticky_jar_normal`, `sticky_jar_void`, `sticky_jar_mirrored`, block state `facing` = the face the jar hangs from, DOWN standing) and the **mirrored jar** (`gadomancy:mirrored_jar`, network id in the block entity and the `gadomancy:network_id` item component). One block class `jar/GadoJarBlock` (extends the host's `AbstractBlockJar`) and one block entity `jar/GadoJarEntity` (extends `AbstractBlockEntityJar`) with a `JarKind` (normal, void, mirrored); the host's face rules (hard-wired to UP) are overridden so the jar's lid is the face opposite the one it hangs from, the host's private self-fill is copied for that face, the host void jar's two rules (final class) are copied behind `kind == VOID`. `jar/JarOrientation` is the one rotation table (blockstate JSON, shapes, tube port, the renderer's turn); the blockstate JSON comes from `tools/gen_g3_jars.py` and a test compares the two.
- Placing and the mark: a data component `gadomancy:sticky` on a host jar item or our mirrored jar item makes it place the sticky twin (`jar/JarEvents`, NeoForge's `UseItemOnBlockEvent` in the `ITEM_AFTER_BLOCK` phase runs the twin item's own `useOn` on the same context: contents, label and network id are applied by vanilla's component path). Breaking a sticky twin drops the plain jar item with the mark (loot table `copy_components` + `set_components`). The recipe is a shaped arcane recipe subclass (`jar/StickyJarRecipe`, type `gadomancy:arcane_sticky_jar`): a stickable jar over a slimeball, keeps the jar's components, refuses an already marked jar. Research `gadomancy:sticky_jar` (-5,-5) and `gadomancy:mirrored_jar` (-4,-3).
- Mirrored networks (`jar/MirrorNetworks`): in-memory id -> loaded jars (join on load, leave on unload or removal, no saved table), any number of jars, any dimensions while loaded. The original's pass (fullest against emptiest, same aspect, differ by more than 1) with 4 essentia per 3 ticks, clamped to half the gap; a pass is queued only when a member's contents change, so an even network costs nothing. A jar of another aspect blocks the pair when it is the emptiest or the fullest (the original's behaviour).
- Renderers: the standing mirrored jar uses the host's `JarRenderer` registered directly in `GClient.renderers`. The three sticky block entity types have NO renderer yet (the look pass): `GClient.renderers` carries the TODO, `JarOrientation` the turn.
- Tests: `GadomancyJarTests` (batch `gadomancy_g3`).
- Needs in-game testing: the QA checks "Sticky jars" and "Mirrored jars" (after the look pass).

## G3-2: arcane dropper and arcane packager (0.7.0)

- Built (`docs/design/g3-decisions.md` Q8 a): the **Arcane Dropper** (`dropper/`: the 3x3x3 box two blocks in front of the open face as an item handler on its three flat faces, ten empty slots that drop at the open face, comparator, wand-hover outline, hand-over to a crucible as its online owner) and the **Arcane Packager** (`packager/`: nine slots, leather, string, output; fabrico-only store of 8 on the top face; leather+string or 4 fabrico per package; redstone rising edge and auto-start; disguise as the host loot bag; overpressure explosion for nested packages and over 65 536 bytes; menu and screen of the original) with four package items.
- Crucible hand-over: the host's `attemptSmelt` loop takes about half a stack per call (its index and count move together), so the dropper calls
  again while the crucible keeps taking; a whole stack goes in as a thrown stack would (lane review fix, tested with a stack of 4).
- Renderers are the chief's (the packager's piston and the dropper's bellows): `GClient.renderers` carries the TODO; the static models leave the piston out.
- Tests: `GadomancyLogisticsTests` (batch `gadomancy_g32`, 21); batch `gadomancy_` 84 of 84 PASS.
- Needs in-game testing: the QA checks Arcane Dropper, Arcane Dropper over a crucible, Arcane Packager, Arcane Packages. Notes: `docs/agents/retro/g3-2-notes.md` (workspace).

## G3-E1: essentia golems, the Alchemy Seals (0.8.0)

- Built (`docs/design/g3-golems-decisions.md`, all answers (a)): Control Seal: Essentia Draw and Essentia Fill (`registry/GSeals`, items `seal_essentia_draw` and `seal_essentia_fill`, no filter slot, no required traits), the essentia a golem carries (`golem/CarriedEssentia`, a NeoForge data attachment `registry/GAttachments`, saved with the golem, synced by NeoForge, lost with the golem), the carry table (`golem/EssentiaCarry`: wood 16, clay and silverwood 31, brass 62, iron, thaumium and void 125, unknown 31; hauler adds 16 / 31 / 62), the sources and targets (`golem/EssentiaSpots`: jars, conduits that release on the sealed face, alembic stack: of the alembics up to 5 above, gaps allowed, the fullest first (the original's `AIEssentiaGather`, lane review); Fill: a sealed jar plus every connected jar, flood fill capped at 64, the original's seven tiers, or a conduit that receives and pulls the aspect), the behaviours `golem/EssentiaDrawBehavior` and `EssentiaFillBehavior`, and the carried jar held in the golem's hands: an optional client mixin `mixin/client/GolemRendererMixin` (RETURN of the host's private static `GolemRenderer.build`) gives the host render state `holdingItem`, `heldItem` (the filled jar) and `heldItemIsBlock` when the main hand is empty, so the host raises the arms and draws the jar; `client/GolemCarryRenderer` builds the jar stack (cached by aspect and fill) and draws it itself only as the fallback when the mixin does not apply. Mixin config `gadomancy.client.mixins.json` (client, not required, defaultRequire 0). Research `gadomancy:alchemy_seals` (4,-1), two infusions (the host Empty / Store seal in the centre, a warded jar and 3 glass bottles; praecantatio, aqua, motus 15; instability 2). Generator `tools/gen_g3_golems.py`.
- Host facts that differed from the brief: NeoForge 21.1.265 attachments DO sync (`AttachmentType.Builder.sync(StreamCodec)`, initial sync on tracking and on `removeData`), so there is no payload of ours; the host `SealPlacements.CONTAINER` means item handlers only, so the seals have their own placement rules; the host `Task` has no delay, so the original's one-second pause after finding a source is the 20-tick scan period only; the host golem renderer is a plain `EntityRenderer` (no living-render event or layers), so the carried jar is drawn from `RenderLevelStageEvent` AFTER_ENTITIES.
- Tests: `GadomancyGolemEssentiaTests` (batch `gadomancy_golem_essentia`, 10); QA checks Essentia Draw and Essentia Fill in `tools/qa-quests/specs/gadomancy.json`.
- Look pass (chief, 2026-11-27): the carry pose through the mixin above; seal icons on the host `seal_blank` disc with our gold arrow and aqua drop, animated (author permission, root `CLAUDE.md`; credit in `CREDITS.md`).
- Needs in-game testing: the two QA checks (a golem moving essentia between jars, the connected jars and their order, the carried jar).

## G3-3: Essentia Condenser and Element of Darkness (0.9.0)

Block `gadomancy:essentia_condenser` (state `part` none/bottom/middle/top, block entity on every part; only the formed master ticks), item `gadomancy:element_of_darkness`.
Forming: wand on an unformed condenser, research `gadomancy:essentia_condenser` (hidden, cell (-4,7), unlocked by picking up a water aura core), three stacked unformed ones, aqua 140 terra 80 aer 150 ordo 20 perditio 140. Storage 800 + 1400 x size per aspect (size 0..8, user Q3 a). The middle block is the only I/O: conduit on N/S/E/W (receives, pull any 16, never connects or releases) and an aspect source on every side for the infusion matrix and mirrors. Master pulls 1 essentia per 10 ticks from the original six slabs (range 5) from sources whose total is at most its own. Elements on an ancient pedestal in the 7 x 7 at its level are consumed in 400 ticks (size + 1). Enlarged cores pull entities (both sides). Breaking any part: the other two parts explode (power 2, no block damage, 20 flux spots each; the original's explosion of the broken part itself is dead code) and vanish without drops, contents are lost, and one host Taint Seed entity is spawned when it held essentia (user answer to g3-3 Q1 a). Chief hooks: block events `EVENT_FORMED` = 1 and `EVENT_ABSORB` = 2 on the master, and `EssentiaCondenserEntity.absorbCode()` (synced). Effects (chief, 2026-11-27): `client/CondenserRenderer` = the void orb (original FXVortex sizes, turn and shake; our own texture), `client/CondenserFx` = lightning by size odds (host bolt: a glowing violet line, where TC4 type 5 had a black core an additive bolt cannot show), debris crumbs (ray walked in quarter blocks, skipping the column; the original skipped only its source block), two held-aspect trails cycling every 20 ticks, the absorb crumbs and sparkles above the pedestal, the dropped Element's bolt; the Element icon tinted black (original render colour 0). Judged against the source: no original reference shots of the compressor were on disk.
Generator `tools/gen_g3_condenser.py` (models from the Techne boxes: master = lower frame copy, top = upper copy, middle empty). Tests `GadomancyCondenserTests` (batch `gadomancy_condenser`). Not done here: the void orb, lightning, vortex particles, absorb animation, the Element's dropped lightning and black tint (chief).

## G3-4: Infusion Claw and Book of Knowledge (0.10.0)

Brief `docs/agents/briefs/g3-4-claw-book.md`; builder notes `docs/agents/retro/g3-4-notes.md` (workspace).

- **Infusion Claw** (`claw/`, `api/`): block `gadomancy:infusion_claw`, menu `gadomancy:infusion_claw` (one wand slot, the "Keep useable wand" box; original GUI sheet), owner = placer or first right-click. A rising edge on a redstone signal (previous state seeded on the first server tick, not saved) starts a 440-tick run (block event 0 to clients); the click is at tick 290, on the block below, by a fixed fake player (`[gadomancy:claw]`) holding the wand and knowing the owner's research (online owner: copied from the live player; offline: `playerdata/<uuid>.dat`, `neoforge:attachments` -> `thaumaturge:knowledge`, cached until the owner is online). Vis: the wand needs 250 centivis of each primal after the cap modifier; the spend is 50 + 50 x rand(5) per primal (`aura/VisCost`), before the click. Instability (`ClawInstability`, the original formula on host wand parts) lowers the matrix's stability only when the click took it from idle to crafting (accessor mixin `mixin/InfusionMatrixAccessor`, config `gadomancy.mixins.json`, required). Item handler: any face but the bottom, nothing while running, extraction blocked while locked and the wand holds the vis gate. Comparator: the target's value (matrix: 15 while crafting), re-read every 20 ticks. Open target list: `api/ClawTarget` + `api/ClawTargets.register` (the matrix is registered first).
- **Book of Knowledge** (`book/`): block `gadomancy:knowledge_book`, places only on the top of an arcane pedestal with air above, breaks with one drop when either goes. Takes in an incomplete research note dropped within 8.5 blocks (search every 10 ticks; the original's pull), holds it as a `HeldNoteEntity`; work set = the entry's note aspects, each `max(10, amount x 4)`; cognitio from any aspect source within range 4 (`condenser/AspectSourceScan`, shared with the condenser), 150 ticks per aspect; roll `1 / (max(0, 200 - S) + 100)` per tick, S = enchanting power in the 9 x 9 x 7 box + 2 per Book of Knowledge. Completion turns the note into the host's complete note (still hovering). Comparator 0 / 1 / 15. A click opens the Thaumonomicon (client). Block event 4 = finished. Chief hooks: `isResearchingWithCognitio()` (synced), the empty block model.
- Decisions (user, 2026-11-27, `docs/design/g3-4-decisions.md`, all a): Q1 claw focus `focus_3`, Q2 golem core `seal_use`, Q3 enchanting power + 2 per book, Q4 claw complexity 3 (the original's 5 is outside the host's 1..3), Q5 GOGGLES parent `base_artifice`.
- Tests: `GadomancyClawTests` (batch `gadomancy_claw`, 9), `GadomancyBookTests` (batch `gadomancy_book`, 5). Generator `tools/gen_g3_claw_book.py`.
- Look (chief, 2026-11-27): `client/ClawRenderer` (the 440-tick motion of the nine plates, zaps, our own primal orb), `client/KnowledgeBookRenderer`, `KnowledgeBookItemRenderer`, `BookFx` (runes, sparkle on event 4); seven deviations listed in the workspace `g3-4-notes.md`.
- Needs in-game testing (QA checks `infusion_claw`, `infusion_claw_owner`, `knowledge_book`): the claw GUI, a real redstone pulse and craft with an online and an offline owner, hopper I/O, the run's motion and zaps; the book's pull, research with and without cognitio, shelves, the floating book and its sounds.


## G4-1: Enervation Field Emitter (0.11.0)

Brief `docs/agents/briefs/g4-1-emitter.md`; builder notes `docs/agents/retro/g4-1-notes.md` (workspace). Decisions `docs/design/g4-decisions.md` (user, 2026-11-27, Q4 a and Q10 a).

- **Block** `gadomancy:enervation_emitter` (`emitter/`): `FACING` (toward the placer), `POWERED` (the lit texture while the redstone power is above 0), `RANGE` 0..15 (the field's current half-size: light = range, comparator = range; the block entity moves it, so the state is the one place it lives). Strength 3, resistance 25, pickaxe. Block entity `EnervationEmitterEntity` extends the host's jar entity (as the packager): ordo only, holds 8, takes essentia on the **bottom** face only (tube or a host jar below, 1 per 5 ticks while below 8, twice the base suction), nothing leaves it. The original has **no redstone output** (only the comparator), so neither has this block.
- **Range** every 15 ticks (`cycle()`, the original line by line): power = the strongest neighbour signal (at most 15); while range <= power and power > 0 it spends 1 ordo, and below the power it grows by 1 and rests (16 - range) cycles; without power or ordo it shrinks by 1. About 100 s to full, upkeep 1 ordo per 15 ticks while powered.
- **Zone** (`EmitterZones`, a per-level set of loaded emitters; `EmitterGuards`): the box x - range .. x + range around the block's coordinates (the original's; range 0 protects nothing). Explosions with their centre, or their direct source entity, in a zone keep their damage and break no blocks; creepers in a zone have their fuse reset every tick (`mixin/CreeperAccessor`, the required common mixin config); non-player non-boss entities cannot ender-teleport there (`EntityTeleportEvent.EnderEntity`); mob griefing is denied to non-player entities there (`EntityMobGriefingEvent`). Ender pearls (another event class), fire, fluids and players' own block breaking are untouched.
- Recipe `W N W / P J P / G R G` (weakness or long weakness, yellow nitor, essentia tube, warded jar, greatwood planks, redstone), ordo 120 terra 120; research `gadomancy:enervation_emitter` (hidden, cell (-6,-2), complexity 2, parent `sticky_jar`). The model is converted from the original Techne model (`tools/gen_g4_emitter.py`, the shared conversion now in `tools/techne.py`) with the host's jar at scale 0.4 inside.
- Tests `GadomancyEmitterTests` (batches `gadomancy_emitter`, `_explosion`, `_creeper`, `_events`). Look (chief): `client/EmitterFx` (green wisps from the jar and on mobs in the field) and, in 0.14.1, `client/EmitterRenderer` (the ordo in the small jar, as the original's jar renderer at scale 0.4; harness scene `emitter_jar_levels`).
- Needs in-game testing (QA check `enervation_emitter`): the ramp with a real redstone signal, a lit creeper in the field, TNT, an enderman, the comparator, the model beside the original's.

### G4-1 deviations from the original (checked against the source at the G4 close-out, 2026-11-27)

- Explosions in a zone are cancelled and fired again with no block interaction (the original emptied the affected-block list in its
  detonate handler); their damage stays. Wind-charge style explosions (TRIGGER_BLOCK) are left alone.
- The entity test uses the entity's real box. The original (`TileBlockProtector.isSpotProtected`, `addCoord(posX, posY, posZ)`) stretched
  the box by the entity's own world coordinates, so far from the origin it matched entities nowhere near the field: a bug, fixed.
- The creeper fuse is reset every tick (the original's rest cycles skipped one tick in 15); mob griefing is refused for every
  `EntityMobGriefingEvent` in a zone (the original only while a living entity was updating).
- The four prongs' two-axis tilts are rounded to one axis and 20 degrees to 22.5 (block model limits).
- Kept as the original, though they look odd: no redstone output (only light and comparator = range); the zone box is centred on the block's
  lower north-west corner, so it reaches `range` blocks west, down and north of the emitter and `range - 1` east, up and south.

## G4-2: Node Manipulator (0.12.0)

Brief `docs/agents/briefs/g4-2-manipulator.md`; builder notes `docs/agents/retro/g4-2-notes.md` (workspace). Decisions `docs/design/g4-decisions.md` (user, 2026-11-27, Q3 a free node, Q9 a recharge pedestal for the compound recharge focus).

- **Blocks** (`manipulator/`): `node_manipulator` (state `FORMED` only; block entity `NodeManipulatorEntity`; a ticker only while formed; model = the host's recharge pedestal model with the original's `manipulator_top/side/bot` textures), `randomization_focus` (no block entity, as the original's tile that never updates; four Techne parts converted by `tools/gen_g4_manipulator.py`; sets only on a manipulator, drops itself when it goes, forwards clicks), `manipulator_pillar` (FACING, drawn with our own pillar mesh and the adapted Gadomancy pillar texture, leans inward) and `manipulator_pillar_top` (invisible). Strength 3, resistance 25, pickaxe; the pillar parts drop the ancient pedestal and the ancient stone and have no item.
- **Pattern** (`ManipulatorPattern`, offsets from the manipulator): focus (0,1,0), a free host node (0,2,0) (the node block, not energized, not being jarred, not the jar node), ancient pedestals at the corners with ancient stone above. Forming (`ManipulatorForming`): a wand struck on the manipulator or the focus, research `gadomancy:node_manipulator`, 100 vis of each primal through `VisCost`, then the eight blocks swap. Every tick while formed the pattern is checked; a miss, a removed manipulator or a broken part unforms it (stand-ins back, wand dropped, work cleared).
- **Run** (`NodeManipulatorEntity`): one wand slot (formed only, hoppers too); per tick one drain step of 100 centivis of a shuffled primal below the cap 120; work starts at 70 of each; 300 work ticks; then results are drawn until one applies (`ManipulationResults`: break compounds 4, combine 5, increase modifier 4, decrease modifier 5, switch type 2, apply growing 1 (G4-3), gain primal 3), negatives kept only with `nextInt(100) >= round(percChance / 5)`.
- Effects: one payload `ManipulatorFxPayload` to players within 32 blocks and the empty hooks in `client/ManipulatorFx` (chief). The held wand floats over the pedestal (`NodeManipulatorRenderer`).
- Tests `GadomancyManipulatorTests` (batch `gadomancy_manip`). Generator `tools/gen_g4_manipulator.py`.
- Needs in-game testing (QA check `node_manipulator`): forming with a real wand click, the wand in the slot, a whole run with a real node, the pillars' lean and look, unforming by breaking a pillar.

### G4-2 deviations from the original (checked against the source at the G4 close-out, 2026-11-27)

- Combine with exactly two base aspects: the original combined the base, then the stock using the *changed* base's first two aspects (the
  wrong pair, or an index error when both amounts were equal). Ported as intended: the same pair in both lists.
- After any result the stock is cut down to the base (the host's invariant; TC4 allowed a stock above its base).
- Any removal of the manipulator unforms the set (the original's per-tick check caught missing pillars, but the manipulator itself only
  through a player's `BreakEvent`, so an explosion left orphan pillars).
- Forming with too little vis says so and consumes the click (as our pylon); the original returned silently.
- The wand slot takes wands only (the original's pedestal also took vis amulets, which the manipulator ignored).
- A free node is the host's plain node block only: a node in a silverwood log is not accepted.
- Where TC4 would store an aspect of amount 0 the host refuses it, so an aspect count can differ by one in that edge case.
- The result draw gives up after 5000 tries (the original had no limit; never reached by a real node).
- The pillar top's selection box sits in its own block; `FORMED` is a block state, not a tile flag (no visible change).
- Art: `manipulator_bot.png` is Thaumcraft 4 art and is not shipped (the base uses the host's pedestal stone); the pillars are our own mesh
  with the adapted Gadomancy texture (user review).

## G4-3: Growing nodes (0.13.0, reworked 0.13.1)

Brief `docs/agents/briefs/g4-3-growing-nodes.md`; builder notes `docs/agents/retro/g4-3-notes.md` (workspace). Decisions `docs/design/g4-decisions.md` (user, 2026-11-27: Q1 a, **Q2 (c, reversed from b; 0.13.1)**, Q3 a, Q4 a, Q5 a).

- **State** (`growing/`): a data attachment `gadomancy:growing` (`GrowingState`: per-aspect saturation, happiness, last fed and its streak, saturated for good) on the host's node block entity; having it is what makes a node growing. Saved with the block entity, synced to clients as a marker (`GrowingNodes.isGrowing` on both sides). A saved list of the growing nodes' positions per level (`GrowingNodes.GrowingList`) is ticked by one level tick, only for loaded entries whose block entity still is a node with the attachment; a level with none costs a map lookup. No mixin. The original's save bug (last-fed read and written under two keys) is fixed.
- **Each tick** (the original's order): the running vortex explosion; the vortex (aspect orbs, then items, then wisps, within 15: pulled by `(1 - d/15)^2`, eaten within 0.5, a depleted entry refilled first, else accepted with chance `1 - saturation / 110` and the base grows by 1); predation (a probe within 7 locks on to a **free host node** no larger than itself, every 3rd tick it drains 1 of a random aspect as an orb that flies to it, an emptied node is removed); every 8th tick the zaps (2 / 5 / 8 / 12 magic damage by happiness, chance `happiness / 160000` per entity within 6; not creative, spectator or peaceful).
- **Vortex explosion** (`VortexExplosion`): happiness over 400 starts a 30 s explosion (phase 0: 4 magic damage 1 in 16 per tick within 6; phase 1: 10 block-removal tries a tick in a cube growing 3 to 9, three taint bursts, then the base aspects each 1 in 4 vanish else halve, the stock halves). Held in memory only, as the original's. The removal spares warded blocks (Q4 a), unbreakable blocks, hardness-0 blocks and node blocks; the bursts are ordinary level explosions (the Enervation field's guard stops their block damage, not the removal).
- **Manipulator**: apply growing is the original's `affect` (it reports "was growing already", so the first application re-rolls and a second result lands on the node too); switch type never turns a growing node hungry.
- **Research** (`gen_g4_growing.py`): `growing`, `growing_growth`, `growing_attack`, `growing_aggression` are given when witnessed (radius 12 / 6 / 16 / 6, parents needed; they wait on a flag nothing raises, so they cannot be bought), `growing_growthclue` is bought normally (complexity 2, warp 3).
- **Jar** (Q5 a, no mixin): the host ritual's jar keeps the state (the level tick carries it to the jar's block entity), a broken jar drops the item with a `gadomancy:growing_node` component, the placed item and a wand click on a placed jar bring it back (`UseItemOnBlockEvent`, `BlockDropsEvent`).
- Effects: one payload `GrowingNodeFxPayload` to players within 32 and the empty hooks in `client/GrowingNodeFx` (the chief, `docs/consults/gadomancy-g4-3-growing-node-fx.md`); no 1.5x render yet. `/gadomancy growing <pos> [clear]` (operators) stages a growing node for tests, the QA book and render scenes.
- Q2 (c): original code; research text reworded (text deviation, see below). Food of any aspect, primal or compound, is pulled and eaten. Gains are the original's: orb 0.7, wisp 0.8, mana bean 1.4, crystal essence 1.4; x1.4 for a primal aspect, x1.0 for a compound; +0.4 to the gain when the same aspect is fed again.
- Text deviation (Q2 c): six sentences of the Growing Behavior and Secrets of growth pages reworded in `tools/gen_lang.py` (`GROW_TEXT`) so they describe the code: no Ethereal Essence (host items named instead: Aspect Orbs, Vis Crystals, primal crystals), "only accepts pure aspects" -> "favors pure aspects", and beans and crystals sate the node quickly. Old and new wording in the workspace `docs/agents/retro/g4-3-notes.md` ("Text after Q2 (c)"); the original lang file is untouched.
- Host gaps: the host has no wisp-essence item (original gain 1.2); vis crystals and essentia crystals both stand for the original's crystal essence (1.4); a mana bean with no aspect yet (or an orb or wisp with none) is neither pulled nor eaten, where the original would eat and waste it.
- Tests `GadomancyGrowingTests` (batch `gadomancy_grow`), `GadomancyGrowingExplosionTests` (`gadomancy_grow_boom_a`, `_b`). Needs in-game testing (QA checks `growing_node`, `growing_node_jar`): a real stream of food, predation and zaps in a world, the jar by the real ritual, the explosion's look, multiplayer sync of the marker.

### G4-3 deviations from the original (checked against the source at the G4 close-out, 2026-11-27)

- Research text: six sentences of the growing pages reworded to match the code (Q2 c; see above).
- The original's save bug (last-fed aspect written and read under two keys) is fixed.
- The vortex explosion's block removal also spares warded blocks (Q4 a), unbreakable blocks and every host node block (the original spared
  only its node block); hardness `> 0 && <= 50` as the original.
- Prey is a free host node block only (silverwood node logs are never prey); a prey that becomes energized or jarring is let go.
- Zaps and the explosion's damage skip spectators and invulnerable entities, as well as creative players.
- Food with no aspect yet (an unassigned mana bean) is left alone, not eaten and wasted; the host has no wisp-essence item; vis crystals and
  primal crystals stand for crystal essence.
- The vortex moves entities on the server only (clients see the motion by entity sync).
- Added: `/gadomancy growing <pos> [clear]` (operators) for staging.
- Host behaviour, not ours: growth made while a growing node is energized is lost when it reverts. Kept as the original: the explosion in
  progress, the predation lock and the tick counter are not saved.

## G4-4: Gate of the Voidwalkers (0.14.0)

Brief `docs/agents/briefs/g4-4-gate.md`; builder notes `docs/agents/retro/g4-4-notes.md` (workspace). Decisions `docs/design/g4-decisions.md` (user, 2026-11-27: Q6 a, Q7 a, Q8 a, Q9 a).

- **Second mode** of the node manipulator (`ManipulatorMode.E_PORTAL_CREATOR`: forms for 150 of each primal, drains to 150, starts at 120, 400 ticks). The focus on top decides the mode: the new `redirection_focus` (a twin of the randomization focus, Gadomancy's `manipulation_focus_3.png`) makes the gate. The pedestal scan (`PedestalScan`, original `checkEldritchEyes`): four host ancient pedestals within x/z 8, y -5 to +10, one per column, the eight pattern corners left out; the four found are cached and re-checked per tick, a rescan only on a failure.
- **Run** (`NodeManipulatorEntity.gateTick`): every tick the four pedestals must hold eldritch eyes; missing past work tick 1 clears the run (vis lost), at tick 0 or 1 it stalls. At tick 400 (`schedulePortalCreation`): the host labyrinth is opened first (`LabyrinthHelper.open`); if it cannot be (cap, no Outer Lands, labyrinths off) the run fizzles (eyes and node stay, vis lost, action-bar message within 16 blocks); else the eyes go, the node becomes the host eldritch portal linked into the maze, and the gate is recorded.
- **One passage** (`GatePortals`, a saved list on the overworld; NeoForge `EntityTravelToDimensionEvent`): a player heading to the Outer Lands through a recorded gate is cancelled (and the host's pending transit released) without the research or at a used gate; otherwise the gate is marked used and the portal block removed. Leaving the Outer Lands asks each used gate's maze to retire (`LabyrinthService.unlink`: conquered mazes only) and drops spent records.
- **Recipes and research**: infusion for the redirection focus (centre the host recharge pedestal); entry `e_portal_creator` at (-10, 0), parents `node_manipulator` and the host's `oculus`, shows the host's `pedestal_ancient` recipe. **Ancient Stones** (the original's off-by-default option) is a built-in data pack `resourcepacks/ancient_stones` (`AncientStonesPack`, off by default; enable in world creation or `/datapack enable "mod/gadomancy:resourcepacks/ancient_stones"`; a running world may need a restart for the entry).
- Effects: `ManipulatorFxPayload` kinds `GATE_PULSE`, `GATE_BOLT_PILLAR`, `GATE_BOLT_PEDESTAL`, `GATE_EYES`, `GATE_FIZZLE` and the empty hooks in `client/ManipulatorFx` (the chief). `/gadomancy gate <pos> run` (operators) stages a 400-tick run that ends without opening a labyrinth.
- Tests `GadomancyGateTests` (batch `gadomancy_gate`). Generator `tools/gen_g4_gate.py`. Not testable headless: the passage (GameTest cannot change dimensions), opening a real labyrinth (the test server has no Outer Lands: the fizzle branch runs), the pack being off in a new world. QA check `gate_of_the_voidwalkers`.

### G4-4 deviations from the original (checked against the source at the G4 close-out, 2026-11-27)

- Where the gate leads (Q6 a, Q7 a): the host's labyrinth in the Outer Lands through the host's eldritch portal, one passage per gate; the
  original placed its own portal block (`blockAdditionalEldrichPortal`) leading to TC4's Outer Lands. No labyrinth to open (cap, no Outer Lands, labyrinths switched off in the
  host config) = the run fizzles: eyes and node kept, vis lost.
- The scan leaves out the eight pattern corners (in the original the corners were pillar blocks, not the scanned pedestal); the four found
  pedestals are cached and kept while valid, so a pedestal added earlier in the scan order does not displace them.
- A gate stalled at work tick 0-1 with an eye missing rechecks once per 20 ticks, not every tick (cost; an eye placed is noticed up to 1 s late).
- A used gate refuses travel even after its block has gone; an unused gate whose portal was broken leaves its maze open until the host
  retires it (the host has a maze cap; the original had none).
- The entry's multiblock page cannot show the four pedestals (3x3x3 page): its text says so.
- Ancient Stones (the original's off-by-default config) is a built-in data pack, off by default.
- Open: the node-to-pedestal bolt's end point. The original ends it at `(m + 0.5 - rel.x, m.y + 1.5 + rel.y, m + 0.5 - rel.z)`, `rel` =
  manipulator minus pedestal (y not negated, so a pedestal below gets a bolt ending above it); ours ends at the pedestal's eye
  (provisional, the user is asked through the chief).

## G5-1: the Ethereal Familiar core (0.15.0)

Brief `docs/agents/briefs/g5-1.md`; builder notes `docs/agents/retro/g5-1-notes.md` (workspace). Decisions `docs/design/g5-decisions.md` (user, 2026-11-27: Q2 b, Q5 b, Q6 b).

- **Item** `gadomancy:ethereal_familiar` (stack 1, EPIC): a Curios necklace; the aspect and the augment levels are the components `familiar_aspect` and `familiar_augments`; `FamiliarAugment` (seven augments, costs per level, conflicts, element precondition, `canAdd` for G5-2's recipe). Equipping needs the research `gadomancy:ethereal_familiar` (the entry itself comes with G5-2); unequipping is always allowed. The tooltip shows the aspect and the augments (Roman numerals) under Shift. The creative tab lists the original's five variants.
- **Combat** (`FamiliarController`, the original's `FamiliarController.java:47-317`): one controller per wearer, driven from `curioTick` on the server for the wearer's first familiar only. Range cube, 32-tick cooldown, 1.0 damage and the per-level numbers as the original; the elements (knock-back, fire, poison and hunger (Wither until 0.16.3, fixed after the Oculifelis port audit), weakness and slowness), Enervation III strikes three; vis from the wands in the main inventory (last slot down), checked before an attack and paid one hit in three, creative pays nothing, a plain familiar never pays. The placeholder bolt and zap use the host's own effect and sound; the wisp and the bolt's origin are the chief's look work.
- **Runic shielding (Q5 b)**: excluded by data: the familiar is not in the `curios:necklace` tag (which the host's `runic_shieldable` holds) and a Curios slot validator (`data/gadomancy/curios/slots/necklace.json`, `gadomancy:familiar`) admits it to the necklace slot. No mixin. On the host-update watch list (a host change to how the tag is read, or to Curios' slot validators).
- Curios is now a required dependency (`[9.5.1,)`).
- Tests `GadomancyGearTests` (batch `gadomancy_gear` and `gadomancy_gear_*`), generator `tools/gen_g5_familiar.py`. Not testable headless: the tooltip (client), the look. QA checks `familiar_attack`, `familiar_upkeep`, `familiar_elements`, `familiar_upgrades`.

### G5-1 deviations from the original (checked against the source at the G5 close-out, 2026-11-28)

- Q2 b: a target must be in the wearer's sight (`hasLineOfSight`); the original struck through walls (`FamiliarController.java:300-317`
  has no sight check).
- Q6 b: the damage is magic damage with the wearer as attacker (experience, player-kill drops, the mob's revenge target); the original used
  plain `DamageSource.magic`, no attacker. Vanilla's `minecraft:no_knockback` tag holds `minecraft:magic`, so the hit itself pushes nothing.
- Q5 b, as the original by another route: the familiar cannot take runic shielding (the original was not runic armour); here it is kept out
  of the `curios:necklace` tag and admitted to the slot by a Curios validator. Watch list: Curios slot validators, the host's
  `runic_shieldable` tag.
- **Aura upkeep (user, 2026-11-27):** every worn familiar, plain or augmented, draws 1 vis from the wearer's chunk aura every 200 ticks
  (only a whole 1 vis counts, never where the host preserves the aura); a failed draw idles it (no attack, no fuel, a new draw every 20
  ticks). The original had no upkeep, and a plain familiar was free.
- **Fuel order (user, 2026-11-27):** an augmented attack is paid from wands in the main inventory, last slot first, then the offhand, then
  any wand worn as a curio, each all-or-nothing with the host's crafting discount. The original took vis amulets in the bauble slots first,
  then wands in the main inventory, last slot first (the host's vis amulet stores no vis; it refills wands).
- **Retry (user, accepted):** an augmented familiar with no target in sight, or that cannot pay, tries again after 10 ticks (an attempt every
  11 ticks); the original rescanned every tick. A plain familiar keeps the original's 32 ticks whether or not it hit.
- Creative variants (only the wisp's colour): magic praecantatio, fire ignis, weather `thaumadditions:ventus` (aer without Thaumic
  Additions), poison mortuus, weapon aversio (the host has no tempestas, venenum or telum).
- Only the first familiar worn in any necklace slot acts; the original read bauble slot 0 only.
- The bolt ends at the target's eyes; the original's packet sent the target's `posY` (a mob's feet).
- The original's team-account rainbow wisp is dropped.
- Kept as written: the cooldown counter (the next attempt comes the tick after it reaches 0, so the period is the cooldown plus one tick);
  the one-in-three payment is a plain roll each hit; the shock push uses both entities' feet positions, its y forced upward.

## G5-2: the familiar's recipes and research (0.15.0)

Brief `docs/agents/briefs/g5-2.md`; builder notes `docs/agents/retro/g5-2-notes.md` (workspace).

- **Recipes:** one recipe type `gadomancy:familiar_infusion` (`familiar/FamiliarInfusionRecipe`, a host infusion recipe in the plain infusion type), 20 JSON recipes (the base and 19 upgrades) that read the aspect at craft time. Base: a Fancy Amulet carrying runic shielding (Q4 a) and crystals of one aspect, which becomes the familiar's. Upgrade: crystals of the familiar's own aspect (Q3 b), the level rule in one method (`FamiliarInfusionRecipe.levelRule`, Q11 a).
- **Research:** the 8 entries (Ethereal Familiar and its seven upgrades) in the original's cells; Lightning Impact moved to (3, -1) (its cell holds the Alchemy Seals entry). Damage and Sensitivity Boost stay locked until any one of the four elements is researched, through the host's unlock conditions (`familiar/FamiliarResearch`).
- **Add-on aspects (the fallback rule):** Lightning Impact carries `thaumadditions:ventus` 2 with Thaumic Additions and aer (3 + the air note 3) without; Silverwood Golems carries `forbiddenmagic:corpus` 2 with Forbidden Magic and victus 3 without. The add-on versions are built-in data packs added only when the mod is loaded (`AddonAspectPacks`).

### G5-2 deviations from the original (checked against the source at the G5 close-out, 2026-11-28)

- Q11 a (user): each upgrade recipe takes only a familiar exactly one level below it, and levels stop at 3/3/3/3/3/2/2 (the original's lower tiers also upgraded higher familiars, and it had no cap).
- Q3 b: upgrade crystals must hold the familiar's own aspect; the base recipe's two crystals must share one aspect (the original's wisp essence held 2 of an aspect and each recipe was copied per aspect).
- Q4 a: the base centre is a Fancy Amulet that carries runic shielding (the original's Amulet of Runic Shielding has no host item).
- The original's "any one of the four elements" is shown as a locked entry with a message once the base is done (the original hid the entry until one element was done); the rule itself is the same.
- Text (Q1 a): the familiar's pages reworded to the code as built (any hostile mob in sight, Venom with no filter, multi-target only for
  Enervation III, the element effects added to the damage, page 4 shown, kills counted as the wearer's); the original lang file is untouched.
- One recipe type reads the aspect at craft time, so the port ships 20 recipes, not 20 per aspect.
- Lightning Impact sits at (3, -1): its original cell holds the Alchemy Seals entry.
- Add-on aspects (pack rule, x1.5 rounded up): Lightning Impact's `thaumadditions:ventus` 2 becomes aer 3 without Thaumic Additions; the
  Silverwood Golems note's `forbiddenmagic:corpus` 2 becomes victus 3 without Forbidden Magic.
- Not ported: the deprecated old familiar and its undo recipe (no old saves).

## G5-3: Thaumic Sight (0.15.0)

Brief `docs/agents/briefs/g5-3.md` (workspace); builder notes `docs/agents/retro/g5-3-notes.md`. Decision Q7 a (`docs/design/g5-decisions.md`).

- **Enchantment** `gadomancy:thaumic_sight`: a data enchantment (`data/gadomancy/enchantment/thaumic_sight.json`, generator `tools/gen_g5_sight.py`): head armour, level 1, weight 1, cost 15 to 65, anvil cost 8, no effects, in no vanilla enchantment tag (not from the table, loot, villagers or mob equipment).
- **Recipe** `gadomancy:infusion_enchantment/thaumic_sight` (`sight/ThaumicSightRecipe`, serializer `gadomancy:thaumic_sight_infusion`, reported in the host's enchantment infusion type): centre any head armour without it, goggles of revealing + 2 salis mundus, sensus 16 + praecantatio 8, instability 2 (TC4 4), gated on `REVEALER`. Costs and the warp roll scale with the helmet's other enchantments as the host's own enchantment infusions do.
- **Reveal** `mixin/GogglesAccessMixin` (required, common): HEAD of the host's `GogglesAccess.isRevealing(ItemStack)` returns true for a stack carrying Thaumic Sight, so every host reveal sees it, in the head slot and in any Curios slot. On the host-update watch list.
- **Research** `REVEALER` at (1, 3) (the original's cell), parents `thaumaturge:infusion_enchantment` and `thaumaturge:unlock_artifice` (the entry that hands out the goggles), complexity 1, hidden; icon the plain goggles (the host's icon format takes no components, so no glint).
- Tests `GadomancyGearTests` `gear_sight_*` (batch `gadomancy_gear`). QA check `thaumic_sight`.

### G5-3 deviations from the original (checked against the source at the G5 close-out, 2026-11-28)

- The reveal reaches every host reveal (node render, vis relay, rifts, goggles readouts, aura HUD, Jade) and a helmet in a Curios head slot;
  the original swapped goggles into the head slot only around TC4's node render and its block-highlight readouts
  (`EventHandlerRedirect.preNodeRender`/`preBlockHighlight`, patched in by the coremod), for the armour head slot only. (The G5-3 notes
  said "node render only"; corrected here.)
- Q12 a (user): with other enchantments on the helmet, the host's rule (essentia x (1 + 0.33 per other enchantment), one warp roll with
  chance others / 10, fixed instability); the original's TC4 rule was x (1 + 0.1 per level), instability + half the levels, no warp.
- The research parent is the host's `unlock_artifice` (the goggles recipe's gate), not a separate goggles entry.
- Text: page 1 corrected ("any helmet") and reworded to the build (also in a Curios head slot); the original lang file is untouched.

## G5-4: Armour Disguise (0.15.0)

Brief `docs/agents/briefs/g5-4.md` (workspace); builder notes `docs/agents/retro/g5-4-notes.md`. Decisions Q8 a, Q9 a, Q10 a and "Disguise numbers and removal" (`docs/design/g5-decisions.md`).

- **Component** `gadomancy:disguise` (`disguise/Disguise`, persistent + synced): the piece the wearer is drawn as (count 1, its own components kept), or empty = transparent.
- **Recipe** `gadomancy:infusion/armor_disguise` (`disguise/ArmorDisguiseRecipe`, serializer `gadomancy:armor_disguise`, host plain infusion type): centre any piece worn in a humanoid armour slot (resolved as the game does: the NeoForge stack override, then `Equipable`; so other mods' armour, turtle helmet, carved pumpkin and mob heads count), 2 slime balls + 2 quicksilver + a fifth item, the disguise: an invisibility potion (plain, splash, lingering, long or custom effect) or a piece for the same slot; neither already disguised; the elytra (`Items.ELYTRA` or any `ElytraItem`) refused on both sides. Aqua 12 + praemunio 10 + praecantatio 8, instability 0. The output is the centre with the component; stats untouched. `armor_disguise_transparent` is its display-only twin (never matches) for the book's second page (the potion).
- **Research** `armor_disguise` at (-2, 0) (the original's cell), parent `thaumaturge:infusion_enchantment`, complexity 1, hidden; both recipe pages on the last stage. Generator `tools/gen_g5_disguise.py`.
- **Tooltip** `client/DisguiseTooltip`: green "Disguised as X" / "Transparent".
- **Removal** `disguise/DisguiseRemoval`: a disguised item entity is tracked at join (due 40 + nextInt(60) ticks); every 10 ticks, only while something is tracked, a due item in a Purifying Fluid source block loses the component, drops the disguise piece beside it (nothing for transparent) and uses the source block up; a few bubbles before it is due.
- **Client swap** (players only): optional client mixins `HumanoidArmorLayerMixin` (the `getItemBySlot` read of the 12-argument private `renderArmorPiece`) and `CustomHeadLayerMixin` (the one in `render`, for the pumpkin and mob heads), both a MixinExtras `WrapOperation` calling `client/DisguiseView`. On the watch list in the module `CLAUDE.md`.
- Tests `GadomancyGearTests` `gear_disguise_*` (batches `gadomancy_gear`, `gadomancy_gear_purify_a` to `_d`). Render scene `tools/render-harness/scenes/gadomancy_g5_disguise.json`. QA checks `armor_disguise`, `armor_disguise_removal`.

### G5-4 deviations from the original (checked against the source at the G5 close-out, 2026-11-28)

- Q9 a: the recipe is gated on its own entry `ARMORDISGUISE` (the original checked Sticky Jar, a copy slip).
- Instability 0, not the original's -20: the host refuses a negative instability (`InfusionCraftingTransaction.java:78-79`).
- Q8 a: any piece worn in an armour slot, same slot for both pieces, the elytra refused (the original: anything with an armour position, the elytra not in 1.7.10).
- The disguise piece may be any armour-slot piece, and a stored piece keeps its own components (enchantments, name, trim); the original stored the whole stack too.
- The swap also covers the head layer (pumpkin, mob heads); the original drew its swapped array through every armour layer.
- Text: pages 1 and 4 adapted to the build (any slot piece, no elytra, a Purifying Fluid source is used up); the original lang file is untouched.
- Elytra detection is `Items.ELYTRA` or an `ElytraItem`; another mod's flight chestplate (its own `canElytraFly`) is not refused (the recipe has no wearer to ask).
- The swap is two optional client mixins (`WrapOperation` on the one `getItemBySlot` read in `HumanoidArmorLayer.renderArmorPiece` and
  `CustomHeadLayer.render`); the original swapped the player's armour array around `RenderLivingEvent.Pre`/`Post`. Same result, the real
  stacks never touched; if a Minecraft update moves a target, the piece is drawn as itself.
- A transparent disguise is any invisibility potion (plain, splash, lingering, long, or a custom potion with the effect), tested by its
  effects as the original did; lingering potions are new (1.7.10 had none).
- Removal as the original (tracked item entities only, a check every 10 ticks, due after 40 + nextInt(60) ticks, bubbles while in pickup
  delay or not yet due, a source block only, the block becomes air, a due item in no fluid stays tracked); the tracking list is per level and
  keyed by entity id.

## G6-1: Jade lines (0.16.0)

Built, untested in game. Optional Jade plugin (`compat/jade/GadomancyJadePlugin`, `@WailaPlugin`; the only code that touches Jade; text and data helpers in Jade-free `compat/JadeLines`): the Infusion Claw body line "Owner: <name>" and the mirrored jar line "Network: <name>" (standing and sticky mirrored jars). Both data go through Jade server data (no packet of ours). One toggle each in Jade config (`gadomancy:infusion_claw`, `gadomancy:mirrored_jar`), on by default. Jade is an optional dependency (compile-only jar in `libs/`). Tests: `GadomancyJadeTests` (batch `gadomancy_jade`).

### G6-1 fidelity (checked against the original's `integration/waila/` at the cluster F close-out, 2026-11-28)

- Same lang keys and text as the original (`gadomancy.info.InfusionClaw.waila` "§7Owner:" + " " + name; `gadomancy.lore.remotejar` "§7Network: %s"
  with the two-word `generateName`), same conditions (claw: an owner is set; jar: a network id is set). The original registered the jar line on
  the remote jar block and its sticky provider forwarded to it, so the sticky mirrored jar showed it too: ours registers on `GadoJarBlock` (both).
- New: one Jade toggle per line (Jade's config; Waila had none for these). The original's other two providers (sticky jar forwarding, golem
  mod name) are covered by the host's Jade plugin and Jade itself (`docs/agents/retro/gf-facts.md` section 7). No deviation in text or conditions.

## 0.16.1: the pylon glow by reference (release clean-up, 2026-11-28)

The Aura Pylon's wisps and orbitals no longer draw the original's `textures/fx/flow_large.png`: it is pixel-identical to Thaumcraft 4's
`misc/p_large.png` (All Rights Reserved), flagged by the asset audit before the first public release. They draw Thaumaturge's wisp glow
by reference (frames 800-815 of `textures/misc/auranodes.png`, cycled one per tick from a random frame, as the host's wisp; user, 2026-11-28:
"Host sprite by reference"). Motion, sizes and colours are unchanged; the quads are drawn 1.8 times larger because the host glow fills less of
its cell (`PylonFx.GLOW_SCALE`). `PylonFxParticle.cells` draws a square-atlas cell. Asset audit: CHECK 0.

- Deviation (look): the glow is the host's, slightly harder-edged and animated, where the original's was one soft blurred blob.

## Not ported (cluster F, decided by the user 2026-11-28)

Facts with anchors: `docs/agents/retro/gf-facts.md` (workspace); decisions `docs/design/gf-decisions.md` (Q1-Q4 a). None of these is a
deviation from the original's shipped behaviour: each was unreachable, a stub, a save migration or without a target on 1.21.1.

| Item (original) | Reason | Notes |
|---|---|---|
| Transformation focus ("[WIP] Wand Focus: Transformation") | **stub** | Registered but hidden; no recipe, no research; empty use tick. Unused client code shows the intent (the player takes on a golem's body); no caller, packets unregistered, no server side. Q1 a. Intent recorded for after the port: `docs/design/post-port-notes.md` section 3 |
| Elements of Light and Fire ("[WIP]") | **stub** (names only) | Two lang lines; no enum value, effect, texture, recipe or research. Q1 a. The Element of Darkness is ported (G3-3) |
| AI Shutdown ("Ai Shutdown (WIP)", stone machine meta 5) | **unreachable** | No tile created, not in the tab, recipe and research fields never assigned, renderer unbound; the tile's logic (perditio-fed AI freeze in a 7x3x7 box) was written. Q2 a. Idea handed to the chief for the efficiency and ecology/husbandry work: `post-port-notes.md` section 4 |
| Old familiar ("Ethereal Familiar (Deprecated)") | **save migration** | Gave an earlier release's ingredients back when crafted. No 1.7.10 save reaches 1.21.1; no migrations before launch. Q4 a. The current familiar is ported (G5) |
| Creative node (`nodePlacer`) | **no target** (host has it) | Debug tool; the host's Creative Node Placer and pick-block on a node cover it. Q4 a |
| Fake mod icon, fake golem placer / shield | **display only** | Creative-tab and research icons; our tab and the Golemic Shielding entry have their own icons |
| Fake loot bag | ported | The packager's disguised output (G3-2) |
| Waila integration | ported as Jade (G6-1) | Claw owner and mirrored jar network lines; the other two providers are covered by the host's Jade plugin. Q3 a |
| Mystcraft integration | **no target** | Vetoed Mystcraft links into and out of the Outer Lands; no Mystcraft on 1.21.1. Note for the planned Immersive Portals work (can a portal reach the host labyrinth?): `post-port-notes.md` section 5 |
| Horizons golem integration | **no target** | Drew Gadomancy golem types and cores on Horizons' animated golems; our powder golems take no seals or cores and Gadomancy adds no golem types. The claw's vat target is Horizons' open item (`ClawTargets.register`, g3 Q10 a) |
| Obsidian golem | **unreachable** | In the code, never registered in 1.0.7.3 (scope doc, cluster B) |

## Launch audit fixes (0.16.2)

- **B1, idle pylon scan (deviation, no gameplay effect beyond a delay):** the original scans for a crystal item every tick (`TileAuraPylon.tryVortexPossibleItems`). A formed master with no crystal now scans every 16th tick (staggered per position) and every tick only while the last scan saw a candidate, and right after a crystal is removed. A crystal drifting into range of an idle pylon starts being pulled up to 15 ticks late; from then on the timing is the original. Test: `pylon_idle_scans_slowly_and_pulls_once_a_crystal_is_near`.
- **B4, growing node vortex:** one entity query per node per tick (orbs, items, wisps partitioned in the original order) instead of three; behaviour identical.
- **B5:** an aura effect from the data map with range below 1 now picks no blocks, where it used to throw (`AuraEffectHandler`). Shipped bindings all have larger ranges.
- **B6:** `DisguiseRemoval` clears its tracked item table on server stop, like the other static tables.
- **Metadata and repo:** the `neoforge.mods.toml` description lists the whole port. `.gitignore` covers `CLAUDE.md`, `.claude/` and `__pycache__/`, and the tracked `.pyc` is untracked.
- **Kept as the original, noted:** any player can open an owned Infusion Claw's menu, toggle its lock and swap its wand (original `BlockInfusionClaw` has no owner check; audit A1). These stay too, since fixing them would change behaviour: the active emitter's every-tick creeper fuse reset (B2: a slower reset would replay the creeper's hiss), the formed condenser's every-tick vortex (B3, as the original), and the familiar's per-tick Curios slot check (B7, a few slot reads).
- **Needs in-game testing:** nothing new beyond the QA chapter's pylon checks (a crystal thrown near an idle pylon is pulled and caught).

## Familiar poison fix (0.16.3, 2026-11-28)

- **Corrosive Venom III applied the wrong second effect (fidelity fix, found by the Oculifelis port audit,
  `docs/audits/oculifelis-comparison.md` in the workspace):** level 3 now adds **Hunger IV** (amplifier 3, 2 minutes), as the original
  (`FamiliarController.java:194`, `Potion.field_76438_s` = hunger in MCP 1.7.10). 0.15.0 to 0.16.2 applied Wither IV, a large balance
  difference. The research page's "joined by a withering" (our own added sentence; the original's page does not mention level 3) now
  reads "joined by a ravenous hunger". Test `gear_element_effects` asserts Hunger at level 3 and no Wither at any level.
- **Re-checked against the original, all match:** shock knock-back (`normalize / 2 x 0.8 x level`, upward only, on a coin flip), fire
  (`14 x 2^level` seconds; level 3 Sun Scorned III for 1 minute, the host's `SUN_SCORNED` for Thaumcraft's `potionSunScornedID`), poison
  (`field_76436_u` Poison 30 s, amplifier 1 from level 2), weakness (`field_76437_t` Weakness + `field_76421_d` Slowness 30 s, amplifier 1
  at level 3).

## Audio pass (launch sweep step 3, 2026-11-28; no code change)

- **Gate portal ambient: already played, not silent.** The inventory row (`docs/audits/audio-inventory.md` section 3) looked at `GatePortals`, which holds no block. The gate places the host's own eldritch portal block (`TTBlocks.ELDRITCH_PORTAL`, `NodeManipulatorEntity`), and its client ticker (`BlockEntityEldritchPortal.clientTick`) plays `thaumaturge:evilportal` locally at 1.0/1.0 on its first tick and every 250 ticks: the original's `TileAdditionalEldritchPortal` (count % 250, `thaumcraft:evilportal`, 1.0/1.0, client), by the host. Nothing to add: no own event, no credit (we ship no file and call nothing). The host event has no subtitle; adding one from our side would need `replace: true` on the host's `sounds.json` entry, so it is left to the host.
- **Bodyguard golem teleport (n/a): truly unported.** The original plays `mob.endermen.portal` in `BodyguardGolemCore` when the golem teleports to its owner; the Bodyguard core is not built (G2 Q6, user: information-only entry).
- **Ours-only sounds (n/a): no original moment.** Aura core resonate (`AuraCoreEntity`), node manipulator pickups (`NodeManipulatorBlock`), essentia draw pickup (`EssentiaDrawBehavior`), runic shield (`RunicGolemShield`) are our additions on vanilla or host events; the original's `GolemUpgradeRunicShield` plays nothing.
- **QA:** the Gate check (`gate_of_the_voidwalkers`) now expects the portal's moan as it opens and about every 12 seconds (no new check: no new feature).

## GP4: port-finish gaps (0.17.0, 2026-11-30)

Scope: the user's P4 "port them all 1:1" (workspace `docs/design/port-finish-decisions.md`); decisions `docs/design/gp4-decisions.md` (Q1-Q3 a); facts `docs/agents/retro/gp4-facts-a.md`, `-b.md`; builder notes `gp4-claw-notes.md`, `gp4-visual-notes.md`, `gp4-small-notes.md`.

- **Claw factories** (original `RegisteredBlocks.java:165-171`; reverses G3 Q5 a): `claw/SalisClawTarget`, registered after the matrix. A vanilla bookshelf or an empty cauldron under the claw is turned into a Thaumonomicon (dropped) or a crucible by the host's salis mundus dust-trigger recipe, run with a fresh salis stack that is never spent; no vis, comparator 0, no instability (the original's default `ClickBehavior`); gated on the owner's research as the host gates it (`gotdream`, `unlock_alchemy`). Mechanism deviation (the host has no wand trigger for these blocks): salis mundus's transformation in place of TC4's wand trigger, Q1 a. The claw page's last sentence is back (`tools/gen_lang.py` `CLAW_DROPPED`). Tests `claw_turns_a_bookshelf_into_a_thaumonomicon`, `claw_turns_an_empty_cauldron_into_a_crucible`, `claw_does_nothing_without_the_owners_research`.
- **Visual recipes** (original `RecipeVisualStickyJar`, `InfusionVisualDisguiseArmor`): display only, on the render thread only (`DisplayHooks`, set in `GClient.clientSetup`); matching and crafting unchanged. Sticky page: the output is the sticky twin of the jar the page shows that second (`StickyJarRecipe.getResultItem`). Disguise pages: `disguise/DisguisePicks` (pure) + `client/DisguiseDisplay` (armour list built once, research filter = the original's `canSee` through the host's recipe gates, one pick per second); the transparent page cycles the four invisibility potions. Display deviations: the pick loop is bounded (64 tries, then the fixed example; the original could loop for ever); the armour list is default stacks of every armour item (the original took creative-tab variants); other client readers of the sticky recipe's `getResultItem` (JEI) also see the rotating twin. Tests in `GadomancyDisplayPickTests` (4).
- **Sacred rarity** (original `RegisteredItems.java:39`, Q2 a): `registry/GRarity.SACRED` through NeoForge's enum extension (`META-INF/enumextensions.json`, `GADOMANCY_SACRED`), gold, on the Aura Core, Aura Pylon, Essentia Condenser, Book of Knowledge and Ethereal Familiar. **Watch:** the `Rarity` extension constructor `(int, String, UnaryOperator<Style>)` on every NeoForge update.
- **Research** (Q3 a): Bodyguard core gains the host parents `elemental_tools` and `boots_traveller` (original ELEMENTALSWORD, BOOTSTRAVELLER). The original's other pseudo and virtual nodes already map to host parents or to the nearest host entries; no copy entries (the host has no stub entry). Test `sacred_rarity_and_bodyguard_parents`.
- **Fake loot bag:** already ported as the packager's disguised output (G3-2); the cluster F record conflict was a stale note.

## 0.17.1 research background (2026-11-30)

- **Bug:** the host draws every tab background with `blitLegacyBackground` (256 GUI px per copy, wrapping); our non-seamless `researchback.png` showed as a quilt of repeated, cut copies.
- **Cause:** the host assumes a seamless tile; the original art is one image.
- **0.17.2:** the background is now drawn by Castle Lib (`castlelib` [0.2.0,), data file `assets/gadomancy/castlelib/research_backgrounds.json`); the module's own mixin and `ResearchBackdrop` are gone, and so are their host watch items (Castle Lib owns the hook). Test `research_background_registered_with_castlelib`. The next paragraph describes 0.17.1 as built.
- **Fix, as the original** (TC4 `GuiResearchBrowser.genResearchBackground` 264-270, user choice): `client/ResearchBackdrop` (pure maths) and `mixin/client/GadomancyResearchBackgroundMixin` (optional client mixin: HEAD of `renderBackgroundLayers` stores the pan state, HEAD of the static `blitLegacyBackground` draws one clamped window and cancels, only for the `gadomancy` namespace). The pan range maps over the whole texture; the host and overlay tabs are untouched. Test `research_background_shows_one_copy`.

## 0.17.3 research text pass (2026-12-01, no code change)

Text only, in `tools/gen_lang.py` (the user's rules of 2026-12-01: entries describe the current mechanics; new and rewritten text passes the style lint, `tools/text-style/`, in the original author's voice; carried-over sentences untouched).
- **Growing Behavior** page 1: "only attracts things containing pure aspects" now says what the node eats, the aspects themselves, primal or compound (the user's g4 Q2 c reading made plain; text deviation, like the rest of GROW_TEXT).
- **Golem Core: Bodyguard** page 1: the two sentences describing the core (not built, G2 Q6) are cut after the first sentence; one sentence of ours points to the Golemancer's Bell. The title stays the original's.
- **Golemic Shielding** stage 2: one sentence names what the shield lets through (drowning, wither, starvation, the void: G2 Q5).
- **Lux** ("Stops monster spawning in the area") left: still true; the per-dimension rule (G1-3 Q2) only drops the original's same-coordinates leak into other dimensions.
- Style: British spellings, digits one to twelve, "mod"/"curios"/"offhand", UI openers ("Right-click", "Sneak", "Click"), "Forming:" labels, semicolons and over-long sentences rewritten in ours (alchemy seals, aura core, pylon, dropper, sticky and mirrored jars, manipulator, gate, familiar, Thaumic Sight, Armor Disguise, Core Cleaning). Lint 10 FAIL / 24 WARN -> 0 FAIL / 10 WARN.

## 0.18.0 split (2026-12-03): the unfinished additions leave the port

- **What left** (user ruling, `docs/design/split-finished-review.md:65-66`): the essentia golem seals with the golem carry (`registry/GSeals`, `golem/CarriedEssentia`, `EssentiaCarry`, `EssentiaDrawBehavior`, `EssentiaFillBehavior`, `EssentiaSpots`, `client/GolemCarryRenderer`, `mixin/client/GolemRendererMixin`, the `CARRIED_ESSENTIA` attachment, the two seal items with their models, textures, infusions, aspects, the research entry `alchemy_seals`, their lang keys, `tools/gen_g3_golems.py`) and the familiar aura upkeep (`UPKEEP_*`, `drawUpkeep`). The sections "G3-E1" and the upkeep paragraph of "G5-1" above describe code that is gone from this jar.
- **Where it goes:** Interstice, rebuilt from this module git history (the tree before this step is the 0.17.3 commit). Moved tests and QA checks wait in `tools/pack-test/pending/gadomancy-split/`.
- **Upkeep is now a hook:** `FamiliarController.setUpkeep(Upkeep)` (`draw`, `period`, `retry`). With none set the familiar is always active, as the original. Interstice registers the aura upkeep. The familiar research text no longer mentions drawing vis from the aura; the condenser research page no longer mentions the Essentia Fill seal.
- **Castle Lib helpers:** the claw target list (`shared.claw.ClawTarget`, `ClawTargets`, with the owner lookup set at setup) and the add-on aspect packs (`shared.aspect.AddonAspectPacks`, called from an `AddPackFindersEvent` listener) now come from Castle Lib; `castlelib` is a compile dependency and a required mod at `[0.7.8.1,)`. The packs stay in this jar.
- **Forwarders:** `api/ClawTarget` and `api/ClawTargets` stay as `@Deprecated` forwarders to Castle Lib until Horizons switches (lq-118); nothing in Gadomancy calls them. `ClawTargets.find` keeps its old return type, wrapping a Castle Lib target that is not an old-interface one; `MatrixClawTarget` and `SalisClawTarget` are no longer `final` so a test may still test them with `instanceof` through the old interface.
- **lq-146:** lang key `entity.gadomancy.pylon_crystal` = "Pylon Crystal".
- **Fallback recipes without Horizons (0.18.0, USER card 2026-12-03):** every recipe that used `c:balanced_shards` (Aura Core) or `c:balanced_crystal_clusters` (Node Manipulator, Randomization Focus: the Mixed Crystal Cluster) is written twice by `tools/genlib.py` `infusion()`: under its id with `neoforge:mod_loaded thaumichorizons` (Horizons' Balanced Shard / Balanced Crystal Cluster), and as `<id>_no_horizons` with the opposite condition: any essentia crystal / any of the six `thaumaturge:crystal_<primal>` clusters. The research pages list both ids. Unchanged: the balanced attunement wand strike stays Horizons-only.
- **Not testable here:** the condenser has no way to receive its first essentia in this port alone (the original used the golem); an Interstice step must give it one.
