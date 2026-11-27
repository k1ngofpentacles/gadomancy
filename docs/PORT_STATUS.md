# Gadomancy port status

Source: Gadomancy 1.0.7.3 (1.7.10, LGPL, Makeo and the Gadomancy team). Design: `docs/design/g1-design.md` (workspace).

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
finished entry lets the reader page back through all stages. The seventh (balanced cluster, original cluster meta 6) has no host block
and the port has no balanced attunement (6c did not port it); the stage records the original's cost and draws no block.

### Deviations from the original

- Core Cleaning complexity is 1, not 0 (host range 1-3).
- "concealed" is `hidden`, "special" is `round`; "secondary" has no equivalent.
- The wand exclusion tag; the original had no bracelets.
- Earth and entropy cores are not marked "unused" (Concilium's gems use them). Their undo recipes exist as in the original but load only without Concilium (answer 18); the Core Cleaning page therefore lists the six washes only.
- The infusion uses the tag `c:balanced_shards`, filled by Thaumic Horizons; Gadomancy does not require Horizons.

### Needs in-game testing

QA spec `tools/qa-quests/specs/gadomancy.json` (workspace): the entry's unlock, forming cost and refusal messages, the crystal pull and
getting it back, a jar feeding the column, the block models (render-harness scene `pylon_unformed`).

QA spec `tools/qa-quests/specs/gadomancy.json` (workspace): the tab appears after Infusion, the entries' places, paging the seven
stages, Core Cleaning unlocking the washes, the seventh (balanced, cost only) attunement stage which has no block and no in-game action (answer 17; a balanced cluster gets its own design pass later), the tab background (the original is 700 px, the host assumes 1024 px).

## G1-2 (2a + 2b together): Aura Pylon visuals, held crystal, breaking (0.3.0)

- Held crystal is an entity (entity/PylonCrystalEntity, original EntityPermNoClipItem): pinned under the peak, pickup delay 60, informs the master; the master clears the column after 9 silent ticks.
- Breaking any part breaks every other part and drops each as its item; extra pylons below the three pop off when forming; unformable click is silent; scan box is the original.
- Visuals (client only): wisps, essentia trail, orbitals, forming burst, crystal rays.
- Wand costs use the original arithmetic (aura/VisCost).
- Open for the user: the original pull never passed walls (see docs/agents/retro/g1-2b-notes.md); not built.
- Tests: batch gadomancy_g1 22 of 22. QA: gadomancy.json.
