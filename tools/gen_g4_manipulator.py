"""Generates G4-2 data: the Node Manipulator, the Randomization Focus and the manipulation pillars (infusion recipes, research entry, block models and
blockstates, loot tables, tags, art).

Gadomancy 1.7.10 is LGPL (credit Makeo and the Gadomancy team, never monetise). Original sources: RegisteredRecipes.java:195-232 (the two infusions),
RegisteredResearches.java:173-202 (the entry), RegisteredMultiblocks.java:7-32 (the pattern), client/models/ModelManipulatorPart.java and
client/renderers/tile/RenderTileManipulationFocus.java (the focus), BlockNodeManipulator.java (textures), BlockStoneMachine.java (bounds, drops).

TC4 -> Thaumaturge (every component mapping is also a table in docs/agents/retro/g4-2-notes.md):
  Wand Recharge Pedestal (stone device 5) -> recharge_pedestal; Compound Recharge Focus (stone device 8) -> recharge_pedestal too (user, g4 Q9 a);
  Node Stabilizer (stone device 9) -> node_stabilizer; Mixed Crystal Cluster (blockCrystal 6) -> the tag c:balanced_crystal_clusters (Horizons' balanced
  cluster, the G1 decision: g1-balanced-cluster-decisions.md); Void Seed (resource 17) -> void_seed; Ancient Stone (cosmetic 11) -> stone_ancient;
  Nitor (resource 1) -> nitor_yellow (as G1); Primal Charm (resource 15) -> primal_charm; Paving Stone of Warding (cosmetic 3) -> paving_stone_barrier;
  Void metal ingot (resource 16) -> ingot_void.
Aspects: ELDRITCH -> alienis, MAGIC -> praecantatio, MECHANISM -> machina, DARKNESS -> tenebrae, ORDER -> ordo, AURA -> auram, VOID -> vacuos,
GREED -> desiderium (the host has no lucrum), EXCHANGE -> permutatio.
Research parents: VOIDMETAL -> base_eldritch (as G3-4: the only host entry that gates the void ingot), WANDPED -> recharge_pedestal,
WANDPEDFOC (the original's "node stabilizer") -> node_stabilizer, PAVEWARD (warding paving stone) -> paving_stones.
Run from the module root after gen_g4_emitter.py (the pickaxe tag is read back and extended).
"""
import sys, os, math
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *
from techne import *

# ---------------------------------------------------------------- recipes
# NODE_MANIPULATOR: centre the wand recharge pedestal, instability 10, auram 42 alienis 22 praecantatio 38 machina 28 tenebrae 14, twelve components
# (RegisteredRecipes.java:195-215, in the original's ring order).
CLUSTER = dict(CLUSTER_TAG)   # without Thaumic Horizons genlib.infusion writes the _no_horizons twin (any primal crystal cluster)
infusion('node_manipulator', 'node_manipulator', [('auram', 42), ('alienis', 22), ('praecantatio', 38), ('machina', 28), ('tenebrae', 14)],
         it('recharge_pedestal'),
         [it('node_stabilizer'), CLUSTER, it('void_seed'), it('stone_ancient'), it('nitor_yellow'), it('primal_charm'),
          it('paving_stone_barrier'), CLUSTER, it('void_seed'), it('stone_ancient'), it('nitor_yellow'), it('primal_charm')],
         10, 'node_manipulator')
# RANDOMIZATION FOCUS: centre the compound recharge focus (user, g4 Q9 a: the host's recharge pedestal), instability 7, alienis 18 praecantatio 18
# machina 20 tenebrae 28 ordo 30, eight components (RegisteredRecipes.java:216-232).
infusion('randomization_focus', 'node_manipulator', [('alienis', 18), ('praecantatio', 18), ('machina', 20), ('tenebrae', 28), ('ordo', 30)],
         it('recharge_pedestal'),
         [it('primal_charm'), it('ingot_void'), CLUSTER, it('ingot_void'), it('primal_charm'), it('ingot_void'), CLUSTER, it('ingot_void')],
         7, 'randomization_focus')

# ---------------------------------------------------------------- research
# NODE_MANIPULATOR: (-9, -4), complexity 2, concealed + special (-> hidden, round, as aura_core), warp 4; alienis 8 auram 6 tenebrae 4 praecantatio 8
# lucrum (-> desiderium) 4 vacuos 10 machina 6 permutatio 4. Pages: text 1 | manipulator recipe, text 3, focus recipe | multiblock, text 6
# -> stage 0 = page 1, stage 1 = page 3 with both recipes, stage 2 = the construct and page 6.
entry('node_manipulator', -9, -4, f'{NS}:node_manipulator',
      [f'{T}:base_eldritch', f'{T}:node_stabilizer', f'{T}:paving_stones', f'{T}:recharge_pedestal'],
      [('alienis', 8), ('auram', 6), ('tenebrae', 4), ('praecantatio', 8), ('desiderium', 4), ('vacuos', 10), ('machina', 6), ('permutatio', 4)],
      [], warp=4, meta=['hidden', 'round'], complexity=2, stages=3)
