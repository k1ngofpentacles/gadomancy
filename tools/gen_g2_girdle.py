"""Generates the Runic Golem Girdle's worn look (G2-1 look pass): the mesh a golem wears and the rune strip that glows on it.
Run from the module root (via gen_all.py).

The mesh is in the host's `thaumaturge_mesh` format (version 1, quads of position + uv + normal, as the host's own
golem_accessory_bowtie.ttmesh and golem_color_band.ttmesh), in the host's BODY anchor space: x -0.25..0.25, y 0 (hips) .. 0.375
(neck), z -0.1875 (front) .. 0.1875, units of blocks. Its `texture_slot` names a texture file directly.

Art (tools/art-style rule 1, same item type: reference and tint): the belt and buckle take their pixels from the host's own
fancy girdle sprite BY REFERENCE (the slot names thaumaturge:textures/item/girdle_fancy.png; nothing of it is copied here), mapped
texel for texel: a run of its leather for the strap, its gold buckle with the gem for the clasp. Our own pixels are only the
rune strip: a row of angular marks two texels tall (the strap's height at the golem skin's density), drawn below.

Placement: the strap sits two texels tall on top of the host's dye colour band (y 0.019..0.075), so a dyed golem shows both. The
armoured addon's breastplate (y 0.125..0.3125, out to z 0.25) covers the strap's upper part like a belt under a cuirass: what
shows there is the strap's lower edge and the foot of the buckle.
"""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

HOST_GIRDLE = f'{T}:textures/item/girdle_fancy.png'
RUNES = f'{NS}:textures/entity/golem/runic_girdle_runes.png'

X, Z = 0.2625, 0.2           # strap half extents (the body is 0.25 x 0.1875)
Y0, Y1 = 0.0775, 0.2025     # two texels tall, resting on the dye colour band
GLOW = 0.003                 # the rune layer floats this far off the strap
BX, BY0, BY1 = 0.09375, 0.06, 0.21625   # buckle: 3 x 2.5 texels (the sprite's 6 x 5 clasp at half size)
BZ = 0.2575                  # proud of the armoured addon's breastplate (z 0.25), so its lower edge shows under the cuirass


def px(u, v, size=16.0):
    """Sprite pixel corner (from the top left) -> mesh uv (the host flips v when drawing)."""
    return [u / size, 1.0 - v / size]


def quad(corners, uvs, normal):
    out = []
    for c, uv in zip(corners, uvs):
        out += list(c) + list(uv) + list(normal)
    return out


def uv_rect(u0, u1, v_bottom, v_top, size=16.0):
    """uvs for corners in the order (start, bottom), (start, top), (end, top), (end, bottom)."""
    return [px(u0, v_bottom, size), px(u0, v_top, size), px(u1, v_top, size), px(u1, v_bottom, size)]


def ring(x, z, y0, y1, uvs):
    """The four outward faces of a box (front, right, back, left), windings as the host's colour band. uvs: one uv_rect per face."""
    return [
        quad([(-x, y0, -z), (-x, y1, -z), (x, y1, -z), (x, y0, -z)], uvs[0], (0, 0, -1)),
        quad([(x, y0, -z), (x, y1, -z), (x, y1, z), (x, y0, z)], uvs[1], (1, 0, 0)),
        quad([(x, y0, z), (x, y1, z), (-x, y1, z), (-x, y0, z)], uvs[2], (0, 0, 1)),
        quad([(-x, y0, z), (-x, y1, z), (-x, y1, -z), (-x, y0, -z)], uvs[3], (-1, 0, 0)),
    ]


def caps(x, z, y0, y1, top_uv, bottom_uv):
    return [
        quad([(-x, y1, -z), (-x, y1, z), (x, y1, z), (x, y1, -z)], top_uv, (0, 1, 0)),
        quad([(-x, y0, z), (-x, y0, -z), (x, y0, -z), (x, y0, z)], bottom_uv, (0, -1, 0)),
    ]


# Strap: the sprite's left arc is its best-lit run of leather (columns 2..3, rows 6..10, mid browns that stand off both the dark
# wooden golem and the pale silverwood one). It runs down the sprite, so the strap takes it turned a quarter: sprite rows along the
# strap, column 2 on the strap's upper texel. Each face is two halves mirrored about its middle, so no half is longer than the arc
# (4.2 texels) and the seams meet on the same row; the buckle sits over the front seam. 16 texels to a block.
FRONT_W, SIDE_W = 2 * X * 16, 2 * Z * 16     # 8.4 and 6.4 texels


