#!/usr/bin/env python3
"""
Generate the NEROSHIPS mod logo (square), in the shared Neroland family style: a deep-space
starfield with two nebula glows and the family faceted hexagonal core-prism with a glowing centre
node + specular sparkle.

NeroShips is the ship mod, and its ships are the blocks they were built from, so the emblem is a ship
built of blocks: a stepped hull with an azure (#409cff) rail, a mast and a square sail that carries the
family core-prism, a glowing Ship Helm block on the stern and a lantern at the bow. It rides the family
perspective grid as its sea, with neon wake lines along the waterline, in front of a ship's-wheel ring.
The wordmark and tagline are drawn in a built-in 5x7 pixel font (no system font needed, so the output is
identical on every OS). Renders supersampled, then downsamples.

Outputs:
  art/logo/neroships_logo.png       (1024x1024 master)
  art/logo/neroships_logo_400.png   (CurseForge-ready)
  common/src/main/resources/neroships_logo.png  (256x256 in-game mods-list icon)

Usage: python tools/gen_logo.py   (needs Pillow and numpy)
"""
SEED = 61
MOD = 'neroships'
NAME = 'NEROSHIPS'
TAG = 'BUILD · HELM · SAIL'
ACCENT = (64, 156, 255)          # family colour #409cff (sea azure)
ACCENT_BRIGHT = (168, 212, 255)
BRIGHT = (236, 246, 255)
NEBULA = (36, 70, 132)
STAR_TINT = (208, 228, 255)
TAG_COL = (208, 228, 255)
HULL_LT = (74, 96, 134)        # hull blocks, light and dark courses
HULL_DK = (48, 64, 96)
KEEL = (32, 42, 66)
MAST = (150, 162, 176)
SAIL = (226, 238, 250)
SAIL_SHADE = (184, 204, 228)
LANTERN = (255, 206, 96)

import math, os, random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "art", "logo")
ICON = os.path.join(ROOT, "common", "src", "main", "resources")

FINAL = 1024
SS = 2
R = FINAL * SS
rng = random.Random(SEED)

NERO_ALLOY = (38, 166, 154)     # family teal
STARSTEEL  = (140, 178, 208)    # family steel-blue
PLASMA     = (96, 212, 232)     # family cyan
FACET_COLS = [STARSTEEL, NERO_ALLOY, ACCENT, STARSTEEL, NERO_ALLOY, ACCENT]

# ---- 5x7 pixel font ------------------------------------------------------------------------------
GLYPHS = {
    'A': ["01110", "10001", "10001", "11111", "10001", "10001", "10001"],
    'B': ["11110", "10001", "10001", "11110", "10001", "10001", "11110"],
    'C': ["01111", "10000", "10000", "10000", "10000", "10000", "01111"],
    'D': ["11110", "10001", "10001", "10001", "10001", "10001", "11110"],
    'E': ["11111", "10000", "10000", "11110", "10000", "10000", "11111"],
    'H': ["10001", "10001", "10001", "11111", "10001", "10001", "10001"],
    'I': ["11111", "00100", "00100", "00100", "00100", "00100", "11111"],
    'K': ["10001", "10010", "10100", "11000", "10100", "10010", "10001"],
    'L': ["10000", "10000", "10000", "10000", "10000", "10000", "11111"],
    'M': ["10001", "11011", "10101", "10101", "10001", "10001", "10001"],
    'N': ["10001", "11001", "10101", "10011", "10001", "10001", "10001"],
    'O': ["01110", "10001", "10001", "10001", "10001", "10001", "01110"],
    'P': ["11110", "10001", "10001", "11110", "10000", "10000", "10000"],
    'R': ["11110", "10001", "10001", "11110", "10100", "10010", "10001"],
    'S': ["01111", "10000", "10000", "01110", "00001", "00001", "11110"],
    'T': ["11111", "00100", "00100", "00100", "00100", "00100", "00100"],
    'X': ["10001", "10001", "01010", "00100", "01010", "10001", "10001"],
    'U': ["10001", "10001", "10001", "10001", "10001", "10001", "01110"],
    'Y': ["10001", "10001", "01010", "00100", "00100", "00100", "00100"],
    '·': ["00000", "00000", "00000", "00100", "00000", "00000", "00000"],
    ' ': ["00000"] * 7,
}



def text_cells(text, gap=1):
    """(col, row) of every lit pixel, and the text's width in pixel columns."""
    cells, x = [], 0
    for ch in text:
        g = GLYPHS[ch]
        for r, row in enumerate(g):
            for c, bit in enumerate(row):
                if bit == '1':
                    cells.append((x + c, r))
        x += len(g[0]) + gap
    return cells, x - gap


