"""Techne model conversion shared by the Gadomancy generators (moved out of gen_g3_logistics.py, unchanged).

convert(boxes, tex, flin, off): the boxes of a Techne model (B(...)) as block model elements; glrot / blockstate_turn / variant: the vanilla
blockstate turns. Importing has no side effects.
"""
import math, itertools

# ---------------------------------------------------------------- Techne boxes -> block model elements
# A box: (u, v, (x, y, z), (dx, dy, dz), rotation point, (rx, ry, rz)) in model pixels, texture size TEX x TEX, every box mirrored
# (Techne's default: field_78809_i = true). Mirroring swaps the two x faces and flips the x of every vertex (ModelBox).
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

FACE_VERTS = {
    'down': [(0, 0, 1), (0, 0, 0), (1, 0, 0), (1, 0, 1)], 'up': [(0, 1, 0), (0, 1, 1), (1, 1, 1), (1, 1, 0)],
    'north': [(1, 1, 0), (1, 0, 0), (0, 0, 0), (0, 1, 0)], 'south': [(0, 1, 1), (0, 0, 1), (1, 0, 1), (1, 1, 1)],
    'west': [(0, 1, 0), (0, 0, 0), (0, 0, 1), (0, 1, 1)], 'east': [(1, 1, 1), (1, 0, 1), (1, 0, 0), (1, 1, 0)]}
DIRS = {(1, 0, 0): 'east', (-1, 0, 0): 'west', (0, 1, 0): 'up', (0, -1, 0): 'down', (0, 0, 1): 'south', (0, 0, -1): 'north'}

def box_faces(u, v, dx, dy, dz, mirror):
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
        sels = [ver[i] for i in idx]
        if mirror:
            sels = [(1 - s[0], s[1], s[2]) for s in sels]
            n = (-n[0], n[1], n[2])
        out.append((n, sels, uvs))
    return out

def convert(boxes, tex, flin, off, mirror=True):
    """Elements of one model. A model point p (pixels) becomes block pixels flin * p + off."""
    k = 16.0 / tex
    elements = []
    worst = 0.0
    for name, u, v, (x, y, z), (dx, dy, dz), rp, (ax, ay, az), keep in boxes:
        local = mm(rz(az), mm(ry(ay), rx(ax)))
        lin = mm(flin, local)

        def place(p):
            m = mv(local, p)
            m = [m[0] + rp[0], m[1] + rp[1], m[2] + rp[2]]
            f = mv(flin, m)
            return [f[0] + off[0], f[1] + off[1], f[2] + off[2]]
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
        if d > 1e-6:
            print('rotation rounded for', name, d)
        O = place(centre_local)
        ext = [abs(c) for c in mv(P, half)]
        el = {'from': [round(O[i] - ext[i], 4) for i in range(3)], 'to': [round(O[i] + ext[i], 4) for i in range(3)], 'faces': {}}
        if ang:
            el['rotation'] = {'origin': [round(c, 4) for c in O], 'axis': axis, 'angle': ang}
        for n, verts, uvs in box_faces(u, v, dx, dy, dz, mirror):
            if keep is not None and n not in keep:
                continue
            dn =tuple(int(round(c)) for c in mv(P, n))
            face = DIRS[dn]
            # a face with a zero side has no area
            spans = [e for i, e in enumerate((dx, dy, dz)) if abs(n[i]) != 1]
            if 0 in spans:
                continue
            orig = []
            for sel, (uu, vv) in zip(verts, uvs):
                pt = [sel[i] - 0.5 for i in range(3)]   # unit-cube corner (works for a box with a zero side too)
                q = mv(P, pt)
                orig.append((tuple(1 if q[i] > 0 else 0 for i in range(3)), (uu, vv)))
            table = {c: uv for c, uv in orig}
            want = [table[c] for c in FACE_VERTS[face]]
            us = sorted({p[0] for p in want}); vs = sorted({p[1] for p in want})
            found = None
            for U1, U2 in ((us[0], us[-1]), (us[-1], us[0])):
                for V1, V2 in ((vs[0], vs[-1]), (vs[-1], vs[0])):
                    for r in (0, 90, 180, 270):
                        ok = True
                        for i in range(4):
                            s = (i + r // 90) % 4
                            gu = U1 if s in (0, 1) else U2
                            gv = V1 if s in (0, 3) else V2
                            if abs(gu - want[i][0]) > 1e-9 or abs(gv - want[i][1]) > 1e-9:
                                ok = False; break
                        if ok and found is None:
                            found = (U1, V1, U2, V2, r)
            if found is None:
                print('no uv match', name, face); found = (us[0], vs[0], us[-1], vs[-1], 0)
            U1, V1, U2, V2, r = found
            fobj = {'uv': [round(U1 * k, 4), round(V1 * k, 4), round(U2 * k, 4), round(V2 * k, 4)], 'texture': '#tex'}
            if r:
                fobj['rotation'] = r
            el['faces'][face] = fobj
        elements.append(el)
    return elements

def B(name, u, v, x, y, z, dx, dy, dz, rpx, rpy, rpz, rotx=0.0, roty=0.0, rotz=0.0, keep=None):
    """keep: only the faces with these (post-mirror) model normals, or None for all six."""
    return (name, u, v, (x, y, z), (dx, dy, dz), (rpx, rpy, rpz), (rotx, roty, rotz), keep)

# ---------------------------------------------------------------- blockstate turns
# Vanilla blockstate (x, y) is Ry(-y) * Rx(-x) in right-handed maths about the block centre (G3-1 verified: x 90 sends DOWN to SOUTH, then y 90 SOUTH to WEST).
def glrot(deg, axis):
    a = math.radians(deg)
    n = math.sqrt(sum(c * c for c in axis)); ux, uy, uz = (c / n for c in axis)
    c, s = math.cos(a), math.sin(a); t = 1 - c
    return [[t * ux * ux + c, t * ux * uy - s * uz, t * ux * uz + s * uy],
            [t * ux * uy + s * uz, t * uy * uy + c, t * uy * uz - s * ux],
            [t * ux * uz - s * uy, t * uy * uz + s * ux, t * uz * uz + c]]

def blockstate_turn(A):
    for x in (0, 90, 180, 270):
        for y in (0, 90, 180, 270):
            M = mm(ry(math.radians(-y)), rx(math.radians(-x)))
            if fro(M, A) < 1e-6:
                return x, y
    raise SystemExit('no blockstate turn for ' + str(A))

def variant(model, x, y):
    v = {'model': model}
    if x:
        v['x'] = x
    if y:
        v['y'] = y
    return v
