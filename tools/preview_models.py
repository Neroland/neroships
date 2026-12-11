#!/usr/bin/env python3
"""Draw a review sheet of the hand-designed element models: ``art/content_models.png``.

A small software renderer (standard library only): each model is drawn twice in isometric view, from the front
left (north-west, the side a block faces) and from the back right (south-east), with the game's auto-UV rules and
flat face shading. It is a design aid, not the game's renderer: face ``rotation`` is ignored and translucent
pixels are drawn solid.

Usage, from the repo root:  python3 tools/preview_models.py
"""

import math
import sys
from pathlib import Path

TOOLS = Path(__file__).resolve().parent
REPO = TOOLS.parent
sys.path.insert(0, str(TOOLS))

from art import png  # noqa: E402
from art.paint import Img  # noqa: E402
from content import models  # noqa: E402
import gen_textures  # noqa: E402

S = 4                      # pixels per model unit
SHADE = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "west": 0.62, "east": 0.62}
CELL_W, CELL_H = 248, 150


def face_points(el, face, n):
    (x1, y1, z1), (x2, y2, z2) = el["from"], el["to"]
    grid = lambda a, b: [a + (b - a) * (i + 0.5) / max(1, int((b - a) * n)) for i in range(max(1, int((b - a) * n)))] if b > a else [a]
    if face in ("up", "down"):
        y = y2 if face == "up" else y1
        for x in grid(x1, x2):
            for z in grid(z1, z2):
                yield (x, y, z), ((x, z) if face == "up" else (x, 16 - z)), (x1, x2, z1, z2)
    elif face in ("north", "south"):
        z = z1 if face == "north" else z2
        for x in grid(x1, x2):
            for y in grid(y1, y2):
                yield (x, y, z), ((16 - x, 16 - y) if face == "north" else (x, 16 - y)), (x1, x2, y1, y2)
    else:
        x = x1 if face == "west" else x2
        for z in grid(z1, z2):
            for y in grid(y1, y2):
                yield (x, y, z), ((z, 16 - y) if face == "west" else (16 - z, 16 - y)), (z1, z2, y1, y2)


def auto_range(el, face):
    (x1, y1, z1), (x2, y2, z2) = el["from"], el["to"]
    return {"up": (x1, z1, x2, z2), "down": (x1, 16 - z2, x2, 16 - z1), "north": (16 - x2, 16 - y2, 16 - x1, 16 - y1),
            "south": (x1, 16 - y2, x2, 16 - y1), "west": (z1, 16 - y2, z2, 16 - y1),
            "east": (16 - z2, 16 - y2, 16 - z1, 16 - y1)}[face]


def rotate(p, rot):
    if not rot:
        return p
    ox, oy, oz = rot["origin"]
    a = math.radians(rot["angle"])
    x, y, z = p[0] - ox, p[1] - oy, p[2] - oz
    c, s = math.cos(a), math.sin(a)
    if rot["axis"] == "x":
        y, z = y * c - z * s, y * s + z * c
    elif rot["axis"] == "y":
        x, z = x * c + z * s, -x * s + z * c
    else:
        x, y = x * c - y * s, x * s + y * c
    return (x + ox, y + oy, z + oz)


def render(model, textures, flip):
    w, h = int(27.8 * S) + 2, 32 * S + 2
    img, depth = Img(w, h), {}
    for el in model["elements"]:
        for face, spec in el["faces"].items():
            tex = textures[model["textures"][spec["texture"][1:]].split("/")[-1]]
            a = auto_range(el, face)
            uv = spec.get("uv")
            for p, (u, v), _ in face_points(el, face, S * 1.6):
                if uv:
                    fu = (u - a[0]) / (a[2] - a[0]) if a[2] != a[0] else 0
                    fv = (v - a[1]) / (a[3] - a[1]) if a[3] != a[1] else 0
                    u, v = uv[0] + fu * (uv[2] - uv[0]), uv[1] + fv * (uv[3] - uv[1])
                c = tex.get(min(15, max(0, int(u))), min(15, max(0, int(v))))
                if c[3] < 40:
                    continue
                x, y, z = rotate(p, el.get("rotation"))
                if flip:
                    x, z = 16 - x, 16 - z
                sx = int((x - z) * 0.866 * S + w / 2)
                sy = int(((x + z) * 0.5 - y) * S + 16 * S)
                d = x + z + y
                if 0 <= sx < w and 0 <= sy < h and d >= depth.get((sx, sy), -1e9):
                    depth[(sx, sy)] = d
                    k = SHADE[face]
                    img.set(sx, sy, (int(c[0] * k), int(c[1] * k), int(c[2] * k), 255))
    return img


def main():
    textures = {name: fn() for name, fn in gen_textures.BLOCK.items()}
    built = models.build()
    names = [n for n in built if not ((n.startswith("sail_") or n.startswith("pennant_"))
                                      and n.split("_", 1)[1].replace("_furled", "") not in ("white", "light_blue"))]
    cols = 5
    rows = (len(names) + cols - 1) // cols
    out = Img(cols * CELL_W + 8, rows * CELL_H + 20, (22, 28, 38, 255))
    gen_textures.text(out, 6, 6, "neroships element models  left: from the front left  right: from the back right",
                      (132, 198, 255, 255))
    for n, name in enumerate(names):
        ox, oy = 8 + (n % cols) * CELL_W, 20 + (n // cols) * CELL_H
        out.blit(render(built[name], textures, True), ox, oy)
        out.blit(render(built[name], textures, False), ox + 118, oy)
        gen_textures.text(out, ox, oy + 134, name[:40], (226, 230, 236, 255))
    path = REPO / "art" / "content_models.png"
    path.write_bytes(png.encode(out.w, out.h, out.px))
    png.decode(path.read_bytes())
    print("%d models drawn to %s" % (len(names), path.relative_to(REPO).as_posix()))


if __name__ == "__main__":
    main()