path = f'data/{NS}/thaumaturge/research_entry/node_manipulator.json'
e = r(path)
for s in e['stages']:
    s.pop('recipes', None)
e['stages'][1]['recipes'] = both(f'{NS}:infusion/node_manipulator') + both(f'{NS}:infusion/randomization_focus')
# The pattern as the host book draws it: layers from the top, then z high to low, then x high to low (3 x 3 x 3). The node is the middle of the
# top layer, the ancient stones the corners of the middle layer with the focus between, the ancient pedestals the corners of the bottom layer around the
# manipulator. Cost: 100 of each primal.
cells = [''] * 27
cells[4] = f'{T}:node'
for i in (0, 2, 6, 8):
    cells[9 + i] = f'{T}:stone_ancient'
    cells[18 + i] = f'{T}:pedestal_ancient'
cells[13] = f'{NS}:randomization_focus'
cells[22] = f'{NS}:node_manipulator'
e['stages'][2]['construct'] = {'x_size': 3, 'y_size': 3, 'z_size': 3, 'cells': cells, 'cost': aspects([(p, 100) for p in PRIMALS])}
w(path, e)

# ---------------------------------------------------------------- the manipulator: the host's recharge pedestal model with the original's textures
# BlockNodeManipulator.func_149651_a: side = manipulator_side, top (the cap) = manipulator_top, bottom = manipulator_bot (iconPedestal[1]: the stone the
# base steps show). The host model's slots are side / top / bottom (+ gem, unused by its boxes), 16 x 16 each as the original's.
# manipulator_bot.png is NOT used: it is byte-identical to Thaumcraft 4's es_2.png (the asset audit flags it, tier C), so the slot keeps the host
# model's own `bottom` texture (thaumaturge:block/pedestal_top, by reference, used with the author's permission).
w(f'assets/{NS}/models/block/node_manipulator.json', {
    'parent': f'{T}:block/recharge_pedestal',
    'textures': {'side': f'{NS}:block/node_manipulator_side', 'top': f'{NS}:block/node_manipulator_top',
                 'gem': f'{NS}:block/node_manipulator_side', 'particle': f'{NS}:block/node_manipulator_side'}})
w(f'assets/{NS}/blockstates/node_manipulator.json', {'variants': {
    'formed=false': {'model': f'{NS}:block/node_manipulator'}, 'formed=true': {'model': f'{NS}:block/node_manipulator'}}})
w(f'assets/{NS}/models/item/node_manipulator.json', {'parent': f'{NS}:block/node_manipulator'})

# ---------------------------------------------------------------- the randomization focus (ModelManipulatorPart, 8 x 16 sheet)
# Four copies of one part (RenderTileManipulationFocus): glTranslate(0.5, -1.375, -0.5) after glRotate(180, x), then the part drawn and turned 90 degrees
# about y, four times: a model point p lands at block pixels (8 + x', 22 - y', 8 - z') with (x', y', z') = Ry(90 i) p. Every box has the part's rotation
# point (0, 22, 4); 0.3490659 rad (20 degrees) is rounded to the nearest legal block-model angle (22.5).
T20 = 0.3490659
PART = [
    B('shape2', 0, 5, -1, -2, 0.41, 2, 2, 1, 0, 22, 4),
    B('shape3', 0, 8, -1, -3.4, 1, 2, 2, 1, 0, 22, 4, T20, 0, 0),
    B('shape4', 0, 0, -1, -1, 0, 2, 4, 1, 0, 22, 4, -math.pi / 4, 0, 0),
    B('shape5', 0, 11, -1, -4.25, 2.24, 2, 2, 1, 0, 22, 4, math.pi / 4, 0, 0)]
FLIP_X = [[1, 0, 0], [0, -1, 0], [0, 0, -1]]
focus = []
for i in range(4):
    focus += convert(PART, 8, mm(FLIP_X, glrot(90 * i, (0, 1, 0))), (8, 22, 8))
for el in focus:   # the sheet is 8 x 16: v spans 16, not 8
    for f in el['faces'].values():
        uv = f['uv']; f['uv'] = [uv[0], round(uv[1] * 0.5, 4), uv[2], round(uv[3] * 0.5, 4)]
