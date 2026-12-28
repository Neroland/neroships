#!/usr/bin/env python3
"""Draws the corsair and the sea monsters as PNGs, to look at them without starting the game.

Usage, from the repo root:  python3 tools/preview_sea_models.py <output folder> [--poses <folder>] [--only <text>]

Without ``--poses`` every model stands in its rest pose. ``SeaRigTest`` writes the animated poses the game would show
to ``build/sea-poses`` of the NeoForge cell (``neoforge/versions/<mc>/build/sea-poses``). Needs numpy and
Pillow; the geometry comes from ``tools/gen_sea_art.py`` and the pixels from the committed sheets.
"""

import argparse
import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, str(Path(__file__).resolve().parent))
import gen_sea_art as art  # noqa: E402

SS = 2                                                                    # supersampling
SKY, SKY_LOW = np.array([150, 176, 196.0]), np.array([206, 218, 222.0])
LIGHTS = [np.array(v) / np.linalg.norm(v) for v in ((0.2, 1.0, -0.7), (-0.2, 1.0, 0.7))]
VIEWS = {"front": (32, 14), "side": (90, 8), "back": (212, 16), "low": (38, -6), "far": (52, 12), "face": (12, 6),
         "top": (60, 40)}


def rotation(rx, ry, rz):
    cx, sx, cy, sy, cz, sz = math.cos(rx), math.sin(rx), math.cos(ry), math.sin(ry), math.cos(rz), math.sin(rz)
    x = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    y = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    z = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return z @ y @ x


def rest(model):
    """Every part's rotation and place in model space, standing still."""
    out = {}
    for p in model.parts:
        m, t = out[p.parent][:2] if p.parent else (np.eye(3), np.zeros(3))
        out[p.name] = (m @ rotation(*(math.radians(a) for a in p.rot)), m @ np.array(p.pivot, float) + t, True)
    return out


def read_poses(path):
    """``pose <title> <model> <sheet> <view> <water y or ->`` then one ``part`` line each."""
    poses = []
    for line in Path(path).read_text(encoding="utf-8").splitlines():
        f = line.split()
        if f[0] == "pose":
            poses.append((f[1], f[2], f[3], f[4], None if f[5] == "-" else float(f[5]), {}))
        else:
            v = [float(n) for n in f[2:14]]
            poses[-1][5][f[1]] = (np.array(v[:9]).reshape(3, 3), np.array(v[9:]), f[14] == "1")
    return poses


def quads(cube):
    (x0, y0, z0), (w, h, d), (u, v), g = cube.at, cube.size, cube.uv, cube.grow
    x1, y1, z1 = x0 + w + g, y0 + h + g, z0 + d + g
    x0, y0, z0 = x0 - g, y0 - g, z0 - g
    X, Y, Z = np.array([x1 - x0, 0, 0]), np.array([0, y1 - y0, 0]), np.array([0, 0, z1 - z0])
    return (((x0, y0, z1), X, -Z, (u + d, v, w, d), (0, -1, 0)), ((x0, y1, z1), X, -Z, (u + d + w, v, w, d), (0, 1, 0)),
            ((x0, y0, z1), -Z, Y, (u, v + d, d, h), (-1, 0, 0)), ((x0, y0, z0), X, Y, (u + d, v + d, w, h), (0, 0, -1)),
            ((x1, y0, z0), Z, Y, (u + d + w, v + d, d, h), (1, 0, 0)),
            ((x1, y0, z1), -X, Y, (u + 2 * d + w, v + d, w, h), (0, 0, 1)))


