"""Generates G1-2a data: the Aura Pylon and Peak (arcane recipes, research entry, item aspects, blockstates, block and item models, loot, tags, art).

Gadomancy 1.7.10 is LGPL (credit Makeo and the Gadomancy team, never monetise). Models are converted from the original's Techne
models (client/models/ModelAuraPylon{,Bottom,Top}.java) by tools/pylon_models.py (kept below): every box with its texture offset,
its rotation point and rotations, drawn four times rotated by 90 degrees about the block centre as RenderTileAuraPylon did. Block model JSON
allows one rotation axis in steps of 22.5 degrees, so tilted boxes are rounded to the nearest legal angle (documented in PORT_STATUS).
Original sources: RegisteredRecipes.java:630-665 (recipes), :53-59 (cost), :440-451 (display), RegisteredResearches.java:548-568.
TC4 -> Thaumaturge: blockTube meta 6 (directional) -> tube_oneway, magical log meta 1 (silverwood) -> log_silverwood, blockJar 0 -> jar_normal,
alumentum -> alumentum, nitor -> nitor_yellow, TUBEFILTER (advanced tubes) -> thaumaturge:tubes.
Run from the module root after gen_all.py has written the category (gen_g1_cores.py first: this uses nothing of it).
"""
import sys, os, math
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

# ---------------------------------------------------------------- recipes
FIRE_CORE = {'type': 'neoforge:components', 'items': f'{NS}:aura_core', 'components': {f'{NS}:core_type': 'fire'}}
arcane_shaped('aura_pylon', 'aura_pylon', ['TST', 'S S', 'TJT'],
              {'T': it('tube_oneway'), 'S': it('log_silverwood'), 'J': it('jar_normal')},
              [('ordo', 80), ('aqua', 50), ('ignis', 50), ('aer', 50)], 'aura_pylon')
arcane_shaped('pylon_peak', 'aura_pylon', [' N ', 'ACA', ' P '],
              {'A': it('alumentum'), 'N': it('nitor_yellow'), 'C': FIRE_CORE, 'P': {'item': f'{NS}:aura_pylon'}},
              [('ordo', 90), ('ignis', 120), ('aer', 70)], 'pylon_peak')

# ---------------------------------------------------------------- research
# AURA_PYLON: (0, 9), complexity 2, hidden, parents AURA_CORE and TUBEFILTER, ordo 12 auram 20 praecantatio 12 machina 8, icon the peak.
# Stage 0: page 1. Stage 1: both arcane recipes, page 4 and the construct (1 x 4 x 1: the peak over three pylons, 150 of each primal).
entry('aura_pylon', 0, 9, f'{NS}:pylon_peak', [f'{NS}:aura_core', f'{T}:tubes'],
      [('ordo', 12), ('auram', 20), ('praecantatio', 12), ('machina', 8)],
      [f'{NS}:arcane_workbench/aura_pylon', f'{NS}:arcane_workbench/pylon_peak'], meta=['hidden'], complexity=2, stages=2)
path = f'data/{NS}/thaumaturge/research_entry/aura_pylon.json'
e = r(path)
e['stages'][1]['construct'] = {'x_size': 1, 'y_size': 4, 'z_size': 1,
                               'cells': [f'{NS}:pylon_peak', f'{NS}:aura_pylon', f'{NS}:aura_pylon', f'{NS}:aura_pylon'],
                               'cost': aspects([(p, 150) for p in PRIMALS])}
w(path, e)

# ---------------------------------------------------------------- aspects (scanning): RegisteredItems.java:117-122
add_item_aspects('aura_pylon', [('aqua', 10), ('praecantatio', 12), ('vacuos', 4), ('machina', 4)])
add_item_aspects('pylon_peak', [('ignis', 10), ('auram', 12), ('praecantatio', 8), ('lux', 4), ('machina', 4)])

# ---------------------------------------------------------------- Techne boxes (original model classes)
CONDUIT = [  # name, u, v, (x, y, z), (w, h, d), rotation point, ry, rx
    ('lowerconduit', 9, 0, (0, 0, .2), (6, 1, 1), (6, 20, 7), 2.356194, 0),
    ('inlower1', 9, 3, (0, 0, 0), (1, 1, 3), (3, 20, 3), math.pi, 0),
    ('inlower2', 9, 11, (0, 0, 0), (3, 1, 1), (3, 20, 3), math.pi, 0),
    ('outlowersmooth2', 9, 8, (0, 0, .1), (2, 1, 1), (5, 20, 7), 1.919862, 0),
    ('outlowersmooth1', 9, 8, (-.5, 0, .2), (2, 1, 1), (6, 20, 6), math.pi * 8 / 9, 0),
    ('inlowersmooth1', 9, 14, (.25, 0, -.5), (1, 1, 2), (2, 20, 2), .3490659, 0),
    ('inlowersmooth2', 9, 14, (.15, 0, .3), (1, 1, 2), (1, 20, 3), 1.22173, 0)]