w(f'assets/{NS}/models/block/randomization_focus.json', {
    'parent': 'minecraft:block/block', 'ambientocclusion': False, 'render_type': 'minecraft:cutout',
    'textures': {'tex': f'{NS}:block/randomization_focus', 'particle': f'{NS}:block/randomization_focus'}, 'elements': focus})
block_state_simple('randomization_focus')
w(f'assets/{NS}/models/item/randomization_focus.json', {'parent': f'{NS}:block/randomization_focus'})

# ---------------------------------------------------------------- the pillar: the host's ancient pillar mesh
# The original drew its pillar with the TC4 infusion pillar model (a horn of square section bending toward the altar) and its own
# manipulator_pillar.png. TC4's model file is tier C and the host's own infusion pillar is three tilted cubes, which read as blocky beside the
# original (user, 2026-11-27). So the pillar is our own mesh (the chief's look work): a base slab and a square column swept along a smooth arc,
# written from the numbers below (taken off the reference shots, not from TC4's file), drawn by the host's mesh loader. The texture is laid out
# for it from the original sheet's art (adapted, LGPL).
# Block-state turns are the host's (clockwise by 90 degrees per step); the lean is set by ManipulatorPattern.facing. The mesh leans toward
# (+x, +z) in its own space, as the host's pillar mesh does, so that table is unchanged.
PILLAR_TEXTURE = f'{NS}:block/manipulator_pillar'
PILLAR_RINGS = 12          # segments along the arc: enough that the bend reads as a curve
PILLAR_REACH = 0.58        # how far the tip's centre leans in (blocks, along the diagonal)
PILLAR_TOP = 1.92          # height of the tip's centre
PILLAR_TWIST = 45.0        # degrees the square section turns about the column's axis from foot to tip
PILLAR_HALF = (0.40, 0.18) # half width of the square section at the foot and at the tip
PILLAR_TAPER = 1.25        # above 1 the narrowing gathers toward the tip (user, 2026-11-27: tops slightly smaller and more tapered)
# texture regions in pixels (x, y, width, height), image rows from the top
PILLAR_STRIP = (0, 0, 18, 37)    # the column's side, tip at the top: the original's three stone panels stacked (all four sides share it)
PILLAR_RUNES = (24, 0, 24, 12)   # a side of the base: the original's two rune tiles
PILLAR_SLAB = (24, 12, 16, 16)   # the base's top and bottom
PILLAR_CAP = (44, 12, 12, 12)    # the tip's end


def pillar_texture():
    """textures/block/manipulator_pillar.png (64x64) from the original sheet: the three stone panels (18x13 at 1,27; 18x12 at 1,40 and 1,52) and
    the two rune tiles (12x12 at 40,26 and 52,26), at their own pixels on the column's side and the base's sides, nine-sliced (frame kept 1 pixel,
    inside sampled without blending) on the slab and the cap. The original's inset top tile and plain tiles are left out: their pixels follow
    Thaumcraft 4's pillar.png too closely. The stone is lifted by LIFT: the mesh loader shades its faces, and unlifted it reads far darker in game
    than the original's pillars did."""
    src = os.path.join(GAD, 'textures/models/manipulator_pillar.png')
    if not os.path.isfile(src):
        print('Gadomancy art not found, pillar texture not refreshed:', src); return
    with open(src, 'rb') as f:
        sw, sh, spx = read_png(f.read())
    assert (sw, sh) == (64, 64)
    LIFT = 1.3
    panel = [(1, 27, 18, 13), (1, 40, 18, 12), (1, 52, 18, 12)]
    rune = [(40, 26, 12, 12), (52, 26, 12, 12)]
    out = [(0, 0, 0, 0)] * (64 * 64)

    def pick(i, n, m):
        if i == 0: return 0
        if i == n - 1: return m - 1
        return 1 + min(m - 3, int((i - 1 + 0.5) * (m - 2) / (n - 2)))

    def face(x0, y0, wid, hei, piece, lift):
        px, py, pw, ph = piece
        for j in range(hei):
            for i in range(wid):
                c = spx[(py + pick(j, hei, ph)) * 64 + px + pick(i, wid, pw)]
                out[(y0 + j) * 64 + x0 + i] = (min(255, round(c[0] * lift)), min(255, round(c[1] * lift)), min(255, round(c[2] * lift)), 255)

    x, y = PILLAR_STRIP[:2]
    face(x, y, 18, 12, panel[2], LIFT); face(x, y + 12, 18, 12, panel[1], LIFT); face(x, y + 24, 18, 13, panel[0], LIFT)
    x, y = PILLAR_RUNES[:2]
    face(x, y, 12, 12, rune[0], 1.0); face(x + 12, y, 12, 12, rune[1], 1.0)
    face(*PILLAR_SLAB, panel[0], LIFT)
    face(*PILLAR_CAP, panel[2], LIFT)
    write_png(f'{A}/textures/block/manipulator_pillar.png', 64, 64, out)


