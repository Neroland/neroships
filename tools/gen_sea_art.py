#!/usr/bin/env python3
"""The corsair, the sea monsters and the hull damage sheet: models, textures and the Java that builds the models.

Each model is a spec below: named parts (parent, pivot, rotation) made of cubes, each cube with a painter. The
script packs every cube's box UV on the model's sheet, paints it from the cube's own 3D positions (so patterns run
on over the edges), and writes

  common/src/main/resources/assets/neroships/textures/entity/<name>.png     the sheets, some with a _glow sheet
  common/src/main/java/za/co/neroland/neroships/client/sea/SeaModels.java   between ``// gen:begin`` / ``// gen:end``

Model space is Minecraft's: one unit is a texel, y points down with the ground at 24, the front is -z and the
creature's right hand is at -x. Animation is hand-written Java that finds the parts by name (``*Rig.java``).

Usage, from the repo root:  python3 tools/gen_sea_art.py [--check]      (standard library only)
Look at the result with     python3 tools/preview_sea_models.py <folder>
"""

import argparse
import math
import sys
from pathlib import Path

TOOLS = Path(__file__).resolve().parent
REPO = TOOLS.parent
sys.path.insert(0, str(TOOLS))

from art import png  # noqa: E402
from art.paint import CLEAR, Img, at, blend, noise  # noqa: E402
from art.palette import (AZURE, BLACK, BRASS, CANVAS, GREEN, IRON, LIMED, MAHOGANY, PAPER, RED, ROPE, STEEL,  # noqa: E402
                         TARRED, WHITE, YELLOW, mix)

SHEETS = REPO / "common/src/main/resources/assets/neroships/textures/entity"
JAVA = REPO / "common/src/main/java/za/co/neroland/neroships/client/sea/SeaModels.java"
BEGIN, END = "    // gen:begin", "    // gen:end"

# --- palette --------------------------------------------------------------------------------------------------

WYRM = [mix(AZURE[i], GREEN[i], 0.55) for i in range(5)]                 # the wyrmscale item's own ramp
WYRM_BACK = [(6, 24, 34), (10, 46, 58), (18, 78, 90), (36, 122, 128), (86, 176, 166)]
WYRM_BELLY = [(104, 92, 66), (148, 134, 98), (190, 176, 134), (220, 208, 168), (240, 232, 200)]
CORAL = [(96, 24, 20), (156, 48, 30), (214, 86, 44), (242, 138, 72), (255, 196, 128)]
PLUM = [(30, 14, 36), (54, 26, 60), (86, 44, 88), (124, 70, 118), (170, 112, 156)]
PLUM_BELLY = [(110, 78, 98), (150, 112, 126), (188, 150, 154), (216, 184, 180), (238, 214, 204)]
RAGE = [(48, 6, 10), (92, 12, 14), (146, 26, 20), (196, 54, 32), (238, 112, 62)]
RAGE_BELLY = [(140, 60, 44), (184, 96, 66), (220, 134, 92), (242, 174, 126), (252, 212, 172)]
BONE = [(110, 98, 78), (152, 140, 114), (192, 180, 150), (222, 212, 186), (244, 238, 220)]
SHARK = [(22, 32, 46), (38, 54, 74), (60, 82, 106), (92, 118, 142), (138, 164, 182)]
SHARK_BELLY = [(120, 128, 130), (160, 168, 166), (196, 202, 196), (222, 226, 218), (242, 243, 236)]
MOUTH = [(44, 10, 20), (78, 20, 32), (118, 38, 48), (158, 66, 72), (196, 104, 104)]
TAN = [(110, 64, 40), (150, 94, 62), (188, 126, 86), (214, 156, 112), (236, 186, 144)]
RUDDY = [(114, 56, 40), (158, 86, 62), (200, 118, 88), (224, 148, 116), (242, 182, 150)]
DUSK = [(58, 34, 24), (84, 52, 36), (112, 74, 52), (138, 96, 70), (166, 122, 92)]
NAVY = [(16, 22, 40), (26, 36, 62), (40, 54, 88), (60, 78, 116), (92, 112, 148)]
TEAL_COAT = [(8, 30, 36), (14, 48, 56), (22, 72, 80), (38, 102, 108), (72, 142, 144)]
MOSS = [(24, 40, 22), (38, 62, 32), (58, 88, 46), (84, 118, 64), (118, 150, 92)]
GINGER = [(84, 32, 12), (126, 54, 20), (168, 80, 32), (200, 110, 52), (226, 146, 84)]
SAND = [(98, 82, 56), (132, 112, 78), (166, 144, 102), (194, 172, 130), (218, 200, 160)]
EYE_GOLD = (255, 214, 72, 255)
EYE_RED = (255, 74, 40, 255)
EYE_JADE = (112, 244, 150, 255)


# --- the spec's types ------------------------------------------------------------------------------------------

class C:
    """One cube: corner, whole-number size, painter; ``grow`` puffs it out without using more texels."""

    def __init__(self, x, y, z, w, h, d, paint, grow=0.0):
        self.at, self.size, self.paint, self.grow = (x, y, z), (w, h, d), paint, grow
        self.uv = None


class P:
    """One part: a named bone with its cubes."""

    def __init__(self, name, parent, pivot, rot=(0, 0, 0), cubes=()):
        self.name, self.parent, self.pivot, self.rot, self.cubes = name, parent, pivot, rot, list(cubes)


class Model:
    def __init__(self, name, doc, parts, themes=("",), glow=False):
        self.name, self.doc, self.parts, self.themes, self.glow = name, doc, parts, themes, glow
        self.size = None


class Texel:
    """What a painter is asked about: one texel, with where it lies on its face, its cube and its part."""
    __slots__ = ("face", "i", "j", "fw", "fh", "x", "y", "z", "lx", "ly", "lz", "w", "h", "d", "theme", "lit")

    @property
    def rim(self):
        """Texels to the nearest edge of the face."""
        return min(self.i, self.j, self.fw - 1 - self.i, self.fh - 1 - self.j)


# --- packing ---------------------------------------------------------------------------------------------------

def footprint(size):
    w, h, d = size
    return 2 * (w + d), d + h


def pack(model):
    """Skyline packing, tallest first, onto the smallest sheet that holds it all."""
    cubes = [c for p in model.parts for c in p.cubes]
    order = sorted(range(len(cubes)), key=lambda n: (-footprint(cubes[n].size)[1], -footprint(cubes[n].size)[0], n))
    for w, h in ((64, 32), (64, 64), (128, 64), (128, 128), (256, 128), (256, 256), (512, 256), (512, 512), (1024, 512)):
        sky, ok = [0] * w, True
        for n in order:
            fw, fh = footprint(cubes[n].size)
            best = None
            for x in range(0, w - fw + 1):
                top = max(sky[x:x + fw])
                if top + fh <= h and (best is None or top < best[1]):
                    best = (x, top)
            if best is None:
                ok = False
                break
            cubes[n].uv = best
            for x in range(best[0], best[0] + fw):
                sky[x] = best[1] + fh
        if ok:
            model.size = (w, h)
            return
    raise ValueError(model.name + " does not fit a sheet")


def faces(cube):
    """Every texel of a cube's box UV as (sheet x, sheet y, face, i, j, face width, face height, lx, ly, lz)."""
    (w, h, d), (u, v) = cube.size, cube.uv
    for j in range(d):
        for i in range(w):
            yield u + d + i, v + j, "top", i, j, w, d, i + 0.5, 0, d - j - 0.5
            yield u + d + w + i, v + j, "bottom", i, j, w, d, i + 0.5, h, d - j - 0.5
    for j in range(h):
        for i in range(d):
            yield u + i, v + d + j, "west", i, j, d, h, 0, j + 0.5, d - i - 0.5
            yield u + d + w + i, v + d + j, "east", i, j, d, h, w, j + 0.5, i + 0.5
        for i in range(w):
            yield u + d + i, v + d + j, "north", i, j, w, h, i + 0.5, j + 0.5, 0
            yield u + d + w + d + i, v + d + j, "south", i, j, w, h, w - i - 0.5, j + 0.5, d


def paint(model, theme):
    """Returns (sheet, glow sheet)."""
    sheet, glow = Img(*model.size), Img(*model.size)
    t = Texel()
    t.theme = theme
    for part in model.parts:
        for cube in part.cubes:
            (cx, cy, cz), (t.w, t.h, t.d) = cube.at, cube.size
            for (sx, sy, t.face, t.i, t.j, t.fw, t.fh, t.lx, t.ly, t.lz) in faces(cube):
                t.x, t.y, t.z, t.lit = cx + t.lx, cy + t.ly, cz + t.lz, False
                c = cube.paint(t)
                if c is not None:
                    sheet.set(sx, sy, c)
                    if t.lit:
                        glow.set(sx, sy, c)
    return sheet, glow