def strap_face(start, end, normal):
    """start, end: (x, z) of the face's two vertical edges, in the winding's order."""
    mid = ((start[0] + end[0]) / 2.0, (start[1] + end[1]) / 2.0)
    half = 16.0 * (abs(end[0] - start[0]) + abs(end[1] - start[1])) / 2.0
    out = []
    for a, b, r0, r1 in ((start, mid, 6.0, 6.0 + half), (mid, end, 6.0 + half, 6.0)):
        out.append(quad([(a[0], Y0, a[1]), (a[0], Y1, a[1]), (b[0], Y1, b[1]), (b[0], Y0, b[1])],
                        [px(4, r0), px(2, r0), px(2, r1), px(4, r1)], normal))
    return out


strap = (strap_face((-X, -Z), (X, -Z), (0, 0, -1)) + strap_face((X, -Z), (X, Z), (1, 0, 0))
         + strap_face((X, Z), (-X, Z), (0, 0, 1)) + strap_face((-X, Z), (-X, -Z), (-1, 0, 0))
         + caps(X, Z, Y0, Y1, uv_rect(2, 3, 8, 7), uv_rect(4, 5, 8, 7)))

# Buckle: the sprite's clasp, columns 5..10, rows 9..13 (its lower corners are transparent, so the plate tapers as drawn).
buckle = [
    quad([(-BX, BY0, -BZ), (-BX, BY1, -BZ), (BX, BY1, -BZ), (BX, BY0, -BZ)], uv_rect(5, 11, 14, 9), (0, 0, -1)),
    quad([(BX, BY0 + 0.03125, -BZ), (BX, BY1, -BZ), (BX, BY1, -Z), (BX, BY0 + 0.03125, -Z)], uv_rect(10, 11, 13, 10), (1, 0, 0)),
    quad([(-BX, BY0 + 0.03125, -Z), (-BX, BY1, -Z), (-BX, BY1, -BZ), (-BX, BY0 + 0.03125, -BZ)], uv_rect(5, 6, 13, 10), (-1, 0, 0)),
    quad([(-BX, BY1, -BZ), (-BX, BY1, -Z), (BX, BY1, -Z), (BX, BY1, -BZ)], uv_rect(5, 11, 10, 9), (0, 1, 0)),
]

# Rune layer: one strip wrapped once round the strap, 32 x 2 texels for a 29.6 texel girth.
u = [0, FRONT_W, FRONT_W + SIDE_W, 2 * FRONT_W + SIDE_W, 2 * FRONT_W + 2 * SIDE_W]
runes = ring(X + GLOW, Z + GLOW, Y0, Y1,          # v runs over the strip's own two texels
             [[[u[i] / 32.0, 0.0], [u[i] / 32.0, 1.0], [u[i + 1] / 32.0, 1.0], [u[i + 1] / 32.0, 0.0]] for i in range(4)])

ATTR = ['position', 'uv', 'normal']
w(f'assets/{NS}/models/mesh/golem_accessory_runic_golem_girdle.ttmesh', {
    'format': 'thaumaturge_mesh', 'version': 1, 'parts': [
        {'name': 'strap', 'texture_slot': HOST_GIRDLE, 'attributes': ATTR, 'quads': strap},
        {'name': 'buckle', 'texture_slot': HOST_GIRDLE, 'attributes': ATTR, 'quads': buckle},
        {'name': 'sheen_runes', 'texture_slot': RUNES, 'attributes': ATTR, 'quads': runes},
    ]})

# The rune strip (our own pixels): drawn additively by the renderer, so black adds nothing. A dim wash over the whole strap (the
# sheen) and brighter angular marks, two texels tall, with gaps between them; the buckle covers texels 3..5 of the front.
GLYPHS = [('X.', 'XX'), ('.X', 'X.'), ('XX', '.X'), ('X.X', '.X.'), ('X.', '.X'), ('.X.', 'X.X'), ('XX', 'X.'), ('.X', 'XX')]
MARKS = ['.', '.']
for top, bottom in GLYPHS:           # glyphs two texels apart, so each reads as its own mark
    MARKS = [MARKS[0] + top + '..', MARKS[1] + bottom + '..']
MARKS = [row.ljust(32, '.')[:32] for row in MARKS]
WASH = (3, 6, 16, 255)               # kept low: the strap must still read as the host's brown leather
MARK = (38, 62, 140, 255)
write_png(os.path.join(A, 'textures/entity/golem/runic_girdle_runes.png'), 32, 2,
          [MARK if ch == 'X' else WASH for row in MARKS for ch in row])
print('g2 girdle: mesh + rune strip')