def pillar_mesh(name, twist):
    """models/mesh/manipulator_pillar.ttmesh (the host's mesh format: quads of four vertices, each position 3, uv 2, normal 3; block units from
    the block's corner). The column's centre line is an arc in the vertical plane of the lean: it leaves the slab upright and ends PILLAR_REACH
    in and PILLAR_TOP up. Normals follow the arc, so the bend is shaded smoothly while the four long edges stay sharp."""
    def add(a, b): return [a[i] + b[i] for i in range(3)]
    def mul(a, k): return [a[i] * k for i in range(3)]
    def cross(a, b): return [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]]
    def dot(a, b): return sum(a[i] * b[i] for i in range(3))
    k = math.sqrt(0.5)
    lean, side, up = [k, 0.0, k], [k, 0.0, -k], [0.0, 1.0, 0.0]
    quads = []

    def quad(verts, normals, uvs):
        """verts in order round the face; turned to the loader's winding (counter-clockwise seen along the normal's back)."""
        if dot(cross(add(verts[1], mul(verts[0], -1)), add(verts[2], mul(verts[0], -1))), normals[0]) < 0:
            verts, normals, uvs = verts[::-1], normals[::-1], uvs[::-1]
        row = []
        for v, n, t in zip(verts, normals, uvs):
            row += [round(c, 5) for c in v] + [round(t[0] / 64.0, 6), round(t[1] / 64.0, 6)] + [round(c, 5) for c in n]
        quads.append(row)

    def rect(region):
        x, y, wid, hei = region
        return x, y, x + wid, y + hei

    # the base slab: 1 x 0.5 x 1
    u0, v0, u1, v1 = rect(PILLAR_RUNES)
    for n, a, b in (([0, 0, -1], [1, 0, 0], [0, 0, 0]), ([0, 0, 1], [0, 0, 1], [1, 0, 1]), ([-1, 0, 0], [0, 0, 0], [0, 0, 1]), ([1, 0, 0], [1, 0, 1], [1, 0, 0])):
        quad([a, b, add(b, [0, 0.5, 0]), add(a, [0, 0.5, 0])], [n] * 4, [(u0, v1), (u1, v1), (u1, v0), (u0, v0)])
    u0, v0, u1, v1 = rect(PILLAR_SLAB)
    quad([[0, 0.5, 0], [1, 0.5, 0], [1, 0.5, 1], [0, 0.5, 1]], [[0, 1, 0]] * 4, [(u0, v0), (u1, v0), (u1, v1), (u0, v1)])
    quad([[0, 0, 0], [1, 0, 0], [1, 0, 1], [0, 0, 1]], [[0, -1, 0]] * 4, [(u0, v0), (u1, v0), (u1, v1), (u0, v1)])

    # the column
    rise = PILLAR_TOP - 0.5
    angle = 2.0 * math.atan(PILLAR_REACH / rise)
    radius = rise / math.sin(angle)
    rings = []
    for i in range(PILLAR_RINGS + 1):
        f = i / PILLAR_RINGS
        th = angle * f
        centre = add([0.5, 0.5, 0.5], add(mul(lean, radius * (1 - math.cos(th))), mul(up, radius * math.sin(th))))
        # The section is square to the block grid at the foot (its sides face +-x and +-z, flush with the slab) and turns about the column's
        # own axis on the way up, PILLAR_TWIST degrees in all, so that at the tip a flat face looks along the lean, toward the node (user,
        # 2026-11-27). Then it tips over with the arc: turned by the arc's angle about the horizontal axis across the lean.
        def tip(v):
            c, sn = math.cos(th), math.sin(th)
            return add(add(mul(v, c), mul(cross(side, v), sn)), mul(side, dot(side, v) * (1 - c)))
        tw = math.radians(twist) * f
        ax, az = tip([math.cos(tw), 0.0, math.sin(tw)]), tip([-math.sin(tw), 0.0, math.cos(tw)])
        half = PILLAR_HALF[0] + (PILLAR_HALF[1] - PILLAR_HALF[0]) * f ** PILLAR_TAPER
        corner = lambda a, b: add(centre, add(mul(ax, a * half), mul(az, b * half)))
        rings.append((f, (ax, az), [corner(1, 1), corner(1, -1), corner(-1, -1), corner(-1, 1)]))
    u0, v0, u1, v1 = rect(PILLAR_STRIP)
    for (f0, (x0, z0), c0), (f1, (x1, z1), c1) in zip(rings, rings[1:]):
        t0, t1 = v1 - (v1 - v0) * f0, v1 - (v1 - v0) * f1
        # edges between the corners (+x+z, +x-z, -x-z, -x+z): the +x, -z, -x and +z sides
        for e, (n0, n1) in enumerate(((x0, x1), (mul(z0, -1), mul(z1, -1)), (mul(x0, -1), mul(x1, -1)), (z0, z1))):
            a, b = e, (e + 1) % 4
            quad([c0[a], c0[b], c1[b], c1[a]], [n0, n0, n1, n1], [(u0, t0), (u1, t0), (u1, t1), (u0, t1)])
    # the tip's end
    f, axes, c = rings[-1]
    tangent = add(mul(lean, math.sin(angle)), mul(up, math.cos(angle)))
    u0, v0, u1, v1 = rect(PILLAR_CAP)
    quad(c, [tangent] * 4, [(u0, v0), (u1, v0), (u1, v1), (u0, v1)])
    w(f'assets/{NS}/models/mesh/{name}.ttmesh', {'format': 'thaumaturge_mesh', 'version': 1, 'parts': [
        {'name': 'pillar', 'texture_slot': 'texture', 'attributes': ['position', 'uv', 'normal'], 'quads': quads}]})


