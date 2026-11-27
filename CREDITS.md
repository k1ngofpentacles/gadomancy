# Credits

- **Gadomancy** by Makeo and the Gadomancy team (LGPL, 1.7.10 version 1.0.7.3): the design, behaviour, text and art this
  mod ports. The author asks that it is never monetised; this port respects that.
- **Thaumaturge** by Leclowndu93150 and contributors: the host mod this is built on (compile-only, All Rights Reserved,
  never shipped here).
- Port code and adaptation: k1ngofpentacles.

Original art is LGPL and is reused under that licence; adapted parts are marked as altered.

- G1-1 reuses Gadomancy's `items/core_border.png`, `core_core.png` and `core_core_blank.png` (with their animation files),
  `items/category_icon.png` and `gui/gui_researchback.png` (LGPL, Makeo and the Gadomancy team), unaltered, renamed
  (`aura_core_border`, `aura_core_core`, `aura_core_core_blank`, `category_icon`, `researchback`).
- G1-2a reuses Gadomancy's `models/aura_pylon.png`, `aura_pylon_base.png` and `aura_pylon_peak.png` (LGPL, Makeo and the Gadomancy team),
  unaltered, as block textures; the block models are converted from the original's Techne models (`ModelAuraPylon`, `ModelAuraPylonBottom`,
  `ModelAuraPylonTop`), altered: tilted boxes are rounded to the nearest angle block models allow (22.5 degree steps).
- G3-1 reuses Gadomancy's `models/jar_pot.png` (LGPL, Makeo and the Gadomancy team), unaltered, as the block texture `jar_pot`, and `blocks/jar_remote_side.png` (same licence and authors), unaltered, as the glass side
  of the mirrored jar (its `jar_remote_top.png` is not used: it is Thaumcraft 4's jar top; the host's top is referenced instead); the pot
  of the mirrored jar's block model is converted from the original's Techne model (`ModelJarPot`), altered: the pot's inner faces stand
  0.02 of a pixel off the jar's glass.
- G3-2 reuses Gadomancy's `models/arcane_dropper.png`, `models/arcane_packager.png` and `gui/gui_packager.png` (LGPL, Makeo and the Gadomancy team),
  unaltered, as the block textures `arcane_dropper` and `arcane_packager` and the packager's screen; the block models are converted from the
  original's Techne models (`ModelArcaneDropper`, `ModelArcanePackager`), altered: the dropper has one baked model per facing and flip, and the
  packager's moving piston (`ModelPackagerPiston`) is not part of the static model. The piston is drawn by `client/ArcanePackagerRenderer` from the same model boxes with Gadomancy's `models/packager_piston.png` (LGPL, unaltered) as `textures/block/packager_piston.png`; the packager's window panels are given their picture on both faces. The package items use the host's loot bag art by reference.
- The Aura Core item, entity, attunement wand event and their text moved here from Thaumic Concilium 0.17.1 (where they were
  already adapted from Gadomancy under the LGPL).
- G3-E1 (Alchemy Seals) takes its mechanic from Thaumcraft 4's Alchemy golem core (golems that gather essentia and fill jars); the code and text are our own, and the seals are made in the host's golem seal system. The two seal icons are drawn on Thaumaturge's blank
  golem seal (`textures/item/seal_blank.png`, by Leclowndu93150 and contributors, used with the author's permission; altered: our arrow and
  essentia drop are added and the picture is made a three-frame strip). The source copy is `tools/original/thaumaturge/seal_blank.png`.