UPPER = [
    ('upperconduit', 9, 0, (0, 0, .2), (6, 1, 1), (6, 11, 7), 2.356194, 0),
    ('inupper2', 9, 11, (0, 0, 0), (3, 1, 1), (3, 11, 3), math.pi, 0),
    ('inupper1', 9, 3, (0, 0, 0), (1, 1, 3), (3, 11, 3), math.pi, 0),
    ('outuppersmooth1', 9, 8, (-.5, 0, .2), (2, 1, 1), (6, 11, 6), math.pi * 8 / 9, 0),
    ('outuppersmooth2', 9, 8, (0, 0, .1), (2, 1, 1), (5, 11, 7), 1.919862, 0),
    ('inuppersmooth1', 9, 14, (.25, 0, -.5), (1, 1, 2), (2, 11, 2), .3490659, 0),
    ('inuppersmooth2', 9, 14, (.15, 0, .3), (1, 1, 2), (1, 11, 3), 1.22173, 0)]
MIDDLE = [('outerpylon', 0, 0, (0, 0, 0), (2, 16, 2), (5, 8, 5), 0, 0)] + CONDUIT + UPPER
BASE = MIDDLE + [
    ('base', 0, 22, (0, 0, 0), (8, 2, 8), (0, 22, 0), 0, 0),
    ('baseornament', 16, 14, (0, 0, .2), (2, 1, 6), (-1, 21, 0), 0, -0.1630138),
    ('pylonorn1', 18, 3, (0, -4, 0), (2, 3, 1), (5, 23.5, 7), 0, math.pi / 12),
    ('pylonorn2', 18, 3, (0, -4, -1), (2, 3, 1), (5, 23.5, 5), 0, -math.pi / 12),
    ('pylonorn3', 18, 3, (0, -4, 0), (2, 3, 1), (7, 23.5, 7), 1.570796, math.pi / 12),
    ('pylonorn4', 18, 3, (0, -4, 0), (2, 3, 1), (5, 23.5, 5), -1.570796, math.pi / 12)]
PEAK = [('outerpylon', 0, 0, (0, 0, 0), (2, 8, 2), (5, 16, 5), 0, 0)] + CONDUIT + [
    ('outerpylonmiddle1', 0, 11, (0, 0, 0), (2, 4, 1), (5, 12, 5), 0, 0),
    ('outerpylonmiddle2', 0, 17, (0, 0, 0), (1, 4, 1), (5, 12, 6), 0, 0),
    ('outerpylonupper', 5, 17, (0, 0, 0), (1, 4, 1), (5, 8, 5), 0, 0)]

# ---------------------------------------------------------------- conversion to block model elements
def mm(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]

def mv(m, v):
    return [sum(m[i][k] * v[k] for k in range(3)) for i in range(3)]

def rx(t):
    c, s = math.cos(t), math.sin(t)
    return [[1, 0, 0], [0, c, -s], [0, s, c]]

def ry(t):
    c, s = math.cos(t), math.sin(t)
    return [[c, 0, s], [0, 1, 0], [-s, 0, c]]

def rz(t):
    c, s = math.cos(t), math.sin(t)
    return [[c, -s, 0], [s, c, 0], [0, 0, 1]]

def axis_rot(axis, deg):
    return {'x': rx, 'y': ry, 'z': rz}[axis](math.radians(deg))

def cube_rotations():
    """The 24 proper rotations of the cube (signed permutation matrices, determinant 1)."""
    import itertools
    out = []
    for perm in itertools.permutations(range(3)):
        for signs in itertools.product((1, -1), repeat=3):
            m = [[0] * 3 for _ in range(3)]
            for i in range(3):
                m[i][perm[i]] = signs[i]
            det = (m[0][0] * (m[1][1] * m[2][2] - m[1][2] * m[2][1]) - m[0][1] * (m[1][0] * m[2][2] - m[1][2] * m[2][0])
                   + m[0][2] * (m[1][0] * m[2][1] - m[1][1] * m[2][0]))
            if det == 1:
                out.append(m)
    return out