def sprite_cells(rows):
    return [(c, r) for r, row in enumerate(rows) for c, bit in enumerate(row) if bit == '1']


# ---- background ----------------------------------------------------------------------------------
def background():
    top = np.array([6, 11, 17], float)
    bot = np.array([13, 18, 28], float)
    yy = np.linspace(0, 1, R)[:, None, None]
    img = top[None, None, :] * (1 - yy) + bot[None, None, :] * yy
    img = np.repeat(img, R, axis=1)
    Y, X = np.mgrid[0:R, 0:R].astype(float)

    def glow(cx, cy, rad, color, strength):
        d = np.sqrt((X - cx) ** 2 + (Y - cy) ** 2)
        f = np.clip(1 - d / rad, 0, 1) ** 2 * strength
        for c in range(3):
            img[:, :, c] += color[c] * f

    glow(R * 0.22, R * 0.26, R * 0.55, (20, 80, 84), 0.42)   # family teal nebula
    glow(R * 0.80, R * 0.40, R * 0.55, NEBULA, 0.50)         # mod accent nebula
    glow(R * 0.5, R * 0.36, R * 0.40, (24, 50, 104), 0.30)   # glow behind the exhibit

    d = np.sqrt((X - R / 2) ** 2 + (Y - R / 2) ** 2) / (R * 0.72)
    vig = np.clip(1 - (d ** 2) * 0.85, 0.25, 1)
    img *= vig[:, :, None]
    return Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGB").convert("RGBA")


def add_stars(base):
    layer = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    for _ in range(380):
        x, y = rng.randint(0, R), rng.randint(0, int(R * 0.66))
        s = rng.choice([1, 1, 1, 2, 2, 3]) * SS
        b = rng.randint(120, 255)
        tint = rng.choice([(b, b, b), (b, 255, 255), STAR_TINT, (200, 200, 255)])
        d.rectangle([x, y, x + s, y + s], fill=tint + (rng.randint(120, 255),))  # square: pixel stars
    base.alpha_composite(layer.filter(ImageFilter.GaussianBlur(2 * SS)))
    base.alpha_composite(layer)
    return base


def soft(draw_fn, blur):
    layer = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    draw_fn(ImageDraw.Draw(layer))
    return layer.filter(ImageFilter.GaussianBlur(blur))