# --- painters --------------------------------------------------------------------------------------------------

def smooth(x, y, z, size, seed):
    """Value noise in 0..1 over a lattice of ``size`` texels."""
    x, y, z = x / size + 64, y / size + 64, z / size + 64
    ix, iy, iz = int(x), int(y), int(z)
    f = [v * v * (3 - 2 * v) for v in (x - ix, y - iy, z - iz)]
    out = 0.0
    for a in (0, 1):
        for b in (0, 1):
            for c in (0, 1):
                k = (f[0] if a else 1 - f[0]) * (f[1] if b else 1 - f[1]) * (f[2] if c else 1 - f[2])
                if k:
                    out += k * noise(ix + a, (iy + b) * 191 + (iz + c) * 7919, seed)
    return out


def grit(t, seed):
    return noise(int(t.x * 2) + 512, (int(t.y * 2) + 512) * 1031 + int(t.z * 2) + 512, seed)


def step(ramp, tone):
    """The ramp in half steps, for a pixel-art look rather than an airbrushed one."""
    return at(ramp, round(tone * 2.5) / 2.5)


FACE = {"top": 0.55, "bottom": -0.75, "north": 0.1, "south": -0.1, "east": 0.0, "west": 0.0}


def boxy(t, base=2.2, seed=1, rough=0.5, edges=0.5):
    """The light on made things: planes by face, lit top edges, dark bottom edges."""
    v = base + FACE[t.face] + (smooth(t.x, t.y, t.z, 3.5, seed) - 0.5) * rough * 1.6 + (grit(t, seed) - 0.5) * rough
    if t.face not in ("top", "bottom"):
        v += (0.5 - (t.j + 0.5) / t.fh) * 0.9
        if t.fh > 3:
            v += edges if t.j == 0 else -edges if t.j == t.fh - 1 else 0
        if t.fw > 3 and t.i in (0, t.fw - 1):
            v -= edges * 0.5
    return v


def plain(ramp, base=2.2, seed=1, rough=0.5, edges=0.5):
    return lambda t: step(ramp, boxy(t, base, seed, rough, edges))


def bone(seed=3, tip=0.0):
    """Horn and tooth: growth rings along the length, darker towards the root."""
    def fn(t):
        along = max((t.w, t.lx / t.w), (t.h, t.ly / t.h), (t.d, t.lz / t.d))[1]
        ring = -0.45 if int(t.x + t.y + t.z * 1.0) % 3 == 0 else 0.1
        return step(BONE, boxy(t, 2.4, seed, 0.3, 0.3) + ring + (along - 0.5) * tip)
    return fn


def body(back, belly, half, seed, line=0.25, spots=None, pattern=None, bias=0.0):
    """A round living body about its part's middle: dark back, pale belly, a ragged line between them.

    ``half`` is the body's half height; ``pattern(t)`` adds to the tone, ``spots`` is (ramp, share, size).
    """
    def fn(t):
        up = -t.y / half
        n = smooth(t.x, t.y, t.z, 6, seed) - 0.5
        fine = grit(t, seed + 1) - 0.5
        under = -up + n * 0.7 > line
        v = 2.0 + bias + up * (0.5 if under else 0.85) + n * 1.3 + fine * 0.55 + (0.25 if t.face == "top" else 0)
        if t.face == "bottom":
            v -= 0.45
        if pattern:
            v += pattern(t, under)
        ramp = belly if under else back
        if spots and not under and smooth(t.x + 31, t.y, t.z, spots[2], seed + 5) > 1 - spots[1]:
            ramp, v = spots[0], v - 0.2
        if abs(-up + n * 0.7 - line) < 0.08:
            return blend(step(back, v + 0.4), step(belly, v), 0.5)
        return step(ramp, v)
    return fn


def scales(strength=1.0, run=4, drop=3):
    """Overlapping scales laid along z on every face: a lit lip and a shadow under it."""
    def fn(t, under):
        if under:
            return (-0.9 if int(t.z + 400) % 4 == 0 else 0.3 if int(t.z + 400) % 4 == 1 else 0) * strength
        a = t.x if t.face in ("top", "bottom") else t.y
        row = math.floor(a / drop)
        c = (t.z + (run / 2 if row % 2 else 0)) % run
        return (-0.75 if c < 1 else 0.6 if c < 2 else 0.0) * strength + (-0.3 if a % drop < 1 else 0) * strength
    return fn


def fin(ramp, ray, seed, length_axis="y", tatter=3, lit_tip=False, reverse=False, arc=False):
    """A webbed fin: bony rays along ``length_axis`` with membrane between, torn at the free edge."""
    def fn(t):
        a, n = {"x": (t.lx, t.w), "y": (t.ly, t.h), "z": (t.lz, t.d)}[length_axis]
        across = {"x": t.lz if t.d > 1 else t.ly, "y": t.lz if t.d > 1 else t.lx, "z": t.ly if t.h > 1 else t.lx}[length_axis]
        root = (a / n) if reverse else 1 - a / n                         # 1 at the free edge
        c = int(across)
        spine = c % 4 == 1
        wide = {"x": t.d if t.d > 1 else t.h, "y": t.d if t.d > 1 else t.w, "z": t.h if t.h > 1 else t.w}[length_axis]
        bow = 0.45 + 0.55 * math.sin(math.pi * (0.12 + 0.66 * (across + 0.5) / wide)) if arc else 1
        reach = bow - (0 if spine else (tatter * (0.45 + 0.55 * noise(c, 3, seed))) / n)
        if root > reach:
            return None
        if spine:
            if lit_tip and root > 0.8:
                t.lit = True
                return EYE_JADE
            return step(ray, 3.0 - root * 1.2)
        v = 1.0 + root * 2.2 + (0.4 if c % 4 == 2 else 0) + (smooth(t.x, t.y, t.z, 3, seed) - 0.5) * 1.2
        return step(ramp, v)
    return fn