CUBE = cube_rotations()

def fro(a, b):
    return sum((a[i][j] - b[i][j]) ** 2 for i in range(3) for j in range(3))

# vanilla FaceInfo vertex order per direction: (x, y, z) each 0 = min, 1 = max of the element
FACE_VERTS = {
    'down': [(0, 0, 1), (0, 0, 0), (1, 0, 0), (1, 0, 1)], 'up': [(0, 1, 0), (0, 1, 1), (1, 1, 1), (1, 1, 0)],
    'north': [(1, 1, 0), (1, 0, 0), (0, 0, 0), (0, 1, 0)], 'south': [(0, 1, 1), (0, 0, 1), (1, 0, 1), (1, 1, 1)],
    'west': [(0, 1, 0), (0, 0, 0), (0, 0, 1), (0, 1, 1)], 'east': [(1, 1, 1), (1, 0, 1), (1, 0, 0), (1, 1, 0)]}
DIRS = {(1, 0, 0): 'east', (-1, 0, 0): 'west', (0, 1, 0): 'up', (0, -1, 0): 'down', (0, 0, 1): 'south', (0, 0, -1): 'north'}

def box_faces(u, v, dx, dy, dz):
    """The six ModelBox quads (1.7.10): normal in box coords, vertices as (x, y, z) selectors (0 = min, 1 = max) in order, and (u1, v1, u2, v2)."""
    ver = {0: (0, 0, 0), 1: (1, 0, 0), 2: (1, 1, 0), 3: (0, 1, 0), 4: (0, 0, 1), 5: (1, 0, 1), 6: (1, 1, 1), 7: (0, 1, 1)}
    q = [((1, 0, 0), [5, 1, 2, 6], (u + dz + dx, v + dz, u + dz + dx + dz, v + dz + dy)),
         ((-1, 0, 0), [0, 4, 7, 3], (u, v + dz, u + dz, v + dz + dy)),
         ((0, -1, 0), [5, 4, 0, 1], (u + dz, v, u + dz + dx, v + dz)),
         ((0, 1, 0), [2, 3, 7, 6], (u + dz + dx, v + dz, u + dz + dx + dx, v)),
         ((0, 0, -1), [1, 0, 3, 2], (u + dz, v + dz, u + dz + dx, v + dz + dy)),
         ((0, 0, 1), [4, 5, 6, 7], (u + dz + dx + dz, v + dz, u + dz + dx + dz + dx, v + dz + dy))]
    out = []
    for n, idx, (u1, v1, u2, v2) in q:
        uvs = [(u2, v1), (u1, v1), (u1, v2), (u2, v2)]
        out.append((n, [ver[i] for i in idx], uvs))
    return out