def neon(base, draw_fn, blur=10):
    """A shape drawn three times: wide glow, tight glow, crisp core."""
    base.alpha_composite(soft(draw_fn, blur * SS))
    base.alpha_composite(soft(draw_fn, max(1, blur * SS // 4)))
    layer = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    draw_fn(ImageDraw.Draw(layer))
    base.alpha_composite(layer)


def grid_floor(base, horizon):
    """A retro perspective grid from the horizon to the bottom edge, fading out with distance."""
    layer = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    vx = R / 2
    for i in range(-14, 15):
        x_bottom = vx + i * R * 0.11
        d.line([(vx + i * R * 0.012, horizon), (x_bottom, R)], fill=ACCENT + (120,), width=SS * 2)
    for k in range(1, 14):
        t = (k / 13) ** 2.1
        y = horizon + (R - horizon) * t
        d.line([(0, y), (R, y)], fill=ACCENT + (int(40 + 110 * t),), width=SS * 2)
    # fade toward the horizon
    mask = np.zeros((R, R), np.uint8)
    ys = np.arange(R)
    fade = np.clip((ys - horizon) / (R - horizon), 0, 1) ** 0.8
    mask[:] = (fade * 255).astype(np.uint8)[:, None]
    a = np.array(layer.split()[3]).astype(float) * (mask / 255.0)
    layer.putalpha(Image.fromarray(a.astype(np.uint8)))
    base.alpha_composite(layer.filter(ImageFilter.GaussianBlur(4 * SS)))
    base.alpha_composite(layer)
    # horizon glow line
    neon(base, lambda dr: dr.line([(0, horizon), (R, horizon)], fill=ACCENT_BRIGHT + (200,), width=SS * 2), 12)


# ---- the family core-prism ----------------------------------------------------------------------
def draw_core_prism(base, cx, cy, rad):
    base.alpha_composite(soft(
        lambda dr: dr.ellipse([cx - rad * 1.3, cy - rad * 1.3, cx + rad * 1.3, cy + rad * 1.3],
                              fill=ACCENT + (110,)), 20 * SS))
    hexpts = [(cx + math.cos(math.radians(60 * i - 90)) * rad,
               cy + math.sin(math.radians(60 * i - 90)) * rad) for i in range(6)]
    layer = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    for i in range(6):
        shade = 0.58 + 0.42 * (i / 5.0)
        col = tuple(int(c * shade) for c in FACET_COLS[i])
        d.polygon([(cx, cy), hexpts[i], hexpts[(i + 1) % 6]], fill=col + (255,))
    ir = rad * 0.36
    d.ellipse([cx - ir, cy - ir, cx + ir, cy + ir], fill=ACCENT_BRIGHT + (255,))
    d.ellipse([cx - ir * 0.5, cy - ir * 0.5, cx + ir * 0.5, cy + ir * 0.5], fill=BRIGHT + (255,))
    for i in range(6):
        d.line([hexpts[i], hexpts[(i + 1) % 6]], fill=(230, 240, 250, 235), width=max(1, SS * 2))
        d.line([(cx, cy), hexpts[i]], fill=(220, 230, 240, 150), width=max(1, SS))
    base.alpha_composite(layer)
    sx, sy = cx - rad * 0.16, cy - rad * 0.46
    base.alpha_composite(soft(lambda dr: dr.ellipse([sx - 7 * SS, sy - 7 * SS, sx + 7 * SS, sy + 7 * SS],
                                                    fill=(255, 255, 255, 255)), 4 * SS))
    dd = ImageDraw.Draw(base)
    L = 13 * SS
    dd.line([sx - L, sy, sx + L, sy], fill=(255, 255, 255, 230), width=SS * 2)
    dd.line([sx, sy - L, sx, sy + L], fill=(255, 255, 255, 230), width=SS * 2)


def pixels(d, cells, ox, oy, px, fill, inset=0.12):
    g = px * inset
    for c, r in cells:
        x, y = ox + c * px, oy + r * px
        d.rectangle([x + g, y + g, x + px - g, y + px - g], fill=fill)


# ---- the exhibit ---------------------------------------------------------------------------------
# The ship, side view, bow to the right, one character per block:
#   o porthole   M mast   S sail   s sail (shaded edge)   R rail   H hull   h hull (dark course)   K keel
#   W the Ship Helm block   L lantern   P pennant   B bowsprit
SHIP = [
    ".........PP..........",
    ".........M...........",
    ".....sSSSMSSSS.......",
    ".....sSSSMSSSSS......",
    ".....sSSSMSSSSS......",
    ".....sSSSMSSSSS......",
    ".....sSSSMSSSS.......",
    ".........M...........",
    ".W.......M.......L...",
    "RRRR.....M......RRRBB",
    "HHHHRRRRRRRRRRRRHHHH.",
    "hhohhhohhhohhhohhhh..",
    ".HHHHHHHHHHHHHHHH....",
    "..KKKKKKKKKKKKK......",
]
BLOCK_COLS = {'M': MAST, 'S': SAIL, 's': SAIL_SHADE, 'H': HULL_LT, 'h': HULL_DK, 'K': KEEL, 'B': MAST}


def block(d, x, y, u, col):
    """One bevelled block: lit top edge, shaded bottom and right edges."""
    g = u * 0.04
    d.rectangle([x + g, y + g, x + u - g, y + u - g], fill=col + (255,))
    hi = tuple(min(255, int(v + (255 - v) * 0.45)) for v in col)
    lo = tuple(int(v * 0.66) for v in col)
    d.rectangle([x + g, y + g, x + u - g, y + g + u * 0.16], fill=hi + (255,))
    d.rectangle([x + g, y + u - g - u * 0.14, x + u - g, y + u - g], fill=lo + (255,))
    d.rectangle([x + u - g - u * 0.10, y + g + u * 0.16, x + u - g, y + u - g], fill=lo + (255,))


def exhibit(base, horizon):
    cx = R / 2
    u = R * 0.0265                                  # one block
    cols, rows = len(SHIP[0]), len(SHIP)
    ox = cx - cols * u / 2
    oy = horizon + u * 0.30 - rows * u              # the keel sits just under the waterline
    wcx, wcy, wr = cx, oy + u * 4.5, R * 0.235   # the wheel ring, centred on the sail

    # halo
    base.alpha_composite(soft(lambda dr: dr.ellipse([wcx - R * 0.30, wcy - R * 0.30, wcx + R * 0.30, wcy + R * 0.30],
                                                     fill=ACCENT + (95,)), 50 * SS))

    # ship's wheel behind the ship: rim, inner rim, eight spokes and eight handles
    def wheel(dr):
        dr.ellipse([wcx - wr, wcy - wr, wcx + wr, wcy + wr], outline=ACCENT_BRIGHT + (235,), width=SS * 5)
        ri = wr * 0.86
        dr.ellipse([wcx - ri, wcy - ri, wcx + ri, wcy + ri], outline=ACCENT + (200,), width=SS * 2)
        for k in range(8):
            a = math.radians(45 * k + 22.5)
            ca, sa = math.cos(a), math.sin(a)
            dr.line([(wcx + ca * wr * 0.30, wcy + sa * wr * 0.30), (wcx + ca * wr, wcy + sa * wr)],
                    fill=ACCENT + (120,), width=SS * 3)
            dr.line([(wcx + ca * wr, wcy + sa * wr), (wcx + ca * wr * 1.15, wcy + sa * wr * 1.15)],
                    fill=ACCENT_BRIGHT + (245,), width=SS * 9)
    neon(base, wheel, 10)
    # the horizon line again, over the wheel, so the wheel sets into the sea
    below = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    ImageDraw.Draw(below).rectangle([0, horizon + SS * 2, R, horizon + R * 0.09], fill=(8, 12, 20, 150))
    base.alpha_composite(below.filter(ImageFilter.GaussianBlur(6 * SS)))

    # the blocks
    layer = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    glows = []
    for r, row in enumerate(SHIP):
        for c, ch in enumerate(row):
            x, y = ox + c * u, oy + r * u
            if ch in BLOCK_COLS:
                block(d, x, y, u, BLOCK_COLS[ch])
            elif ch == 'R':
                block(d, x, y, u, HULL_LT)
                d.rectangle([x, y, x + u, y + u * 0.30], fill=ACCENT_BRIGHT + (255,))
                glows.append(([x, y, x + u, y + u * 0.30], ACCENT))
            elif ch == 'o':
                block(d, x, y, u, HULL_DK)
                q = u * 0.32
                d.rectangle([x + q, y + q, x + u - q, y + u - q], fill=LANTERN + (255,))
                glows.append(([x + q, y + q, x + u - q, y + u - q], LANTERN))
            elif ch == 'P':
                d.rectangle([x, y + u * 0.25, x + u, y + u * 0.80], fill=ACCENT_BRIGHT + (255,))
                glows.append(([x, y + u * 0.25, x + u, y + u * 0.80], ACCENT))
            elif ch == 'W':
                block(d, x, y, u, HULL_DK)
                q = u * 0.24
                d.rectangle([x + q, y + q, x + u - q, y + u - q], fill=ACCENT_BRIGHT + (255,))
                glows.append(([x - u * 0.1, y - u * 0.1, x + u * 1.1, y + u * 1.1], ACCENT))
            elif ch == 'L':
                d.rectangle([x + u * 0.42, y + u * 0.75, x + u * 0.58, y + u], fill=MAST + (255,))
                d.rectangle([x + u * 0.2, y + u * 0.1, x + u * 0.8, y + u * 0.75], fill=LANTERN + (255,))
                glows.append(([x - u * 0.2, y - u * 0.3, x + u * 1.2, y + u * 1.0], LANTERN))
    for box, col in glows:
        base.alpha_composite(soft(lambda dr, box=box, col=col: dr.rectangle(box, fill=col + (230,)), 9 * SS))
    base.alpha_composite(layer)

    # the family core-prism, carried on the sail
    draw_core_prism(base, ox + 10.0 * u, oy + 4.5 * u, int(u * 2.15))

    # the sea: the hull's reflection glow and three neon wake lines along the waterline
    base.alpha_composite(soft(lambda dr: dr.ellipse([cx - R * 0.27, horizon - R * 0.012, cx + R * 0.27, horizon + R * 0.05],
                                                     fill=ACCENT + (150,)), 14 * SS))
    for i, (half, dy, alpha) in enumerate([(0.285, 0.004, 255), (0.215, 0.020, 200), (0.135, 0.038, 150)]):
        y = horizon + R * dy
        def wave(dr, half=half, y=y, alpha=alpha, i=i):
            n = 9 - 2 * i
            seg = 2 * R * half / n
            for k in range(n):
                x0 = cx - R * half + k * seg
                yy = y + (SS * 4 if (k + i) % 2 else -SS * 4)
                dr.line([(x0 + seg * 0.12, yy), (x0 + seg * 0.88, yy)], fill=ACCENT_BRIGHT + (alpha,), width=SS * 3)
        neon(base, wave, 7)


# ---- pixel wordmark -----------------------------------------------------------------------------
def pixel_text(base, text, cy, max_w, px_max, face_top, face_bot, glow, extrude=0.0, gap=1):
    cells, cols = text_cells(text, gap)
    px = min(px_max, max_w / cols)
    w = cols * px
    ox, oy = (R - w) / 2, cy - 7 * px / 2
    # glow
    gl = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    pixels(ImageDraw.Draw(gl), cells, ox, oy, px, glow + (255,), inset=0.0)
    base.alpha_composite(gl.filter(ImageFilter.GaussianBlur(px * 1.1)))
    # extrusion (retro 3-D drop)
    if extrude > 0:
        ex = Image.new("RGBA", (R, R), (0, 0, 0, 0))
        ed = ImageDraw.Draw(ex)
        steps = int(px * extrude)
        for k in range(steps, 0, -SS):
            shade = 0.25 + 0.35 * (1 - k / steps)
            pixels(ed, cells, ox + k * 0.55, oy + k, px, tuple(int(c * shade) for c in ACCENT) + (255,), 0.0)
        base.alpha_composite(ex)
    # face: vertical gradient, each pixel a bevelled block
    face = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    fd = ImageDraw.Draw(face)
    for c, r in cells:
        t = r / 6.0
        col = tuple(int(face_top[i] * (1 - t) + face_bot[i] * t) for i in range(3))
        x, y = ox + c * px, oy + r * px
        g = px * 0.06
        fd.rectangle([x + g, y + g, x + px - g, y + px - g], fill=col + (255,))
        hi = tuple(min(255, int(v + (255 - v) * 0.55)) for v in col)
        fd.rectangle([x + g, y + g, x + px - g, y + g + px * 0.18], fill=hi + (255,))
        lo = tuple(int(v * 0.72) for v in col)
        fd.rectangle([x + g, y + px - g - px * 0.14, x + px - g, y + px - g], fill=lo + (255,))
    base.alpha_composite(face)
    return oy + 7 * px


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(ICON, exist_ok=True)
    img = background()
    img = add_stars(img)
    horizon = R * 0.60
    grid_floor(img, horizon)
    exhibit(img, horizon)
    # dark band behind the wordmark so it reads over the grid
    img.alpha_composite(soft(lambda dr: dr.rectangle([0, R * 0.665, R, R * 0.935], fill=(6, 8, 14, 205)), 30 * SS))
    pixel_text(img, NAME, R * 0.755, R * 0.90, R * 0.016, BRIGHT, ACCENT, ACCENT, extrude=0.55)
    pixel_text(img, TAG, R * 0.885, R * 0.62, R * 0.0072, TAG_COL, TAG_COL, ACCENT)

    final = img.convert("RGB").resize((FINAL, FINAL), Image.LANCZOS)
    p1 = os.path.join(OUT, MOD + "_logo.png")
    p2 = os.path.join(OUT, MOD + "_logo_400.png")
    p3 = os.path.join(ICON, MOD + "_logo.png")
    final.save(p1)
    final.resize((400, 400), Image.LANCZOS).save(p2)
    final.resize((256, 256), Image.LANCZOS).save(p3)
    for p in (p1, p2, p3):
        print("wrote", os.path.relpath(p, ROOT))




def generate_gif(source=None, output=None):
    source = source or os.path.join(OUT, "neroships_logo.png")
    output = output or os.path.join(OUT, "neroships_logo.gif")
    with Image.open(source) as image:
        logo = image.convert("RGB")
    logo.thumbnail((400, 400), Image.Resampling.LANCZOS)
    w, h = logo.size
    color = ACCENT
    frames = []
    for index in range(14):
        t = index / 14
        phase = 2 * math.pi * t
        overlay = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        draw = ImageDraw.Draw(overlay)
        # a glint sweeping across the exhibit
        x = w * (0.25 + 0.5 * t)
        draw.line((x, h * 0.12, x + w * 0.06, h * 0.40), fill=color + (110 + int(60 * math.sin(phase) ** 2),),
                  width=max(1, w // 120))
        overlay = overlay.filter(ImageFilter.MaxFilter(3))
        image = logo.convert("RGBA")
        image.alpha_composite(overlay.filter(ImageFilter.GaussianBlur(max(1, w * 0.008))))
        image.alpha_composite(overlay)
        frames.append(image.convert("RGB"))
    frames[0].save(output, save_all=True, append_images=frames[1:], duration=200, loop=0, optimize=True)
    return output


if __name__ == "__main__":
    import argparse
    parser = argparse.ArgumentParser(description="Generate the logo or animate its existing master PNG.")
    parser.add_argument("--gif", action="store_true", help="generate the animated logo")
    args = parser.parse_args()
    if args.gif:
        print("wrote", os.path.relpath(generate_gif(), ROOT))
    else:
        main()