def teeth(up, seed, gap=3):
    """A row of teeth round the sides of an otherwise empty box. ``up``: they point up."""
    def fn(t):
        if t.face in ("top", "bottom", "south"):
            return None
        size = t.fh - (1 if noise(t.i // gap, 5, seed) > 0.55 else 0) - (1 if t.i // gap % 2 else 0)
        row = (t.fh - 1 - t.j) if up else t.j                              # 0 at the gum
        half = (gap / 2.0) * (1 - row / max(1, size))
        if row >= size or abs((t.i % gap) + 0.5 - gap / 2.0) > half:
            return None
        return step(BONE, 4.2 - (0.9 if row == 0 else 0) - (0.8 if t.i % gap == gap - 1 else 0))
    return fn


def eye(iris, slit="v", pupil=(14, 8, 10, 255), rim=None, only=None):
    """A lit eye with a slit pupil on the faces ``only``; ``rim`` colours its back."""
    def fn(t):
        if only and t.face not in only:
            return step(rim or BLACK, 1.5)
        cx, cy = (t.fw - 1) / 2.0, (t.fh - 1) / 2.0
        dx, dy = abs(t.i - cx) / (t.fw / 2.0), abs(t.j - cy) / (t.fh / 2.0)
        colour = iris(t) if callable(iris) else iris
        if dx * dx + dy * dy > 1.15:
            return step(rim or BLACK, 0.8)
        if (dx < 0.28 and dy < 0.85) if slit == "v" else (dy < 0.26 and dx < 0.85):
            return pupil
        t.lit = True
        r = math.hypot(dx, dy)
        return blend(colour, (255, 255, 236), 0.55 * max(0, 0.75 - r)) if r < 0.75 else blend(colour, (90, 20, 10), 0.45)
    return fn


# --- corsair ---------------------------------------------------------------------------------------------------

def head_paint(skin, face, hair, seed, side=""):
    """A head: skin all round, ``hair`` from the crown down to the nape, and the face from text."""
    legend = {"k": BLACK[0], "w": (236, 232, 220), "e": (40, 70, 86), "b": hair[1], "h": hair[2], "p": BLACK[1],
              "r": mix(skin[1], RED[2], 0.45), "s": skin[1], "l": skin[4], "g": BRASS[3], "c": skin[0]}

    def fn(t):
        if t.face == "north" and t.j < len(face) and t.i < len(face[t.j]) and face[t.j][t.i] != ".":
            return legend[face[t.j][t.i]] + (255,)
        hairy = t.face == "top" or (t.face == "south" and t.j < 6) or (
            t.face in ("east", "west") and (t.j < 2 or (t.lz > 4.6 and t.j < 6)))
        if hairy:
            return step(hair, boxy(t, 1.9, seed, 0.9))
        if t.face in ("east", "west"):
            if 3 <= t.lz < 5 and 3 <= t.j < 6:                             # the ear
                return step(skin, 3.2 if t.j < 5 else 1.2)
            if side == "strap" and t.j == 3:
                return BLACK[1] + (255,)
        return step(skin, boxy(t, 2.4, seed, 0.35, 0.3))
    return fn


def striped(a, b, seed, every=3, width=1):
    def fn(t):
        band = t.face not in ("top", "bottom") and int(t.y + 60) % every < width
        return step(b if band else a, boxy(t, 2.5, seed, 0.4))
    return fn


def ragged(ramp, seed, deep=3):
    """Cloth with a torn lower hem."""
    def fn(t):
        if t.face == "bottom" or (t.face != "top" and t.fh - t.j <= int(noise(t.i // 2 + int(t.z), 9, seed) * deep)):
            return None
        return step(ramp, boxy(t, 2.2, seed, 0.6))
    return fn


def boots(ramp, seed, cuff):
    def fn(t):
        if t.face not in ("top", "bottom"):
            if t.j < cuff:
                return step(ramp, 3.4 - t.j * 0.3 + (grit(t, seed) - 0.5) * 0.4)
            if t.j == cuff:
                return step(ramp, 0.3)
            if t.j >= t.fh - 1:
                return step(BLACK, 0.6)
        return step(ramp, boxy(t, 2.0, seed, 0.5))
    return fn


def vest(t):
    """The bosun: a sailcloth shirt under an open leather jerkin, a broad belt with a brass buckle."""
    if t.face in ("top", "bottom"):
        return step(MAHOGANY, boxy(t, 2.2, 21))
    if t.j >= t.fh - 3:
        mid = t.face == "north" and abs(t.i - (t.fw - 1) / 2) <= 1
        return step(BRASS, 3.6 - (t.j - t.fh + 3) * 0.7) if mid else step(TARRED, 2.2 - (t.j - t.fh + 3) * 0.7)
    if t.face == "north":
        open_ = 1.2 + t.j * 0.12
        off = abs(t.i - (t.fw - 1) / 2)
        if off <= open_:
            if t.j < 3 and off < 1:
                return step(RUDDY, 2.6)
            return step(CANVAS, 2.4 - (0.9 if off < 0.6 else 0) + (grit(t, 23) - 0.5) * 0.5)
        if off <= open_ + 1:
            return step(MAHOGANY, 0.5 if t.j % 2 else 3.6)                 # the stitched edge
    return step(MAHOGANY, boxy(t, 2.3, 22, 0.8))


def coat(front):
    """The captain's coat: sea teal faced with brass braid; ``front`` paints the lapels and buttons."""
    def fn(t):
        v = boxy(t, 2.1, 31, 0.45)
        if front and t.face == "north":
            off = abs(t.i - (t.fw - 1) / 2)
            if off < 1:
                return step(CANVAS, 3.2 - t.j * 0.18) if t.j < 7 else step(TARRED, 1.4)
            if off < 2:
                return step(BRASS, 2.8 - (t.j % 2) * 0.9)
            if off < 3 and t.j % 3 == 1:
                return step(BRASS, 3.8)
        if front and t.face == "south" and abs(t.i - (t.fw - 1) / 2) < 0.6:
            return step(TEAL_COAT, 0.4)
        if front and t.j >= t.fh - 2 and t.face not in ("top", "bottom"):
            return step(TARRED, 2.6 - (t.j - t.fh + 2))
        return step(TEAL_COAT, v)
    return fn


def coat_tail(t):
    if t.face in ("top", "bottom"):
        return step(TEAL_COAT, 1.2)
    if t.j == t.fh - 1 or (t.face in ("north", "south") and t.i in (0, t.fw - 1)):
        return step(BRASS, 2.4 + (0.6 if t.j % 2 else 0))
    return step(TEAL_COAT, boxy(t, 2.0 + (0.5 if t.i % 3 == 0 else -0.2), 33, 0.5))


def braid(base, seed):
    """Felt with a brass-braided edge, for the captain's hat."""
    def fn(t):
        if t.face not in ("top", "bottom") and t.j == 0:
            return step(BRASS, 3.2 - (t.i % 2) * 0.9)
        return step(base, boxy(t, 1.9, seed, 0.5))
    return fn


def plume(t):
    if noise(int(t.lz), int(t.ly), 41) > 0.72 and (t.ly < 1 or t.ly > t.h - 1):
        return None
    return step(WHITE, 2.2 + (0.9 if int(t.lz + t.ly) % 2 else -0.5))


def blade(seed, ramp=STEEL):
    """A blade with its edge down: a bright ground edge, a dark spine and a few nicks."""
    def fn(t):
        if t.face in ("east", "west"):
            if t.j == t.fh - 1:
                return step(WHITE, 4.0 if noise(t.i, 1, seed) < 0.85 else 1.6)
            return step(ramp, 2.0 if t.j == 0 else 3.4 + (0.6 if (t.i + t.j) % 5 == 0 else 0))
        return step(ramp, 3.6 if t.face == "bottom" else 1.4)
    return fn


def corsair():
    parts = [P("body", None, (0, 13, 0)), P("head", "body", (0, -11, 0)),
             P("arm_r", "body", (-5, -9.5, 0)), P("forearm_r", "arm_r", (0, 5, 0)),
             P("arm_l", "body", (5, -9.5, 0)), P("forearm_l", "arm_l", (0, 5, 0)),
             P("tails", "body", (0, -1, 2)), P("grip", "forearm_r", (0, 5.5, 0)),
             P("leg_r", None, (-2.1, 13, 0)), P("shin_r", "leg_r", (0, 5, 0)),
             P("leg_l", None, (2.1, 13, 0)), P("shin_l", "leg_l", (0, 5, 0))]

    def limb(role, side, upper, lower, foot, arm_w, sleeve_grow=0.0):
        s = -1 if side == "r" else 1
        x = -arm_w / 2.0 + s * 0.2
        parts.append(P(role + "_arm_" + side, "arm_" + side, (0, 0, 0), cubes=[
            C(x, -1.5, -arm_w / 2.0, arm_w, 7, arm_w, upper, sleeve_grow)]))
        parts.append(P(role + "_forearm_" + side, "forearm_" + side, (0, 0, 0), cubes=[
            C(x + 0.0, 0, -arm_w / 2.0, arm_w, 5, arm_w, lower, -0.15 if arm_w > 3 else 0),
            C(x + (arm_w - 3) / 2.0, 4.6, -1.5, 3, 2, 3, foot)]))

    # The deckhand: lean, bare-armed, in a striped shirt, with a red headscarf and cut-off trousers.
    r = "deckhand"
    scarf = lambda t: step(RED, boxy(t, 2.3, 11, 0.6) + (1.3 if (int(t.x + 40) + int(t.y + 40) * 2 + int(t.z + 40)) % 5 == 0 else 0))
    parts += [
        P(r + "_head", "head", (0, 0, 0), cubes=[
            C(-3.5, -8, -3.5, 7, 8, 7, head_paint(TAN, [".......", "s.....s", "bbb.bbb", ".we.ew.", "...s...", ".s...s.", "..kkk..", "s.sss.s"], TARRED, 12)),
            C(-0.5, -5, -4.5, 1, 2, 1, plain(TAN, 3.0, 13, 0.1)),
            C(-3.5, -8.4, -3.5, 7, 3, 7, scarf, 0.45)]),
        P(r + "_knot", r + "_head", (3.4, -6.5, 2.5), (18, 0, -14), [
            C(-0.5, -1, 0, 2, 2, 2, scarf), C(0, 0, 1.5, 1, 7, 3, ragged(RED, 14))]),
        P(r + "_body", "body", (0, 0, 0), cubes=[
            C(-3.5, -11, -2, 7, 9, 4, striped(CANVAS, NAVY, 15)),
            C(-3.5, -2.5, -2, 7, 3, 4, plain(RED, 2.0, 16, 0.7), 0.35)]),
        P(r + "_sash", r + "_body", (2.6, 0, -2.3), (-6, 0, -8), [C(-1, 0, -0.5, 2, 6, 1, ragged(RED, 17))]),
    ]
    skin = plain(TAN, 2.4, 18, 0.35)
    wrapped = lambda t: step(ROPE, boxy(t, 2.2, 19) + (0.6 if t.j % 2 else -0.4)) if t.j >= 3 and t.face not in ("top",) else skin(t)
    for s in "rl":
        limb(r, s, skin, wrapped, skin, 3)
        parts.append(P(r + "_leg_" + s, "leg_" + s, (0, 0, 0), cubes=[C(-1.75, 0, -1.75, 4 if s == "l" else 4, 6, 4, plain(SAND, 2.1, 20, 0.7), -0.1)]))
        parts.append(P(r + "_shin_" + s, "shin_" + s, (0, 0, 0), cubes=[
            C(-1.5, 0, -1.5, 3, 6, 3, skin), C(-1.75, 0, -1.75, 4, 3, 4, ragged(SAND, 24), 0.05),
            C(-1.5, 5, -3, 3, 1, 2, skin)]))

    # The bosun: broad, ginger-bearded, in a leather jerkin and a green knitted cap.
    r = "bosun"
    cap = lambda t: step(MOSS, boxy(t, 2.2, 25, 0.5) + (0.45 if (t.i if t.face not in ("top", "bottom") else int(t.x + t.z)) % 2 else -0.35))
    beard = lambda t: None if t.face not in ("top", "bottom") and t.fh - t.j <= noise(t.i + int(t.z) * 3, 2, 26) * 2.4 \
        else step(GINGER, boxy(t, 2.3, 27, 0.9) + (0.5 if t.i % 2 else -0.3))
    parts += [
        P(r + "_head", "head", (0, 0, 0), cubes=[
            C(-4, -8, -3.5, 8, 8, 7, head_paint(RUDDY, ["........", "........", "bbb..bbb", "swe..ews", ".r.ss.r.", "bbbbbbbb", "bbkkkkbb", "bbbbbbbb"], GINGER, 28)),
            C(-1, -5, -5, 2, 3, 2, plain(RUDDY, 3.0, 29, 0.1)),
            C(-4, -3, -4.2, 8, 6, 3, beard), C(-4, -8.8, -3.5, 8, 4, 7, cap, 0.5),
            C(-3, -10.5, -2.5, 6, 2, 5, cap), C(-1, -12, -1, 2, 2, 2, plain(MOSS, 3.2, 30, 0.8))]),
        P(r + "_body", "body", (0, 0, 0), cubes=[
            C(-4.5, -11, -2.5, 9, 11, 5, vest, 0.1), C(-5, -11.4, -2.5, 3, 2, 5, plain(MAHOGANY, 2.8, 32), 0.15),
            C(2, -11.4, -2.5, 3, 2, 5, plain(MAHOGANY, 2.8, 32), 0.15)]),
        P(r + "_horn", r + "_body", (4.6, 0, 0.5), (24, 0, 0), [C(0, 0, -1, 2, 5, 2, bone(34)), C(-0.0, -1, -1, 2, 1, 2, plain(BRASS, 3.0, 35))]),
    ]
    shirt = plain(CANVAS, 2.3, 36, 0.5)
    bracer = lambda t: step(BRASS, 3.2) if t.j in (1, 4) and t.face not in ("top", "bottom") else step(TARRED, boxy(t, 2.4, 37))
    for s in "rl":
        limb(r, s, shirt, bracer, plain(RUDDY, 2.4, 38, 0.3), 4, 0.1)
        parts.append(P(r + "_leg_" + s, "leg_" + s, (0, 0, 0), cubes=[C(-2, 0, -2, 4, 6, 4, plain(NAVY, 2.2, 39, 0.6), 0.1)]))
        parts.append(P(r + "_shin_" + s, "shin_" + s, (0, 0, 0), cubes=[
            C(-2, 0, -2, 4, 6, 4, boots(TARRED, 40, 1), 0.15), C(-2, 4, -3.4, 4, 2, 2, plain(TARRED, 1.6, 42), 0.15)]))

    # The captain: a long braided coat, epaulettes, an eye patch and a plumed three-cornered hat.
    r = "captain"
    goatee = plain(BLACK, 2.6, 43, 0.8)
    brim = braid(BLACK, 44)
    parts += [
        P(r + "_head", "head", (0, 0, 0), cubes=[
            C(-3.5, -8, -3.5, 7, 8, 7, head_paint(DUSK, [".......", ".......", "pbb.bbb", "ppp.we.", ".p.s.s.", ".bbsbb.", ".bkkkb.", "..bbb.."], BLACK, 45, "strap")),
            C(-0.5, -5, -4.7, 1, 3, 2, plain(DUSK, 3.0, 46, 0.1)), C(-1.5, -1, -4.2, 3, 3, 2, goatee),
            C(-0.5, 2, -4, 1, 1, 1, goatee), C(-3.5, -4, 1.5, 7, 6, 3, plain(BLACK, 2.0, 47, 1.0), 0.15)]),
        P(r + "_hat", r + "_head", (0, -7, 0), (-5, 0, 0), [
            C(-3.5, -4, -3.5, 7, 4, 7, plain(BLACK, 1.9, 48, 0.5), 0.3), C(-6, -1, -5.5, 12, 1, 11, plain(BLACK, 1.3, 49))]),
        P(r + "_hat_l", r + "_hat", (5.6, -0.5, 0.5), (0, 24, 14), [C(-0.5, -5, -7, 1, 5, 13, brim)]),
        P(r + "_hat_r", r + "_hat", (-5.6, -0.5, 0.5), (0, -24, -14), [C(-0.5, -5, -7, 1, 5, 13, brim)]),
        P(r + "_hat_back", r + "_hat", (0, -0.5, 5.4), (-14, 0, 0), [C(-6, -5, -0.5, 12, 5, 1, brim)]),
        P(r + "_plume", r + "_hat", (4.8, -4, 1), (24, 10, 8), [C(-0.5, -4, 0, 1, 4, 6, plume)]),
        P(r + "_plume_tip", r + "_plume", (0, -1.5, 5.5), (-38, 0, 0), [C(-0.5, -2, 0, 1, 3, 5, plume)]),
        P(r + "_body", "body", (0, 0, 0), cubes=[
            C(-4, -11, -2.5, 8, 11, 5, coat(True), 0.2), C(-2, -11.6, -3.2, 4, 3, 2, plain(CANVAS, 3.2, 50, 0.6))]),
        P(r + "_tail_l", "tails", (2.2, 0.6, 0.4), (4, -5, 0), [C(-2, 0, -0.5, 4, 11, 1, coat_tail)]),
        P(r + "_tail_r", "tails", (-2.2, 0.6, 0.4), (4, 5, 0), [C(-2, 0, -0.5, 4, 11, 1, coat_tail)]),
        P(r + "_skirt_l", "body", (4.1, 0, 0), (0, 0, -7), [C(-0.5, 0, -2.4, 1, 9, 5, coat_tail)]),
        P(r + "_skirt_r", "body", (-4.1, 0, 0), (0, 0, 7), [C(-0.5, 0, -2.4, 1, 9, 5, coat_tail)]),
    ]
    cuff = lambda t: step(BRASS, 3.0) if t.j == 0 and t.face not in ("top", "bottom") else step(CANVAS, 3.0) if t.j == t.fh - 1 else coat(False)(t)
    fringe = lambda t: None if t.face == "bottom" else step(BRASS, 3.4 - t.j * 0.8 + (0.6 if t.i % 2 else 0)) if t.face != "top" else step(BRASS, boxy(t, 2.8, 51))
    for s in "rl":
        limb(r, s, coat(False), cuff, plain(TARRED, 2.0, 52, 0.4), 4, 0.05)
        parts.append(P(r + "_epaulette_" + s, r + "_arm_" + s, (0, -2, 0), (0, 0, 8 if s == "l" else -8), [
            C(-2.5 + (0.4 if s == "l" else -0.4), -0.6, -2.5, 5, 2, 5, fringe)]))
        parts.append(P(r + "_leg_" + s, "leg_" + s, (0, 0, 0), cubes=[C(-2, 0, -2, 4, 6, 4, plain(LIMED, 1.7, 53, 0.4))]))
        parts.append(P(r + "_shin_" + s, "shin_" + s, (0, 0, 0), cubes=[
            C(-2, 0, -2, 4, 6, 4, boots(BLACK, 54, 2), 0.1), C(-2, -1, -2, 4, 3, 4, plain(BLACK, 2.8, 55), 0.45),
            C(-2, 4, -3.6, 4, 2, 2, plain(BLACK, 1.8, 56), 0.1)]))

    # A cutlass each, held forward out of the fist: the blade's edge is down.
    for r, w, long, guard, grip in (("deckhand", 3, 10, IRON, ROPE), ("bosun", 4, 9, IRON, TARRED), ("captain", 3, 12, BRASS, RED)):
        parts += [
            P(r + "_cutlass", "grip", (0, 0, 0), (0, 0, 0), [
                C(-0.5, -0.5, -2, 1, 1, 5, plain(grip, 2.2, 57)), C(-0.5, -1, 3, 1, 2, 1, plain(guard, 3.2, 58)),
                C(-1.5, -1.5, -3, 3, 4, 1, plain(guard, 2.8, 59)), C(-1, 1.6, -2.4, 2, 1, 5, plain(guard, 2.6, 60)),
                C(-0.5, -1.5, -3 - long, 1, w, long, blade(61))]),
            P(r + "_cutlass_tip", r + "_cutlass", (0, w - 1.5, -3 - long), (-16, 0, 0), [
                C(-0.5, -w, -4, 1, w, 5, blade(62), -0.02), C(-0.5, -w, -6, 1, w - 1, 2, blade(63)),
                C(-0.5, -w, -8, 1, w - 2, 2, blade(64))])]
    return Model("corsair", "One of a pirate crew. The bones are shared; each role's own parts hang from them.", parts)


# --- razorfin --------------------------------------------------------------------------------------------------

def razor(seed):
    """The fin that names it: ground bone with a notched leading edge, stained where it leaves the back."""
    def fn(t):
        lead = t.lz
        if lead < 1 and int(t.y + 40) % 3 == 0:
            return None
        v = 3.9 if lead < 2 else 2.7 - lead * 0.1 + (0.5 if int(t.z + t.y + 60) % 4 == 0 else 0)
        c = step(BONE, v + (grit(t, seed) - 0.5) * 0.5)
        return blend(c, SHARK[2], min(0.8, max(0.0, 0.8 + t.y / 7.0)))
    return fn


def razorfin():
    warn = lambda t, under: 0
    hide = lambda half, seed: body(SHARK, SHARK_BELLY, half, seed, 0.18, (CORAL, 0.0, 4), warn)

    def flank(half, seed):
        base = hide(half, seed)
        def fn(t):                                                        # coral bars down the flank
            if t.face in ("east", "west", "top") and int(t.z + 60 + abs(t.y) * 0.6) % 6 < 2 and t.y < half * 0.15:
                return step(CORAL, 2.4 - t.y / half * 0.5 + (grit(t, seed) - 0.5))
            return base(t)
        return fn

    snout = hide(4, 72)

    def head(t):
        if t.face in ("east", "west"):
            back = t.lz                                                    # 0 at the front
            if back >= 4 and int(back) % 2 == 0 and 2 <= t.ly < 6:
                return step(SHARK, 0.2)                                    # gill slits
        return hide(4, 71)(t)
    ridge = plain(SHARK, 1.5, 73, 0.4)
    web = fin(CORAL, SHARK, 74, "x", 2)
    webr = fin(CORAL, SHARK, 74, "x", 2, reverse=True)
    fluke = fin(CORAL, SHARK, 75, "z", 2, reverse=True)
    parts = [
        P("body", None, (0, 15, -2), cubes=[
            C(-4, -3.5, -7, 8, 7, 13, flank(4.5, 70)), C(-3, -4.5, -6, 6, 9, 12, flank(4.5, 70)), C(-1, -5.3, -6, 2, 1, 11, ridge)]),
        P("head", "body", (0, 0, -7), cubes=[
            C(-3.5, -3.5, -7, 7, 6, 8, head), C(-2.5, -4.2, -5, 5, 1, 6, ridge),
            C(-2.5, -3, -12, 5, 4, 5, snout), C(-1.5, -2.5, -16, 3, 2, 4, bone(76, 1.5)), C(-0.5, -2.2, -19, 1, 1, 3, bone(77, 1.5)),
            C(-2.4, 0.9, -11.6, 5, 2, 6, teeth(False, 78, 2)),
            C(3, -2.4, -5.4, 1, 2, 3, eye(EYE_GOLD, only=("east",), rim=SHARK), 0.1), C(-4, -2.4, -5.4, 1, 2, 3, eye(EYE_GOLD, only=("west",), rim=SHARK), 0.1),
            C(2.6, -3.6, -6, 2, 1, 5, ridge), C(-4.6, -3.6, -6, 2, 1, 5, ridge)]),
        P("jaw", "head", (0, 2.2, -2), (6, 0, 0), [
            C(-2.5, 0, -9, 5, 2, 10, hide(3, 79)), C(-1.5, 0.2, -11, 3, 1, 2, hide(3, 79)),
            C(-2.4, -1.6, -9.4, 5, 2, 6, teeth(True, 80, 2)), C(-1.5, -0.2, -8, 3, 1, 8, plain(MOUTH, 2, 81))]),
        P("razor", "body", (0, -4.6, -3), cubes=[
            C(-0.5, -4, -1, 1, 5, 10, razor(82)), C(-0.5, -8, 2, 1, 4, 8, razor(83)), C(-0.5, -11, 5, 1, 3, 6, razor(84)),
            C(-0.5, -13, 8, 1, 2, 4, razor(85))]),
        P("fin_l", "body", (3.6, 1.5, -3), (0, -28, 24), [C(0, 0, -2, 5, 1, 5, ridge), C(5, 0, -1, 7, 1, 5, webr)]),
        P("fin_r", "body", (-3.6, 1.5, -3), (0, 28, -24), [C(-5, 0, -2, 5, 1, 5, ridge), C(-12, 0, -1, 7, 1, 5, web)]),
        P("rear", "body", (0, 0, 6), cubes=[
            C(-3, -2.5, -0.5, 6, 5, 8, flank(3.6, 86)), C(-2, -3.5, -0.5, 4, 7, 7, flank(3.6, 86))]),
        P("vent_l", "rear", (2, 2.4, 2), (0, -24, 48), [C(0, 0, -1, 5, 1, 3, webr)]),
        P("vent_r", "rear", (-2, 2.4, 2), (0, 24, -48), [C(-5, 0, -1, 5, 1, 3, web)]),
        P("tail", "rear", (0, 0, 7), cubes=[C(-1.5, -2, -0.5, 3, 4, 8, flank(2.4, 87)), C(-0.5, -4, 1, 1, 2, 4, razor(88))]),
        P("fluke", "tail", (0, 0, 6.5), cubes=[C(-1, -1.5, 0, 2, 3, 3, ridge)]),
        P("fluke_up", "fluke", (0, -1, 0.5), (38, 0, 0), [C(-0.5, -2, 0, 1, 5, 13, fluke), C(-0.5, -3, 0, 1, 1, 12, razor(89))]),
        P("fluke_down", "fluke", (0, 1, 0.5), (-38, 0, 0), [C(-0.5, -3, 0, 1, 5, 10, fluke), C(-0.5, 2, 0, 1, 1, 8, razor(89))]),
    ]
    return Model("razorfin", "A pack hunter with a notched bone blade for a back fin.", parts, glow=True)


# --- grasper and its arm ---------------------------------------------------------------------------------------

def themed(calm, angry):
    return lambda t: (angry if t.theme == "angry" else calm)(t)


def kraken(half, seed, line=0.35, off=0.0):
    """The Grasper's skin about its part's middle (``off`` lower): plum with pale rings, or in a rage red with coals."""
    def rings(t, under):
        n = smooth(t.x + 9, t.y, t.z, 7, seed + 40)
        return 1.1 if 0.60 < n < 0.66 and not under else 0.0
    def shifted(fn):
        def go(t):
            t.y -= off
            c = fn(t)
            t.y += off
            return c
        return go
    calm = body(PLUM, PLUM_BELLY, half, seed, line, (PLUM_BELLY, 0.22, 4), rings)
    angry = body(RAGE, RAGE_BELLY, half, seed, line, (BLACK, 0.26, 5), rings, 0.3)
    return shifted(themed(calm, angry))


def suckered(skin, seed, size=4):
    """``skin`` with two rows of suckers on the underside."""
    def fn(t):
        if t.face != "bottom":
            return skin(t)
        a, b = t.x, t.z + 400
        for cx in (-size / 2.0 - 0.2, size / 2.0 + 0.2):
            r = math.hypot(a - cx, (b % size) - size / 2.0)
            if r < size * 0.22:
                return step(MOUTH, 1.0)
            if r < size * 0.5:
                return step(RAGE_BELLY if t.theme == "angry" else PLUM_BELLY, 3.5)
        return step(RAGE if t.theme == "angry" else PLUM, 2.6 + (grit(t, seed) - 0.5))
    return fn


def barnacle(t):
    if t.face == "top" and t.rim >= 1:
        return step(BLACK, 1.0)
    return step(LIMED, 1.4 + (1.3 if (t.i + int(t.z)) % 2 else 0) - t.j * 0.2)


def grasper():
    dome = kraken(24, 90, 0.75, -8)
    eye_colour = lambda t: EYE_RED if t.theme == "angry" else EYE_GOLD
    lid = themed(plain(PLUM, 1.4, 91, 0.8), plain(RAGE, 1.0, 91, 0.8))
    plate = bone(92, -1.2)
    beak = plain([BLACK[1], TARRED[1], TARRED[2], TARRED[3], BONE[1]], 2.0, 93, 0.6)
    frill = themed(fin(CORAL, PLUM, 94, "x", 4), fin(YELLOW, RAGE, 94, "x", 4))
    frill_l = themed(fin(CORAL, PLUM, 94, "x", 4, reverse=True), fin(YELLOW, RAGE, 94, "x", 4, reverse=True))
    parts = [
        P("body", None, (0, 8, 0), cubes=[
            C(-15, -9, -14, 30, 18, 28, dome), C(-12, -10, -17, 24, 16, 34, dome), C(-17, -6, -11, 34, 14, 22, dome),
            C(-11, -12.5, -17.5, 22, 5, 8, themed(kraken(8, 95, 0.9, -12), kraken(8, 95, 0.9, -12)))]),
        P("mantle", "body", (0, -7, 5), (-20, 0, 0), [
            C(-16, -13, -12, 32, 15, 25, kraken(24, 96, 0.9, 2)), C(-13, -15, -14, 26, 16, 29, kraken(24, 96, 0.9, 2))]),
        P("mantle_mid", "mantle", (0, -13, 1), (-13, 0, 0), [
            C(-12, -8, -10, 24, 9, 20, kraken(20, 97, 0.9, 6)), C(-9, -9, -11, 18, 10, 22, kraken(20, 97, 0.9, 6))]),
        P("mantle_top", "mantle_mid", (0, -8, 1), (-14, 0, 0), [
            C(-7, -6, -6, 14, 7, 13, kraken(16, 98, 0.9, 6)), C(-4, -10, -3, 8, 5, 8, kraken(16, 98, 0.9, 4))]),
        P("plate_0", "body", (0, -12, -13), (-24, 0, 0), [C(-2, -4, -2, 4, 5, 5, plate), C(-1, -7, 0, 2, 3, 3, plate)]),
        P("plate_1", "mantle", (0, -7, -14), (-62, 0, 0), [C(-2.5, -5, -3, 5, 6, 6, plate), C(-1.5, -9, -1, 3, 4, 4, plate)]),
        P("plate_2", "mantle_mid", (0, -4, -11), (-56, 0, 0), [C(-2, -5, -2, 4, 6, 5, plate), C(-1, -8, 0, 2, 3, 3, plate)]),
        P("plate_3", "mantle_top", (0, -4, -6), (-50, 0, 0), [C(-1.5, -4, -2, 3, 5, 4, plate)]),
        P("barnacles_a", "mantle", (-15.5, -8, 2), (0, 0, 0), [
            C(-1.5, -2, -2, 3, 3, 3, barnacle), C(-1, 1, 2, 2, 2, 2, barnacle), C(-1.2, -4, 1, 2, 2, 2, barnacle)]),
        P("barnacles_b", "body", (14, -8, 8), (0, 0, 0), [
            C(0, -2, -1, 3, 3, 3, barnacle), C(1, 1, 2, 3, 3, 3, barnacle), C(1.5, 0, -4, 2, 2, 2, barnacle)]),
        P("beak_top", "body", (0, 4, -15), (14, 0, 0), [C(-4, -3, -7, 8, 5, 8, beak), C(-2.5, -2, -10, 5, 5, 3, beak), C(-1, 1, -11, 2, 5, 2, beak)]),
        P("beak_low", "body", (0, 7, -14), (-6, 0, 0), [C(-3, -1, -7, 6, 3, 8, beak), C(-2, -2, -9, 4, 3, 2, beak)]),
    ]
    for s, k in (("l", 1), ("r", -1)):
        out = "east" if k > 0 else "west"
        parts += [
            P("socket_" + s, "body", (k * 13.5, -4, -11), (0, k * 36, 0), [
                C(-2 if k > 0 else -3, -6, -6, 5, 12, 12, kraken(12, 99, 0.9)), ]),
            P("eye_" + s, "socket_" + s, (k * 3, 0, 0), cubes=[
                C(-1 if k > 0 else -2, -4, -4, 3, 8, 8, eye(eye_colour, "h", rim=BLACK, only=(out,)))]),
            P("lid_top_" + s, "socket_" + s, (k * 3.6, -4, 0), cubes=[C(-1.5, -1.5, -5, 3, 5, 10, lid, 0.35)]),
            P("lid_low_" + s, "socket_" + s, (k * 3.6, 4, 0), cubes=[C(-1.5, -2, -5, 3, 3, 10, lid, 0.3)]),
            P("frill_" + s, "mantle", (k * 15.5, -11, 2), (0, 0, k * 18), [
                C(0 if k > 0 else -14, 0, -8, 14, 1, 18, frill_l if k > 0 else frill)]),
            P("frill_top_" + s, "mantle_mid", (k * 11.5, -6, 2), (0, 0, k * 6), [
                C(0 if k > 0 else -10, 0, -6, 10, 1, 13, frill_l if k > 0 else frill)]),
            P("siphon_" + s, "body", (k * 14, 2, 10), (0, k * 40, 0), [
                C(-3, -3, 0, 6, 6, 8, kraken(6, 101, 0.9)),
                C(-2, -2, 7.6, 4, 4, 1, lambda t: step(BLACK, 0.8) if t.face == "south" else step(PLUM, 2.4))]),
        ]
    for n in range(8):                                                    # the stub arms spread round its foot
        a = math.radians(n * 45 + 22.5)
        x, z = math.sin(a) * 13, -math.cos(a) * 12
        yaw = -(n * 45 + 22.5)
        parts += [
            P("stub_%d" % n, "body", (round(x, 3), 8, round(z, 3)), (8, yaw, 0), [
                C(-5, -4, -12, 10, 8, 15, suckered(kraken(5, 110 + n, 0.5), 111))]),
            P("stub_mid_%d" % n, "stub_%d" % n, (0, 0.5, -11), (12, 0, 0), [
                C(-4, -3, -11, 8, 6, 13, suckered(kraken(4, 120 + n, 0.5), 112, 3))]),
            P("stub_tip_%d" % n, "stub_mid_%d" % n, (0, 0.3, -10), (-24, 0, 0), [
                C(-2.5, -2, -9, 5, 4, 10, suckered(kraken(3, 130 + n, 0.5), 113, 3)),
                C(-1.5, -1.5, -15, 3, 3, 7, suckered(kraken(3, 131 + n, 0.5), 114, 2))]),
        ]
    return Model("grasper", "The Grasper's head and mantle, its eyes half shut until it is angry.", parts, ("", "angry"), True)


ARM_WIDTHS = (15, 15, 14, 14, 13, 12, 11, 10, 9, 8, 7, 7, 9, 10, 8, 5)


def grasper_arm():
    parts = []
    for n, w in enumerate(ARM_WIDTHS):
        h = max(4, int(round(w * 0.86)))
        inner_w, inner_h = max(2, int(round(w * 0.7))), max(2, int(round(h * 0.68)))
        skin = kraken(h / 2.0, 140 + n, 0.42)
        shift = lambda fn, dz: (lambda t: _moved(fn, t, dz))
        long = 18
        cubes = [C(-w / 2.0, -inner_h / 2.0, -15, w, inner_h, long, shift(skin, -n * 13)),
                 C(-inner_w / 2.0, -h / 2.0, -15, inner_w, h, long, shift(skin, -n * 13))]
        s = 4 if w > 11 else 3 if w > 6 else 2
        rows = 2
        cup = lambda t: step(MOUTH, 0.9) if t.face == "bottom" and t.rim >= 1 else step(PLUM_BELLY, 3.6 if t.face == "bottom" else 2.3)
        for r in range(rows):
            for k in (-1, 1):
                cubes.append(C(k * (s / 2.0 + 0.4) - s / 2.0, h / 2.0 - 0.6, -12.4 + r * 6.2 + (0.8 if k > 0 else 0), s, 2, s, cup))
        if n < 11 and n % 2 == 1:
            b = 3 if n < 7 else 2
            cubes += [C(-b / 2.0, -h / 2.0 - b, -9, b, b + 1, b + 1, bone(150, -1.0)), C(-0.5, -h / 2.0 - b - 2, -7, 1, 2, 2, bone(151))]
        if n in (12, 13, 14):                                             # the hooked club
            for k in (-1, 1):
                cubes += [C(k * (w / 2.0 + 0.5) - 1.5, 0, -9, 3, 2, 3, bone(152, -1)), C(k * (w / 2.0 + 1.5) - 0.5, 1.4, -8.5, 1, 4, 2, bone(153))]
        parts.append(P("seg_%d" % n, None, (0, 24, 0), cubes=cubes))
    return Model("grasper_arm", "One arm, foot to tip: every segment points along -z with its suckers down.", parts)


def _moved(fn, t, dz):
    """Paints as if the cube lay ``dz`` further on, so a pattern does not repeat from segment to segment."""
    t.z += dz
    c = fn(t)
    t.z -= dz
    return c


# --- tidewyrm --------------------------------------------------------------------------------------------------

WYRM_PIECES = 32


def wyrm_width(n):
    """How wide piece ``n`` of the body is: a neck, a deep chest, then a long taper."""
    s = n / (WYRM_PIECES - 1.0)
    if s < 0.2:
        return int(round(22 + 6 * math.sin(s / 0.2 * math.pi / 2)))
    return int(round(28 - 21 * ((s - 0.2) / 0.8) ** 1.15))


def tidewyrm():
    def hide(half, seed, line=0.42, dz=0.0, strong=1.0):
        def bands(t, under):
            v = scales(strong)(t, under)
            if not under and (t.z + 800) % 19 < 6 and t.y < half * 0.1:
                v -= 0.95
            return v
        fn = body(WYRM_BACK, WYRM_BELLY, half, seed, line, (WYRM, 0.35, 5), bands, 0.15)
        return lambda t: _moved(fn, t, dz)

    sail = fin(CORAL, BONE, 160, "y", 3)
    crest = fin(CORAL, BONE, 159, "y", 5, arc=True)
    web_l = fin(CORAL, BONE, 161, "x", 4, reverse=True)
    web_r = fin(CORAL, BONE, 161, "x", 4)
    crown = hide(14, 162, 0.35)
    snout = hide(9, 163, 0.75, strong=0.8)
    dark = plain(WYRM_BACK, 1.6, 164, 0.7)
    jade = lambda t: EYE_JADE
    horn = bone(165, 1.6)
    parts = [
        P("head", None, (0, 0, 0), cubes=[
            C(-11, -8, -8, 22, 15, 17, crown), C(-8.5, -11, -7, 17, 20, 16, crown), C(-12, -9, 6, 24, 18, 10, crown),
            C(-9, -12, 5, 18, 22, 13, crown),
            C(-8, -7, -29, 16, 9, 22, snout), C(-5, -8.5, -27, 10, 3, 21, snout), C(-6, -5.5, -34, 12, 7, 6, snout),
            C(-5.6, -7, -33, 3, 3, 4, dark), C(2.6, -7, -33, 3, 3, 4, dark),
            C(-7.5, 1.6, -28.6, 15, 4, 21, teeth(False, 166)), C(-5.5, 1.2, -33.6, 11, 5, 5, teeth(False, 167, 4)),
            C(-6.5, 1.2, -28, 13, 1, 22, plain(MOUTH, 1.8, 168))]),
        P("jaw", "head", (0, 4, -2), (0, 0, 0), [
            C(-7, 0, -26, 14, 5, 28, hide(8, 169, -0.2, strong=0.6)), C(-5, 0.5, -31, 10, 4, 6, hide(8, 169, -0.2, strong=0.6)),
            C(-6.5, -3.6, -25.6, 13, 4, 20, teeth(True, 170)), C(-4.5, -4, -30.6, 9, 5, 5, teeth(True, 171)),
            C(-3, -1, -23, 6, 1, 20, plain(MOUTH, 2.8, 172)), C(-6, -0.3, -25, 12, 1, 26, plain(MOUTH, 1.4, 173))]),
        P("beard_a", "jaw", (0, 5, -24), (28, 0, 0), [C(-0.5, 0, -1, 1, 8, 5, fin(CORAL, BONE, 174, "y", 3, reverse=True))]),
        P("beard_b", "jaw", (0, 5, -12), (28, 0, 0), [C(-0.5, 0, -1, 1, 6, 7, fin(CORAL, BONE, 175, "y", 3, reverse=True))]),
        P("brine", "head", (0, 4, -24), cubes=[C(-4, -4, -4, 8, 8, 8, _brine), C(-3, -3, -3, 6, 6, 6, _brine, 1.8)]),
        P("crest", "head", (0, -10, -4), (0, 0, 0), [C(-0.5, -19, -2, 1, 20, 26, crest)]),
        P("crest_l", "head", (4, -10, -1), (0, 0, 24), [C(-0.5, -11, 0, 1, 12, 17, crest)]),
        P("crest_r", "head", (-4, -10, -1), (0, 0, -24), [C(-0.5, -11, 0, 1, 12, 17, crest)]),
    ]
    for s, k in (("l", 1), ("r", -1)):
        out = "east" if k > 0 else "west"
        parts += [
            P("eye_" + s, "head", (k * 9.8, -4, -7.5), (0, k * 14, 0), [
                C(-1.5, -3.5, -4, 3, 7, 8, eye(jade, "v", rim=BLACK, only=(out, "north")))]),
            P("brow_" + s, "head", (k * 9.6, -9, -7.5), (14, k * 14, k * 10), [
                C(-3.5, -2, -5, 7, 4, 13, dark), C(-1.5, -3.6, 1, 3, 3, 4, horn)]),
            P("horn_" + s, "head", (k * 8, -9, 4), (34, k * 22, 0), [C(-2.5, -2.5, -1, 5, 5, 10, horn)]),
            P("horn_mid_" + s, "horn_" + s, (0, 0, 8.5), (-20, k * -8, 0), [C(-2, -2, 0, 4, 4, 10, horn)]),
            P("horn_tip_" + s, "horn_mid_" + s, (0, 0, 9.5), (-22, k * -8, 0), [C(-1.5, -1.5, 0, 3, 3, 7, horn), C(-0.5, -0.5, 7, 1, 1, 4, horn)]),
            P("tusk_" + s, "head", (k * 9.5, 5, -3), (-24, k * 30, 0), [C(-1.5, -1.5, 0, 3, 3, 8, horn), C(-1, -1, 8, 2, 2, 5, horn)]),
            P("frill_" + s, "head", (k * 11, -1, 10), (0, k * -34, 0), [
                C(0 if k > 0 else -21, -15, -0.5, 21, 30, 1, _frill(k))]),
            P("barbel_" + s, "head", (k * 5.6, -1, -32), (-24, k * 30, 0), [C(-0.5, -0.5, -1, 1, 1, 13, plain(CORAL, 2.4, 176))]),
            P("barbel_tip_" + s, "barbel_" + s, (0, 0, 12), (0, 0, 0), [C(-0.5, -0.5, 0, 1, 1, 12, plain(CORAL, 3.0, 177))]),
        ]
    for n in range(WYRM_PIECES):
        w = wyrm_width(n)
        h = w
        iw, ih = max(2, int(round(w * 0.72))), max(2, int(round(h * 0.72)))
        skin = hide(h / 2.0, 180, 0.42, n * 18)
        cubes = [C(-w / 2.0, -ih / 2.0, -11, w, ih, 22, skin), C(-iw / 2.0, -h / 2.0, -11, iw, h, 22, skin)]
        tall = 0
        if n < WYRM_PIECES - 3:                                           # the saw of plates down the back
            tall = max(3, int(round((10 if n % 2 else 7) * (0.55 + 0.45 * math.sin(min(1, n / 8.0) * math.pi / 2)) * (1 - 0.55 * n / WYRM_PIECES))))
            cubes.append(C(-0.5, -h / 2.0 - tall + 1, -7, 1, tall, 14, sail))
            if w >= 10:
                cubes.append(C(-1.5, -h / 2.0 - 1, -5, 3, 2, 10, dark))
        parts.append(P("piece_%d" % n, None, (0, 0, 0), cubes=cubes))
    for s, k in (("l", 1), ("r", -1)):
        for name, piece, size, deep in (("flipper", 5, 26, 14), ("hind", 17, 16, 10)):
            half = wyrm_width(piece) / 2.0
            parts += [
                P("%s_%s" % (name, s), "piece_%d" % piece, (k * (half - 1.5), half * 0.3, 0), (0, k * -30, k * 22), [
                    C(0 if k > 0 else -6, -1.5, -5, 6, 3, 7, dark)]),
                P("%s_web_%s" % (name, s), "%s_%s" % (name, s), (k * 5, 0, -3), (0, k * -8, 0), [
                    C(0 if k > 0 else -size, -0.5, -2, size, 1, deep, web_l if k > 0 else web_r)])]
    last = WYRM_PIECES - 1
    tail_web = fin(CORAL, BONE, 190, "z", 6, reverse=True)
    parts += [
        P("tail", "piece_%d" % last, (0, 0, 6), cubes=[C(-1.5, -1.5, 0, 3, 3, 12, dark), C(-0.5, -0.5, 12, 1, 1, 6, horn)]),
        P("tail_up", "tail", (0, 0, 1), (30, 0, 0), [C(-0.5, -7, 0, 1, 9, 26, tail_web)]),
        P("tail_down", "tail", (0, 0, 1), (-30, 0, 0), [C(-0.5, -2, 0, 1, 9, 20, tail_web)]),
    ]
    return Model("tidewyrm", "The Tidewyrm: a head about its own middle, and a body in %d pieces." % WYRM_PIECES, parts, glow=True)


def _brine(t):
    t.lit = True
    n = smooth(t.x, t.y, t.z, 2.5, 191)
    if t.w == 6 and n > 0.52:
        return None
    return step([WYRM[2], AZURE[2], AZURE[3], AZURE[4], (244, 255, 255)], 1.0 + n * 3.4)


def _frill(k):
    """The fan behind the jaw: rays spreading from its root, a ragged round edge and lit tips."""
    def fn(t):
        out = t.lx if k > 0 else t.w - t.lx
        up = t.ly - t.h / 2.0
        r, a = math.hypot(out, up * 0.9), math.degrees(math.atan2(up, out + 2))
        c = a / 24.0
        ray = abs(c - round(c)) * 24 * math.pi / 180 * max(r, 3) < 0.62
        edge = 19.5 if ray else 13.5 + 3.0 * math.cos((c - round(c)) * math.pi * 2)
        if r > edge:
            return None
        if ray:
            if r > 17.5:
                t.lit = True
                return EYE_JADE
            return step(BONE, 3.2 - r * 0.06)
        return step(CORAL, 0.8 + r * 0.19 + (smooth(t.x, t.y, 3, 3, 192) - 0.5) * 1.3)
    return fn


# --- hull damage -----------------------------------------------------------------------------------------------

def hull_damage():
    """128x32: the box UV of a 16-texel cube twice, cracks on the left and a hole on the right, clear elsewhere."""
    img = Img(128, 32)
    places = {"top": (16, 0), "bottom": (32, 0), "west": (0, 16), "north": (16, 16), "east": (32, 16), "south": (48, 16)}
    for n, (x, y) in enumerate(places.values()):
        img.blit(_cracks(n), x, y)
        img.blit(_hole(n), 64 + x, y)
    return img


DEEP, GASH, SPLINTER = (14, 11, 11, 255), (36, 29, 27, 255), (196, 178, 148, 255)


def _cracks(seed):
    """A star of cracks from one struck point, each with a pale chipped lip on its lower side."""
    out, dark = Img(), set()
    cx, cy = 7 + int(noise(1, 1, seed) * 3), 7 + int(noise(2, 1, seed) * 3)
    for ray in range(5):
        a = (ray + noise(ray, 3, seed) * 0.7) * math.tau / 5
        x, y, long = cx + 0.5, cy + 0.5, 5 + noise(ray, 4, seed) * 6
        for k in range(int(long * 2)):
            a += (noise(ray, 10 + k, seed) - 0.5) * 0.9
            x, y = x + math.cos(a) * 0.55, y + math.sin(a) * 0.55
            dark.add((int(x), int(y)))
            if k == 5:                                                    # a short fork
                b, fx, fy = a + (0.9 if ray % 2 else -0.9), x, y
                for m in range(6):
                    fx, fy = fx + math.cos(b) * 0.6, fy + math.sin(b) * 0.6
                    dark.add((int(fx), int(fy)))
    dark |= {(cx, cy), (cx + 1, cy), (cx, cy + 1), (cx - 1, cy)}
    for x, y in dark:
        if noise(x, y, seed + 20) > 0.45:
            out.set(x + 1, y + 1, SPLINTER if noise(x, y, seed + 21) > 0.5 else (128, 112, 92, 255))
    for x, y in dark:
        out.set(x, y, DEEP if math.hypot(x - cx, y - cy) < 3 else GASH)
    return out


def _hole(seed):
    """A stove-in hole: black inside, broken plank ends round it, and cracks running out to the edges."""
    out = Img()
    spikes = [4.6 + noise(k, 7, seed) * 2.0 for k in range(14)]

    def edge(a):
        f = (a % math.tau) / math.tau * 14
        i = int(f)
        return spikes[i % 14] + (spikes[(i + 1) % 14] - spikes[i % 14]) * (f - i)
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            r, e = math.hypot(dx, dy), edge(math.atan2(dy, dx))
            if r < e - 1.6:
                # broken frames inside, just out of the dark
                rib = (y + seed) % 6 == 2 and noise(x // 3, y, seed + 30) > 0.4
                out.set(x, y, (40, 31, 27, 255) if rib else (24, 19, 19, 255) if dy > e * 0.45 else (9, 7, 8, 255))
            elif r < e - 0.5:                                             # the torn lip, lit where it faces up
                lit = dy > 0
                n = noise(x, y, seed + 31)
                out.set(x, y, SPLINTER if lit and n > 0.35 else (112, 92, 72, 255) if n > 0.3 else (62, 50, 42, 255))
            elif r < e + 0.3:
                out.set(x, y, GASH if noise(x, y, seed + 32) > 0.3 else SPLINTER)
    for ray in range(4):
        a = (ray + 0.2 + noise(ray, 8, seed) * 0.6) * math.tau / 4
        r = edge(a)
        while r < 10:
            r += 0.5
            a += (noise(ray, int(r * 2), seed + 33) - 0.5) * 0.16
            x, y = int(8 + math.cos(a) * r), int(8 + math.sin(a) * r)
            if 0 <= x < 16 and 0 <= y < 16 and out.get(x, y)[3] == 0:
                out.set(x, y, GASH)
    return out


# --- output ----------------------------------------------------------------------------------------------------

def models():
    out = [corsair(), razorfin(), grasper(), grasper_arm(), tidewyrm()]
    for m in out:
        names = [p.name for p in m.parts]
        if len(set(names)) != len(names):
            raise ValueError(m.name + " has two parts of one name")
        for n, p in enumerate(m.parts):
            if p.parent is not None and p.parent not in names[:n]:
                raise ValueError("%s: %s comes before its parent" % (m.name, p.name))
        pack(m)
    return out


def num(v):
    return repr(round(float(v), 4)) + "F"


def java(specs):
    """The generated half of SeaModels.java: per model a part table and a LayerDefinition."""
    out = [BEGIN + " (tools/gen_sea_art.py writes this; do not edit)"]
    for m in specs:
        method = "".join(w if n == 0 else w.capitalize() for n, w in enumerate(m.name.split("_")))
        const = m.name.upper() + "_PARTS"
        out += ["", "    /** Part names of {@link #%s()}, each followed by its parent's (empty: the root). */" % method,
                "    static final String[] %s = {" % const]
        out += ['            "%s", "%s",' % (p.name, p.parent or "") for p in m.parts]
        out += ["    };", "", "    /** %s */" % m.doc, "    static LayerDefinition %s() {" % method,
                "        MeshDefinition mesh = new MeshDefinition();",
                "        Map<String, PartDefinition> made = new HashMap<>();", '        made.put("", mesh.getRoot());']
        for p in m.parts:
            rot = [math.radians(a) for a in p.rot]
            pose = "PartPose.offset(%s)" % ", ".join(num(v) for v in p.pivot)
            if any(rot):
                pose = "PartPose.offsetAndRotation(%s,\n                %s)" % (
                    ", ".join(num(v) for v in p.pivot), ", ".join(num(v) for v in rot))
            out.append('        part(made, "%s", "%s", CubeListBuilder.create()' % (p.name, p.parent or ""))
            for c in p.cubes:
                grow = ",\n                        new CubeDeformation(%s)" % num(c.grow) if c.grow else ""
                out.append("                .texOffs(%d, %d).addBox(%s, %s%s)" % (
                    c.uv[0], c.uv[1], ", ".join(num(v) for v in c.at), ", ".join(num(v) for v in c.size), grow))
            out[-1] += ","
            out.append("                " + pose + ");")
        out += ["        return LayerDefinition.create(mesh, %d, %d);" % m.size, "    }"]
    return "\n".join(out + [END])


def sheets(specs):
    out = {"hull_damage.png": hull_damage()}
    for m in specs:
        for theme in m.themes:
            sheet, glow = paint(m, theme)
            name = m.name + ("_" + theme if theme else "")
            out[name + ".png"] = sheet
            if m.glow:
                out[name + "_glow.png"] = glow
    return out


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--check", action="store_true", help="verify the files on disk; write nothing")
    check = parser.parse_args().check
    specs, bad = models(), []
    for name, img in sheets(specs).items():
        path = SHEETS / name
        try:
            same = png.decode(path.read_bytes()) == (img.w, img.h, img.px)
        except (OSError, ValueError):
            same = False
        if not same and check:
            bad.append(path)
        elif not same:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(png.encode(img.w, img.h, img.px))
    text = JAVA.read_text(encoding="utf-8")
    head, tail = text.index(BEGIN), text.index(END) + len(END)
    new = text[:head] + java(specs) + text[tail:]
    if new != text:
        if check:
            bad.append(JAVA)
        else:
            JAVA.write_text(new, encoding="utf-8", newline="\n")
    for path in bad:
        print("DRIFT   " + path.relative_to(REPO).as_posix())
    print("%d models: %s; %s" % (len(specs), ", ".join("%s %dx%d" % ((m.name,) + m.size) for m in specs),
                                 "FAILED" if bad else "ok"))
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