pillar_texture()
# Two meshes, mirror images of each other (the twist turns the other way): pillars at neighbouring corners get opposite ones, so the four are
# symmetrical across both of the manipulator's axes and not a pinwheel (user, 2026-11-27). A corner is known by its facing
# (ManipulatorPattern.facing: south, west, north, east for corners 0 to 3), so the block state picks the mesh and no new state is needed.
for mesh_name, twist in (('manipulator_pillar', PILLAR_TWIST), ('manipulator_pillar_mirrored', -PILLAR_TWIST)):
    pillar_mesh(mesh_name, twist)
    w(f'assets/{NS}/models/block/{mesh_name}.json', {
        'loader': f'{T}:mesh', 'parent': 'minecraft:block/block', 'ambientocclusion': False, 'model': f'{NS}:models/mesh/{mesh_name}.ttmesh',
        'corner_space': True, 'textures': {'texture': PILLAR_TEXTURE, 'particle': PILLAR_TEXTURE}})
w(f'assets/{NS}/blockstates/manipulator_pillar.json', {'variants': {
    f'facing={d}': dict({'model': f'{NS}:block/' + ('manipulator_pillar_mirrored' if d in ('east', 'west') else 'manipulator_pillar')},
                        **({'y': y} if y else {}))
    for d, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}})
# the top half draws nothing (the mesh covers both blocks); a model with a particle texture only
w(f'assets/{NS}/models/block/manipulator_pillar_top.json', {'textures': {'particle': PILLAR_TEXTURE}})
block_state_simple('manipulator_pillar_top')

# ---------------------------------------------------------------- loot, tags, art
drop_self_loot('node_manipulator')
drop_self_loot('randomization_focus')
def loot_of(name, item):
    w(f'data/{NS}/loot_table/blocks/{name}.json', {
        'type': 'minecraft:block', 'random_sequence': f'{NS}:blocks/{name}',
        'pools': [{'rolls': 1.0, 'bonus_rolls': 0.0, 'conditions': [{'condition': 'minecraft:survives_explosion'}],
                   'entries': [{'type': 'minecraft:item', 'name': item}]}]})
# BlockStoneMachine.func_149650_a: the pillar parts drop the cosmetic block they were made from, meta 15 (ancient pedestal) and 11 (ancient stone).
loot_of('manipulator_pillar', f'{T}:pedestal_ancient')
loot_of('manipulator_pillar_top', f'{T}:stone_ancient')
tag = r('data/minecraft/tags/block/mineable/pickaxe.json')
for name in ('node_manipulator', 'randomization_focus', 'manipulator_pillar', 'manipulator_pillar_top'):
    if f'{NS}:{name}' not in tag['values']:
        tag['values'].append(f'{NS}:{name}')
w('data/minecraft/tags/block/mineable/pickaxe.json', tag)
# Gadomancy's own art (LGPL), unaltered.
copy_from_gad({'textures/blocks/manipulator_top.png': 'block/node_manipulator_top.png',
               'textures/blocks/manipulator_side.png': 'block/node_manipulator_side.png',
               'textures/models/manipulation_focus_0.png': 'block/randomization_focus.png'})