def render(model, sheet, glow, pose, view, size, water=None):
    yaw, pitch = (math.radians(a) for a in VIEWS[view])
    # The camera looks at the model from its front (-z), turned by yaw and raised by pitch; y is flipped to point up.
    toward = np.array([-math.sin(yaw) * math.cos(pitch), math.sin(pitch), -math.cos(yaw) * math.cos(pitch)])
    right = np.array([-math.cos(yaw), 0, math.sin(yaw)]) * -1
    up = np.cross(toward, right)
    up = up if up[1] > 0 else -up
    cam, flip = np.stack([right, up, toward]), np.diag([1.0, -1.0, 1.0])
    tris = []
    for p in model.parts:
        m, t, shown = pose.get(p.name, (None, None, False))
        if not shown:
            continue
        turn = cam @ flip @ m
        base = cam @ flip @ t
        for c in p.cubes:
            for o, a, b, uv, n in quads(c):
                tris.append((turn @ np.array(o, float) + base, turn @ a, turn @ b, uv, flip @ m @ np.array(n, float)))
    corners = np.array([o + i * a + j * b for o, a, b, _, _ in tris for i in (0, 1) for j in (0, 1)])
    lo, hi = corners[:, :2].min(0), corners[:, :2].max(0)
    w, h = size[0] * SS, size[1] * SS
    scale = min(w / (hi[0] - lo[0]), h / (hi[1] - lo[1])) * 0.92
    mid = (lo + hi) / 2
    grade = np.linspace(0, 1, h)[:, None, None]
    img = np.broadcast_to(SKY * (1 - grade) + SKY_LOW * grade, (h, w, 3)).copy()
    depth = np.full((h, w), -1e9)
    for o, a, b, (u, v, uw, vh), n in tris:
        def scr(p, off):
            return np.array([p[0] * scale + (w / 2 - mid[0] * scale if off else 0),
                             -p[1] * scale + (h / 2 + mid[1] * scale if off else 0)])
        so, sa, sb = scr(o, True), scr(a, False), scr(b, False)
        det = sa[0] * sb[1] - sa[1] * sb[0]
        if abs(det) < 1e-6:
            continue
        pts = np.array([so, so + sa, so + sb, so + sa + sb])
        x0, y0 = np.maximum(np.floor(pts.min(0)).astype(int), 0)
        x1, y1 = np.minimum(np.ceil(pts.max(0)).astype(int) + 1, [w, h])
        if x0 >= x1 or y0 >= y1:
            continue
        py, px = np.mgrid[y0:y1, x0:x1]
        dx, dy = px + 0.5 - so[0], py + 0.5 - so[1]
        s, t = (dx * sb[1] - dy * sb[0]) / det, (dy * sa[0] - dx * sa[1]) / det
        z = o[2] + s * a[2] + t * b[2]
        ok = (s >= 0) & (s < 1) & (t >= 0) & (t < 1) & (z > depth[y0:y1, x0:x1])
        if not ok.any():
            continue
        tu, tv = u + (s[ok] * uw).astype(int), v + (t[ok] * vh).astype(int)
        tex = sheet[tv, tu]
        solid = tex[:, 3] > 25
        light = min(1.0, 0.4 + 0.6 * sum(max(0.0, float(n @ L)) for L in LIGHTS))
        rgb = tex[:, :3] * light
        if glow is not None:
            lit = glow[tv, tu]
            rgb = np.where(lit[:, 3:] > 25, lit[:, :3], rgb)
        iy, ix = py[ok][solid], px[ok][solid]
        img[iy, ix] = rgb[solid]
        depth[iy, ix] = z[ok][solid]
    if water is not None:                                                 # the sea's surface, seen from above
        py, px = np.mgrid[0:h, 0:w]
        sx, sy = (px - w / 2) / scale + mid[0], -(py - h / 2) / scale + mid[1]
        zw = (-water - sy * up[1] - sx * right[1]) / toward[1]
        under = depth < zw
        img[under] = img[under] * 0.42 + np.array([38, 84, 116.0]) * 0.58
    return Image.fromarray(img.clip(0, 255).astype("uint8")).resize(size, Image.LANCZOS)


def sheet_of(name, tail=""):
    path = art.SHEETS / (name + tail + ".png")
    return np.array(Image.open(path).convert("RGBA")).astype(float) if path.exists() else None


def grid(images, columns, titles):
    w, h = images[0].size
    out = Image.new("RGB", (w * columns, h * math.ceil(len(images) / columns)), (206, 218, 222))
    draw = ImageDraw.Draw(out)
    for n, (img, title) in enumerate(zip(images, titles)):
        x, y = n % columns * w, n // columns * h
        out.paste(img, (x, y))
        draw.text((x + 7, y + 6), title, fill=(20, 28, 40))
    return out


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("out")
    parser.add_argument("--poses")
    parser.add_argument("--only", default="")
    args = parser.parse_args()
    out = Path(args.out)
    out.mkdir(parents=True, exist_ok=True)
    models = {m.name: m for m in art.models()}
    if args.poses:
        poses = [p for path in sorted(Path(args.poses).glob("*.txt")) for p in read_poses(path)]
    else:
        poses = []
        for m in models.values():
            whole = rest(m)
            for role in ("deckhand", "bosun", "captain") if m.name == "corsair" else ("",):
                hide = {r + "_" for r in ("deckhand", "bosun", "captain") if r != role} if role else set()
                shown = {k: (a, b, not any(k.startswith(x) for x in hide)) for k, (a, b, _) in whole.items()}
                for view in ("front", "side", "back"):
                    for theme in m.themes if view == "front" else ("",):
                        name = m.name + ("_" + theme if theme else "")
                        poses.append((m.name + "/" + (role or theme or "rest") + "-" + view, m.name, name, view, None, shown))
    groups = {}
    for title, model, sheet, view, water, parts in poses:
        if "/head-" in title:                                             # a close-up: leave most of the body off
            parts = {k: v for k, v in parts.items() if not k.startswith("piece_") or int(k[6:]) < 9}
            parts = {k: v for k, v in parts.items() if not k.startswith(("tail", "hind"))}
        if args.only in title:
            groups.setdefault(title.split("/")[0], []).append((title.split("/")[1], model, sheet, view, water, parts))
    for group, shots in groups.items():
        size = (480, 480) if group == "corsair" else (640, 520)
        images = [render(models[m], sheet_of(s), sheet_of(s, "_glow"), parts, view, size, water)
                  for _, m, s, view, water, parts in shots]
        path = out / (group + ".png")
        grid(images, min(3, len(images)), [s[0] for s in shots]).save(path)
        print(path)
    if not args.only or args.only in "sheets":
        for path in sorted(art.SHEETS.glob("*.png")):
            if path.stem == "hull_damage":
                Image.open(path).resize((1024, 256), Image.NEAREST).save(out / "hull_damage_sheet.png")


if __name__ == "__main__":
    main()