def convert(boxes, frame, texture):
    """Elements for one model drawn four times (90 degree steps). frame 'mid': block = (8+vx, vy-8, 8+vz); 'top': (8+vx, 24-vy, 8-vz)."""
    flin = [[1, 0, 0], [0, 1, 0], [0, 0, 1]] if frame == 'mid' else [[1, 0, 0], [0, -1, 0], [0, 0, -1]]
    off = (8, -8, 8) if frame == 'mid' else (8, 24, 8)
    elements = []
    worst = 0.0
    for i in range(4):
        rot_i = ry(math.radians(90 * i))
        for name, u, v, (x, y, z), (dx, dy, dz), rp, ang_y, ang_x in boxes:
            local = mm(ry(ang_y), rx(ang_x))
            lin = mm(rot_i, mm(flin, local))

            def place(p):  # box-local point -> block pixels
                m = mv(local, p)
                m = [m[0] + rp[0], m[1] + rp[1], m[2] + rp[2]]
                f = mv(flin, m)
                f = [f[0] + off[0], f[1] + off[1], f[2] + off[2]]
                g = mv(rot_i, [f[0] - 8, f[1], f[2] - 8])
                return [g[0] + 8, g[1], g[2] + 8]
            half = (dx / 2, dy / 2, dz / 2)
            centre_local = (x + half[0], y + half[1], z + half[2])
            best = None
            for P in CUBE:
                for axis in 'xyz':
                    for ang in (-45, -22.5, 0, 22.5, 45):
                        d = fro(lin, mm(axis_rot(axis, ang), P))
                        if best is None or d < best[0] - 1e-9:
                            best = (d, P, axis, ang)
            d, P, axis, ang = best
            worst = max(worst, d)
            O = place(centre_local)
            ext = [abs(c) for c in mv(P, half)]
            lo = [O[k] - ext[k] for k in range(3)]
            hi = [O[k] + ext[k] for k in range(3)]
            el = {'from': [round(c, 4) for c in lo], 'to': [round(c, 4) for c in hi], 'faces': {}}
            if ang:
                el['rotation'] = {'origin': [round(c, 4) for c in O], 'axis': axis, 'angle': ang}
            for n, verts, uvs in box_faces(u, v, dx, dy, dz):
                dn = tuple(int(round(c)) for c in mv(P, n))
                face = DIRS[dn]
                # element-frame corner of each original vertex, as min/max selectors
                orig = []
                for sel, (uu, vv) in zip(verts, uvs):
                    pt = [(x, y, z)[k] + (dx, dy, dz)[k] * sel[k] - centre_local[k] for k in range(3)]
                    q = mv(P, pt)
                    orig.append((tuple(1 if q[k] > 0 else 0 for k in range(3)), (uu, vv)))
                table = {c: uv for c, uv in orig}
                want = [table[c] for c in FACE_VERTS[face]]
                us = sorted({p[0] for p in want}); vs = sorted({p[1] for p in want})
                found = None
                for U1, U2 in ((us[0], us[-1]), (us[-1], us[0])):
                    for V1, V2 in ((vs[0], vs[-1]), (vs[-1], vs[0])):
                        for r in (0, 90, 180, 270):
                            ok = True
                            for k in range(4):
                                s = (k + r // 90) % 4
                                gu = U1 if s in (0, 1) else U2
                                gv = V1 if s in (0, 3) else V2
                                if abs(gu - want[k][0]) > 1e-9 or abs(gv - want[k][1]) > 1e-9:
                                    ok = False; break
                            if ok and found is None:
                                found = (U1, V1, U2, V2, r)
                if found is None:
                    print('no uv match', name, face); found = (us[0], vs[0], us[-1], vs[-1], 0)
                U1, V1, U2, V2, r = found
                fobj = {'uv': [U1 / 2, V1 / 2, U2 / 2, V2 / 2], 'texture': '#tex'}
                if r:
                    fobj['rotation'] = r
                el['faces'][face] = fobj
            elements.append(el)
    return elements

def model(name, boxes, frame, tex):
    w(f'assets/{NS}/models/block/{name}.json', {
        'render_type': 'minecraft:cutout', 'textures': {'tex': f'{NS}:block/{tex}', 'particle': f'{NS}:block/{tex}'},
        'elements': convert(boxes, frame, tex)})

model('aura_pylon', MIDDLE, 'mid', 'aura_pylon')
model('aura_pylon_base', BASE, 'top', 'aura_pylon_base')
model('pylon_peak', PEAK, 'top', 'aura_pylon_peak')

# blockstates: the base plate is drawn on the input pylon and on any lowest pylon (RenderTileAuraPylon)
variants = {}
for role in ('none', 'input', 'middle', 'master'):
    for base in ('true', 'false'):
        m = 'aura_pylon_base' if role == 'input' or base == 'true' else 'aura_pylon'
        variants[f'base={base},role={role}'] = {'model': f'{NS}:block/{m}'}
w(f'assets/{NS}/blockstates/aura_pylon.json', {'variants': variants})
w(f'assets/{NS}/blockstates/pylon_peak.json', {'variants': {'formed=true': {'model': f'{NS}:block/pylon_peak'},
                                                           'formed=false': {'model': f'{NS}:block/pylon_peak'}}})
w(f'assets/{NS}/models/item/aura_pylon.json', {'parent': f'{NS}:block/aura_pylon_base'})
w(f'assets/{NS}/models/item/pylon_peak.json', {'parent': f'{NS}:block/pylon_peak'})
drop_self_loot('aura_pylon')
drop_self_loot('pylon_peak')
w('data/minecraft/tags/block/mineable/pickaxe.json', {'replace': False, 'values': [f'{NS}:aura_pylon', f'{NS}:pylon_peak']})
copy_from_gad({'textures/models/aura_pylon.png': 'block/aura_pylon.png',
               'textures/models/aura_pylon_base.png': 'block/aura_pylon_base.png',
               'textures/models/aura_pylon_peak.png': 'block/aura_pylon_peak.png',
               # G1-2b: the original's soft glow blob for wisps and orbitals (LGPL), blur on as in the original
               'textures/fx/flow_large.png': 'fx/flow_large.png',
               'textures/fx/flow_large.png.mcmeta': 'fx/flow_large.png.mcmeta'})
