#!/usr/bin/env python3
"""Paint every NeroShips content texture (16x16 PNG) and the review contact sheet.

The PNG codec, palette and painters live in ``tools/art`` (standard library only). Every block texture gets the shared
finishing step of ``tools/neroland_style.py``, which needs Pillow; item textures do not. Deterministic and idempotent.
Writes ``common/src/main/resources/assets/neroships/textures/{block,item}/<name>.png`` and
``art/content_sheet.png`` (every texture at 8x with its name beneath).

Usage, from the repo root:
    python3 tools/gen_textures.py            # write the textures and the sheet, then re-read every file
    python3 tools/gen_textures.py --check    # exit 1 if a file is missing, differs in pixels or is orphaned
"""

import argparse
import math
import sys
from pathlib import Path

TOOLS = Path(__file__).resolve().parent
REPO = TOOLS.parent
sys.path.insert(0, str(TOOLS))

from art import png  # noqa: E402
from art.paint import (CLEAR, Img, at, blend, canvas, glow, grain, metal, noise, planks, plating, ring_shade,  # noqa: E402
                       rivet, rope, shade, sprite)
from art.palette import (AZURE, BLACK, BOTTLE, BRASS, CANVAS, COPPER, DOLPHIN, DYES, GLASS, GOLD, GREEN, IRON,  # noqa: E402
                         LIMED, MAHOGANY, OAK, PAPER, PINE, RED, ROPE, RUBBER, STEEL, TARRED, TEAK, VERDIGRIS,
                         WARM, WEATHERED, WHITE, YELLOW, dye_ramp, mix)

TEXTURES = REPO / "common" / "src" / "main" / "resources" / "assets" / "neroships" / "textures"
SHEET = REPO / "art" / "content_sheet.png"
MARK = b"neroland:style"                          # the PNG text key of a finished block texture

BLOCK = {}
ITEM = {}


def block(name):
    def deco(fn):
        BLOCK[name] = fn
        return fn
    return deco


def item(name):
    def deco(fn):
        ITEM[name] = fn
        return fn
    return deco


def disc(img, cx, cy, r, fn):
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if d <= r:
                c = fn(x, y, d)
                if c is not None:
                    img.set(x, y, c)


# --- cube materials --------------------------------------------------------------------------------------

BLOCK["oiled_deck_planking"] = lambda: planks(OAK, 11)
BLOCK["weathered_deck_planking"] = lambda: planks(WEATHERED, 12, offsets=(10, 3, 13, 7))
BLOCK["dark_deck_planking"] = lambda: planks(TARRED, 13, offsets=(3, 11, 7, 15))
BLOCK["caulked_planks"] = lambda: planks(PINE, 14, offsets=(8, 0, 8, 0), seam=(*BLACK[1], 255))
BLOCK["steel_hull_plating"] = lambda: plating(STEEL, 21)
BLOCK["azure_hull_plating"] = lambda: plating(AZURE[:1] + [AZURE[1], mix(AZURE[1], AZURE[2], 0.6), AZURE[2], AZURE[3]], 22, chips=STEEL)
BLOCK["white_hull_plating"] = lambda: plating(WHITE, 23, chips=STEEL)
BLOCK["red_hull_plating"] = lambda: plating(RED, 24, chips=STEEL)
BLOCK["black_hull_plating"] = lambda: plating(BLACK, 25, chips=STEEL)

# --- shared element materials ----------------------------------------------------------------------------

BLOCK["mahogany"] = lambda: grain(MAHOGANY, 31)
BLOCK["brass"] = lambda: metal(BRASS, 32, level=2.5, streak=0.9)
BLOCK["steel"] = lambda: metal(STEEL, 33)
BLOCK["dark_iron"] = lambda: metal(IRON, 34, level=2.2)
BLOCK["rope"] = lambda: rope(ROPE, 35)
BLOCK["paint_white"] = lambda: metal(WHITE, 36, level=2.8, streak=0.3)
BLOCK["paint_red"] = lambda: metal(RED, 37, level=2.4, streak=0.3)
BLOCK["paint_green"] = lambda: metal(GREEN, 38, level=2.4, streak=0.3)
BLOCK["glow_warm"] = lambda: glow(WARM, 41)
BLOCK["glow_azure"] = lambda: glow(AZURE, 42)
BLOCK["glow_red"] = lambda: glow(RED[1:] + [(255, 190, 170)], 43)
BLOCK["glow_green"] = lambda: glow(GREEN[1:] + [(200, 255, 214)], 44)
BLOCK["glow_violet"] = lambda: glow([(62, 34, 128), (84, 46, 168), (112, 66, 208), (150, 102, 240),
                                             (196, 160, 255), (240, 226, 255)], 45)


@block("fender")
def fender():
    # dark rubber, rounded left to right, with moulded ribs and scuffed ends
    def fn(x, y):
        round_ = math.cos((x - 6.5) / 16.0 * math.pi * 1.6) * 1.2
        t = 1.4 + round_ + (noise(x, y, 45) - 0.5) * 0.5
        if x % 4 == 1:
            t -= 0.55
        if y in (0, 15):
            t += 0.7
        if noise(x // 2, y // 3, 46) > 0.86:
            t += 0.6
        return at(RUBBER, t)
    return Img().each(fn)


# --- masts -----------------------------------------------------------------------------------------------

def mast_side(ramp, seed, band):
    def fn(x, y):
        round_ = math.cos((x - 6.0) / 16.0 * math.pi) * 1.1 - 0.35      # brightest left of centre
        t = 1.9 + round_ + (noise(x, y // 5, seed) - 0.5) * 0.6 + (noise(x, y, seed + 1) - 0.5) * 0.25
        if y == 14:
            return at(band, 1.2 + round_ * 0.8)
        if y == 15:
            return at(band, 2.6 + round_ * 0.9)
        if y == 0:
            t -= 0.5
        return at(ramp, t)
    return Img().each(fn)


BLOCK["wooden_mast_side"] = lambda: mast_side(OAK, 51, IRON)
BLOCK["steel_mast_side"] = lambda: mast_side(WHITE, 52, AZURE)


@block("wooden_mast_end")
def wooden_mast_end():
    def fn(x, y):
        d = max(abs(x - 7.5), abs(y - 7.5))
        ringv = (math.hypot(x - 7.5, y - 7.5) * 1.3) % 2.0
        t = 2.6 + (0.5 if ringv < 1 else -0.4) + (noise(x, y, 53) - 0.5) * 0.4
        if d > 4.6:
            t = 1.0 + (noise(x, y, 54) - 0.5) * 0.5
        return at(OAK, t)
    return Img().each(fn)


@block("steel_mast_end")
def steel_mast_end():
    img = metal(STEEL, 55)
    for i in range(3, 13):
        img.set(i, 3, at(STEEL, 3.8)); img.set(3, i, at(STEEL, 3.8))
        img.set(i, 12, at(STEEL, 0.8)); img.set(12, i, at(STEEL, 0.8))
    rivet(img, 7, 7, STEEL)
    return img


# --- portholes -------------------------------------------------------------------------------------------

def porthole(base, rim):
    img = base
    def fn(x, y, d):
        if d <= 4.0:
            c = GLASS[0]
            if x + y in (11, 12) and d < 3.4:
                c = GLASS[2] if x + y == 11 else GLASS[1]
            if d > 3.2 and ring_shade(x - 7.5, y - 7.5) > 0.2:
                return (40, 70, 100, 150)       # inner rim shadow on the lit side
            return c
        lit = ring_shade(x - 7.5, y - 7.5)
        return at(rim, 2.3 + lit * 1.5 + (0.4 if d < 5.0 else 0.0))
    disc(img, 7.5, 7.5, 6.3, fn)
    for bx, by in ((7, 1), (13, 7), (7, 13), (1, 7)):
        pass
    for ang in range(0, 360, 45):
        bx = int(round(7.5 + math.cos(math.radians(ang)) * 5.3))
        by = int(round(7.5 + math.sin(math.radians(ang)) * 5.3))
        img.set(bx, by, at(rim, 0.8))
    return img


BLOCK["brass_porthole"] = lambda: porthole(plating(BRASS, 61), BRASS)
BLOCK["steel_porthole"] = lambda: porthole(plating(STEEL, 62), STEEL)
BLOCK["wooden_porthole"] = lambda: porthole(planks(OAK, 63), BRASS)

# --- cargo -----------------------------------------------------------------------------------------------


@block("cargo_crate_side")
def cargo_crate_side():
    img = planks(PINE, 71, band=4, offsets=(16, 16, 16, 16))
    for i in range(16):
        for j in range(2):
            t = 1.6 + (0.9 if j == 0 else 0.0) + noise(i, j, 72) * 0.4
            img.set(i, j, at(OAK, t + 0.6)); img.set(i, 15 - j, at(OAK, t - 0.4))
            img.set(j, i, at(OAK, t + 0.6)); img.set(15 - j, i, at(OAK, t - 0.4))
    for i in range(2, 14):                                  # diagonal brace
        img.set(i, i, at(OAK, 2.9)); img.set(i, i + 1 if i < 13 else i, at(OAK, 1.4))
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        img.set(x, y, at(IRON, 3.0))
    return img


@block("cargo_crate_top")
def cargo_crate_top():
    img = planks(PINE, 73, band=4, offsets=(16, 16, 16, 16))
    for i in range(16):
        for j in range(2):
            t = 2.2 + noise(i, j, 74) * 0.5
            img.set(i, j, at(OAK, t + 0.5)); img.set(i, 15 - j, at(OAK, t - 0.6))
            img.set(j, i, at(OAK, t + 0.5)); img.set(15 - j, i, at(OAK, t - 0.6))
    glyph = ["..AA..", ".A..A.", "..AA..", "..AA..", "A.AA.A", "AAAAAA", ".AAAA."]      # stencilled anchor
    for gy, row in enumerate(glyph):
        for gx, ch in enumerate(row):
            if ch == "A":
                img.set(5 + gx, 4 + gy, at(AZURE, 1.6 + noise(gx, gy, 75) * 0.8))
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        img.set(x, y, at(IRON, 3.0))
    return img


@block("barrel_side")
def barrel_side():
    img = planks(OAK, 76, band=4, offsets=(16, 16, 16, 16))
    for y in range(16):
        for hx in (2, 12):
            img.set(hx, y, at(IRON, 3.2 + noise(hx, y, 77) * 0.5))
            img.set(hx + 1, y, at(IRON, 1.4 + noise(hx, y, 78) * 0.5))
    return img


@block("barrel_end")
def barrel_end():
    img = Img(16, 16, at(TARRED, 1.0))
    def fn(x, y, d):
        if d > 6.2:
            return at(IRON, 2.4 + ring_shade(x - 7.5, y - 7.5) * 1.4)
        t = 2.3 + (noise(x // 3, y, 79) - 0.5) * 0.9 + (0.5 if x % 3 == 0 else 0.0) - (0.9 if x % 3 == 2 else 0.0)
        return at(OAK, t)
    disc(img, 7.5, 7.5, 7.4, fn)
    img.rect(7, 7, 8, 8, at(TARRED, 0.5)); img.set(7, 7, at(OAK, 0.6))
    return img


# --- instrument and detail faces (painted where the model's auto-UV reads them) ---------------------------

def arrow_up(img, ramp, top=5):
    for x, y in ((7, top), (8, top), (6, top + 1), (7, top + 1), (8, top + 1), (9, top + 1),
                 (5, top + 2), (6, top + 2), (7, top + 2), (8, top + 2), (9, top + 2), (10, top + 2)):
        img.set(x, y, at(ramp, 2.6 + (0.9 if x < 8 else 0.0)))
    for y in range(top + 3, top + 6):
        img.set(7, y, at(ramp, 3.3)); img.set(8, y, at(ramp, 2.2))


def plate_frame(img, ramp, x1, y1, x2, y2):
    for x in range(x1, x2 + 1):
        img.set(x, y1, at(ramp, 3.7)); img.set(x, y2, at(ramp, 1.0))
    for y in range(y1, y2 + 1):
        img.set(x1, y, at(ramp, 3.7)); img.set(x2, y, at(ramp, 1.0))


@block("helm_top")
def helm_top():
    img = grain(MAHOGANY, 81, vertical=True)
    plate_frame(img, BRASS, 4, 4, 11, 11)
    arrow_up(img, AZURE)
    return img


@block("brass_helm_top")
def brass_helm_top():
    img = metal(BRASS, 82, level=2.6, streak=0.8)
    plate_frame(img, BRASS, 4, 4, 11, 11)
    img.rect(5, 5, 10, 10, at(TARRED, 1.2))
    arrow_up(img, AZURE)
    return img


@block("steel_helm_screen")
def steel_helm_screen():
    img = metal(STEEL, 83)
    img.rect(3, 3, 12, 6, at(BLACK, 0.6))
    plate_frame(img, STEEL, 2, 2, 13, 7)
    for x in range(3, 13):
        img.set(x, 5, at(AZURE, 1.2))
        if x % 2 == 1:
            img.set(x, 4, at(AZURE, 2.4))
    img.set(7, 3, at(AZURE, 4)); img.set(8, 3, at(AZURE, 4)); img.set(7, 4, at(AZURE, 3.4)); img.set(8, 4, at(AZURE, 3.4))
    img.set(4, 6, at(AZURE, 3)); img.set(11, 6, at(WARM, 2))
    return img


@block("steel_helm_desk")
def steel_helm_desk():
    img = metal(STEEL, 84, level=2.0)
    arrow_up(img, AZURE, top=7)
    for x, y, r in ((3, 8, BRASS), (3, 10, BRASS), (12, 8, RED), (12, 10, GREEN)):
        img.set(x, y, at(r, 3.6)); img.set(x + 1, y, at(r, 2.0))
    return img


@block("binnacle_dial")
def binnacle_dial():
    img = metal(BRASS, 85, level=2.4, streak=0.8)
    def fn(x, y, d):
        if d > 3.3:
            return at(BRASS, 2.4 + ring_shade(x - 7.5, y - 7.5) * 1.5)
        return at(PAPER, 3.6 + (noise(x, y, 86) - 0.5) * 0.4)
    disc(img, 7.5, 7.5, 4.3, fn)
    img.set(7, 4, at(AZURE, 2)); img.set(8, 4, at(AZURE, 2))                 # north mark
    for x, y in ((7, 5), (7, 6), (8, 6), (7, 7)):
        img.set(x, y, at(RED, 2.2))                                           # needle, north half
    for x, y in ((8, 8), (8, 9), (7, 9), (8, 10)):
        img.set(x, y, at(IRON, 1.5))
    for x, y in ((5, 7), (10, 8), (7, 11), (8, 11)):
        img.set(x, y, at(IRON, 2.5))                                          # cardinal ticks
    return img


@block("depth_sounder_display")
def depth_sounder_display():
    img = metal(STEEL, 87)
    plate_frame(img, STEEL, 4, 7, 11, 13)
    img.rect(5, 8, 10, 12, at(BLACK, 0.5))
    bed = (11, 11, 12, 12, 11, 10)
    for i, x in enumerate(range(5, 11)):
        img.set(x, bed[i], at(AZURE, 2.8))
        for y in range(bed[i] + 1, 13):
            img.set(x, y, at(AZURE, 0.6))
    img.set(7, 8, at(AZURE, 4)); img.set(7, 9, at(AZURE, 1.6))               # the ping
    img.set(12, 9, at(WARM, 2.2)); img.set(12, 11, at(GREEN, 3.2))
    return img


@block("chart_table_top")
def chart_table_top():
    img = Img().each(lambda x, y: at(PAPER, 3.3 + (noise(x, y, 88) - 0.5) * 0.5))
    coast = (9, 9, 8, 7, 7, 8, 10, 11, 11, 10, 9, 9, 10, 12)
    for i, y in enumerate(range(1, 15)):
        for x in range(1, 15):
            if x < coast[i]:
                img.set(x, y, at(AZURE, 3.3 + (noise(x, y, 89) - 0.5) * 0.5 - (0.9 if x == coast[i] - 1 else 0)))
        img.set(coast[i], y, at(PAPER, 0.8))
    for i in range(6):                                                         # a course line
        img.set(2 + i, 12 - i, at(RED, 2.0))
    for x, y in ((12, 3), (11, 3), (13, 3), (12, 2), (12, 4)):
        img.set(x, y, at(IRON, 1.5))                                           # compass rose
    for x, y in ((12, 10), (13, 11), (12, 12)):
        img.set(x, y, at(BRASS, 3.0))                                          # dividers
    for i in range(16):
        t = 2.4 + noise(i, 0, 90) * 0.6
        img.set(i, 0, at(MAHOGANY, t + 0.8)); img.set(0, i, at(MAHOGANY, t + 0.8))
        img.set(i, 15, at(MAHOGANY, t - 1.0)); img.set(15, i, at(MAHOGANY, t - 1.0))
    return img


@block("ticket_box_front")
def ticket_box_front():
    img = Img().each(lambda x, y: at(MAHOGANY, 2.0 + (noise(x, y, 92) - 0.5) * 0.7))
    plate_frame(img, BRASS, 4, 3, 11, 7)
    img.rect(5, 4, 10, 6, at(PAPER, 3.6))                                      # the fare card
    for x, y in ((6, 4), (7, 4), (9, 4), (6, 6), (7, 6), (8, 6)):
        img.set(x, y, at(IRON, 1.5))
    img.set(9, 6, at(RED, 2.2))
    for x in range(5, 11):                                                     # the ticket slot
        img.set(x, 8, at(BLACK, 0.4))
        img.set(x, 9, at(BRASS, 2.8))
    for i in range(16):
        t = noise(i, 1, 93) * 0.6
        img.set(i, 0, at(MAHOGANY, 3.0 + t)); img.set(i, 15, at(MAHOGANY, 1.0 + t))
    return img


def signal_lamp_front(lit):
    img = metal(STEEL, 91)
    plate_frame(img, STEEL, 4, 3, 11, 10)
    def fn(x, y, d):
        if d > 2.9:
            return at(BRASS, 2.4 + ring_shade(x - 7.5, y - 6.5) * 1.5)
        if lit:
            return at(WARM, 4.3 - d * 0.9)
        return at(STEEL, 0.4 + (0.9 if y % 2 else 0.0) + (0.8 if x + y == 12 else 0.0))
    disc(img, 7.5, 6.5, 3.6, fn)
    return img


BLOCK["signal_lamp_front"] = lambda: signal_lamp_front(False)
BLOCK["signal_lamp_front_lit"] = lambda: signal_lamp_front(True)


@block("nameboard")
def nameboard():
    img = grain(MAHOGANY, 92)
    img.rect(0, 1, 15, 7, at(AZURE, 1.5))
    for y in range(2, 7):
        for x in range(1, 15):
            img.set(x, y, at(AZURE, 1.9 + (noise(x, y, 93) - 0.5) * 0.5))
    plate_frame(img, WHITE, 0, 1, 15, 7)                     # rows 2..6 stay a clean field: the renderer letters it
    return img


def stripes(a, b, seed, band=4):
    def fn(x, y):
        ramp = a if (y // band) % 2 == 0 else b
        t = 2.7 + (noise(x, y, seed) - 0.5) * 0.5 + math.cos((x - 6.0) / 16.0 * math.pi) * 0.8 - 0.4
        if y % band == 0:
            t += 0.4
        return at(ramp, t)
    return Img().each(fn)


BLOCK["marker_stripes"] = lambda: stripes(AZURE, WHITE, 94)
BLOCK["beacon_stripes"] = lambda: stripes(RED, WHITE, 95, band=3)


def buoy(ramp, seed):
    img = metal(ramp, seed, level=2.5, streak=0.4)
    for x in range(16):
        img.set(x, 9, at(WHITE, 3.4)); img.set(x, 10, at(WHITE, 2.4))
        for y in (13, 14, 15):
            t = 1.4 - (y - 13) * 0.4 + noise(x, y, seed + 1) * 0.5
            img.set(x, y, at(GREEN, 0.8) if noise(x, y, seed + 2) > 0.7 else at(ramp, t))
        if x % 5 == 2:
            img.set(x, 5, at(ramp, 4.0)); img.set(x, 6, at(ramp, 0.8))
    return img


BLOCK["buoy_red"] = lambda: buoy(RED, 96)
BLOCK["buoy_green"] = lambda: buoy(GREEN, 97)


@block("funnel_side")
def funnel_side():
    img = metal(BLACK, 98, level=2.4)
    def fn(x, y):
        round_ = math.cos((x - 6.0) / 16.0 * math.pi) * 1.0 - 0.4
        if y in (3, 4, 5):
            return at(AZURE, 2.0 + round_ + (0.5 if y == 3 else 0.0))
        if y in (2, 6):
            return at(WHITE, 2.4 + round_)
        base = img.get(x, y)
        return shade(base, 1.0 + round_ * 0.35)
    img.each(fn)
    for x in (3, 8, 12):
        img.set(x, 12, at(BLACK, 4.0)); img.set(x, 13, at(BLACK, 0.3))
    return img


@block("funnel_top")
def funnel_top():
    img = metal(BLACK, 99)
    def fn(x, y):
        d = max(abs(x - 7.5), abs(y - 7.5))
        if d > 5.6:
            return None
        if d > 3.6:
            return at(STEEL, 2.4 + ring_shade(x - 7.5, y - 7.5) * 1.3)
        return at(BLACK, 0.2 + noise(x, y, 100) * 0.8)
    return img.each(fn)


@block("life_ring")
def life_ring():
    img = Img()
    def fn(x, y, d):
        if d < 2.9:
            return None
        lit = ring_shade(x - 7.5, y - 7.5)
        band = abs(x - 7.5) < 1.6 or abs(y - 7.5) < 1.6
        if d > 5.6:
            return at(ROPE, 1.6 + lit * 1.2 + ((x + y) % 2) * 0.8)
        return at(RED if band else WHITE, 2.7 + lit * 1.1 + (noise(x, y, 101) - 0.5) * 0.3)
    disc(img, 7.5, 7.5, 6.4, fn)
    return img


@block("ship_plaque")
def ship_plaque():
    img = Img()
    for y in range(5, 11):
        for x in range(3, 13):
            img.set(x, y, at(BRASS, 2.6 + (noise(x // 4, y, 102) - 0.5) * 0.7))
    plate_frame(img, BRASS, 3, 5, 12, 10)                    # the field inside stays clean: the renderer letters it
    for x, y in ((4, 6), (11, 6), (4, 9), (11, 9)):          # corner screws
        img.set(x, y, at(BRASS, 0.7))
    return img


def scales(ramp, belly, seed):
    def fn(x, y):
        row = y // 3
        cx = (x + (2 if row % 2 else 0)) % 4
        t = 2.2 + (0.9 if (y % 3 == 0 and cx in (1, 2)) else 0.0) - (0.9 if (y % 3 == 2 and cx in (0, 3)) else 0.0)
        t += (noise(x, y, seed) - 0.5) * 0.4
        return at(ramp, t)
    return Img().each(fn)


BLOCK["figurehead_seabird"] = lambda: scales(WHITE, WHITE, 103)
WYRM = [mix(AZURE[i], GREEN[i], 0.55) for i in range(5)]
BLOCK["figurehead_tidewyrm"] = lambda: scales([mix(WYRM[i], BLACK[i], 0.25) for i in range(5)], GREEN, 105)
BLOCK["wyrm_belly"] = lambda: grain([mix(PAPER[i], WYRM[i], 0.3) for i in range(5)], 106)
BLOCK["limed_horn"] = lambda: grain(LIMED, 107, vertical=True)
BLOCK["figurehead_serpent"] = lambda: scales([mix(GREEN[i], AZURE[i], 0.35) for i in range(5)], GREEN, 104)


@block("mooring_post_side")
def mooring_post_side():
    img = mast_side(TARRED[1:] + [OAK[2]], 105, IRON)
    def fn(x, y):
        if y >= 12:
            if noise(x, y, 106) > 0.55:
                return at(GREEN, 0.6 + noise(x, y, 107) * 1.2)
            return shade(img.get(x, y), 0.7)
        if y >= 14:
            return None
        return None
    return img.each(fn)


@block("rope_ladder")
def rope_ladder():
    img = Img()
    for y in range(16):
        for rx in (2, 12):
            img.set(rx, y, at(ROPE, 2.9 + ((y + rx) % 2) * 0.7))
            img.set(rx + 1, y, at(ROPE, 1.1 + ((y + rx) % 2) * 0.7))
    for ry in (1, 5, 9, 13):
        for x in range(1, 15):
            img.set(x, ry, at(OAK, 3.0 + noise(x, ry, 108) * 0.8))
            img.set(x, ry + 1, at(OAK, 1.0 + noise(x, ry, 109) * 0.6))
        for rx in (2, 12):                                    # lashings
            img.set(rx, ry, at(ROPE, 3.8)); img.set(rx + 1, ry + 1, at(ROPE, 0.8))
    return img


@block("deck_hatch")
def deck_hatch():
    img = grain(OAK, 110)
    for y in range(2, 14):
        for x in range(2, 14):
            if x % 3 == 0 or y % 3 == 0:
                img.set(x, y, CLEAR)
            elif x % 3 == 1 and y % 3 == 1:
                img.set(x, y, at(OAK, 3.2))
            else:
                img.set(x, y, at(OAK, 1.6 if (x % 3 == 2 and y % 3 == 2) else 2.4))
    for i in range(16):
        for j in range(2):
            t = 2.3 + noise(i, j, 111) * 0.5
            img.set(i, j, at(MAHOGANY, t + 0.7)); img.set(j, i, at(MAHOGANY, t + 0.7))
            img.set(i, 15 - j, at(MAHOGANY, t - 0.8)); img.set(15 - j, i, at(MAHOGANY, t - 0.8))
    for x, y, t in ((7, 14, 3.6), (8, 14, 2.6), (7, 15, 2.2), (8, 15, 1.2)):
        img.set(x, y, at(BRASS, t))
    return img


def door_base(seed):
    img = grain(MAHOGANY, seed, vertical=True, level=2.4)
    for y in range(16):
        img.set(0, y, at(MAHOGANY, 3.6)); img.set(1, y, at(MAHOGANY, 1.6))
        img.set(15, y, at(MAHOGANY, 0.6)); img.set(14, y, at(MAHOGANY, 2.8))
        img.set(5, y, at(MAHOGANY, 1.0)); img.set(10, y, at(MAHOGANY, 1.0))
    return img


@block("ships_door_top")
def ships_door_top():
    img = door_base(112)
    for x in range(16):
        img.set(x, 0, at(MAHOGANY, 3.8)); img.set(x, 1, at(MAHOGANY, 1.4))
    def fn(x, y, d):
        if d <= 2.6:
            return CLEAR if d <= 2.2 else (40, 70, 100, 255)
        return at(BRASS, 2.4 + ring_shade(x - 7.5, y - 7.5) * 1.5)
    disc(img, 7.5, 7.5, 4.3, fn)
    return img


@block("ships_door_bottom")
def ships_door_bottom():
    img = door_base(113)
    img.rect(3, 3, 12, 9, at(MAHOGANY, 1.9))
    plate_frame(img, [MAHOGANY[4], MAHOGANY[3], MAHOGANY[2], MAHOGANY[0], MAHOGANY[0]], 3, 3, 12, 9)
    for x in range(1, 15):
        img.set(x, 12, at(BRASS, 3.6)); img.set(x, 13, at(BRASS, 2.6 + noise(x, 13, 114) * 0.6))
        img.set(x, 14, at(BRASS, 2.2)); img.set(x, 15, at(BRASS, 0.9))
    img.set(13, 1, at(BRASS, 3.8)); img.set(13, 2, at(BRASS, 2.0)); img.set(12, 1, at(BRASS, 2.8))
    return img


def sail_tex(colour, seed):
    return canvas(dye_ramp(colour), seed)


def pennant_tex(colour, seed):
    ramp = dye_ramp(colour)
    img = Img()
    folds = (0.2, 0.3, 0.1, -0.2, -0.4, -0.2, 0.1, 0.3, 0.2, -0.1, -0.4, -0.3, 0.0, 0.2, 0.1, -0.2)
    for x in range(16):
        half = 4.6 - x * 0.16
        for y in range(2, 12):
            off = abs(y - 6.5)
            if off > half:
                continue
            if x >= 11 and off < (x - 10) * 0.55:
                continue                                     # swallowtail notch
            t = 3.0 + folds[x] + (noise(x, y, seed) - 0.5) * 0.3 + ((x + y) % 2) * 0.15
            if off > half - 1:
                t += 0.5 if y < 7 else -0.8
            img.set(x, y, at(ramp, t))
    for y in range(2, 12):
        img.set(0, y, at(CANVAS, 3.6)); img.set(1, y, at(CANVAS, 2.4))
    img.set(0, 3, at(BRASS, 3.2)); img.set(0, 10, at(BRASS, 3.2))
    return img


for _i, (_name, _colour) in enumerate(DYES):
    BLOCK["sail_" + _name] = (lambda c=_colour, s=_i: sail_tex(c, 120 + s))
    BLOCK["pennant_" + _name] = (lambda c=_colour, s=_i: pennant_tex(c, 140 + s))



# --- 0.1.0-beta.8: more planking, plating and fittings ----------------------------------------------------

BLOCK["teak_deck_planking"] = lambda: planks(TEAK, 201, offsets=(12, 5, 9, 1), seam=(*TARRED[0], 255))
BLOCK["whitewashed_deck_planking"] = lambda: planks(LIMED, 202, offsets=(4, 12, 8, 0))
BLOCK["green_hull_plating"] = lambda: plating(GREEN, 203, chips=STEEL)
BLOCK["yellow_hull_plating"] = lambda: plating(YELLOW, 204, chips=STEEL)
BLOCK["glow_yellow"] = lambda: glow(YELLOW[1:] + [(255, 250, 200)], 205)
BLOCK["buoy_yellow"] = lambda: buoy(YELLOW, 206)
BLOCK["paint_black"] = lambda: metal(BLACK, 208, level=1.6, streak=0.3)
BLOCK["gilt"] = lambda: metal(GOLD, 207, level=2.5, streak=0.9)


@block("copper_sheathing")
def copper_sheathing():
    # overlapping nailed sheets, four rows of two, each row offset; a little verdigris in the laps
    def fn(x, y):
        row, ry = y // 4, y % 4
        off = (0, 5, 10, 3)[row]
        sx = (x - off) % 8
        t = 2.3 + (noise((x - off) // 8 + row * 3, row, 211) - 0.5) * 0.9 + (noise(x, y, 212) - 0.5) * 0.4
        if ry == 0:
            t += 0.9
        if ry == 3:
            t = 0.5 + noise(x, y, 213) * 0.4
            if noise(x // 2, y, 214) > 0.72:
                return at(VERDIGRIS, 1.4 + noise(x, y, 215) * 1.2)
        elif sx == 0:
            t = 0.8
        elif sx == 1:
            t += 0.5
        if ry == 1 and sx in (3, 6):
            t = 3.9                                          # nail heads
        if ry == 2 and sx in (3, 6):
            t -= 0.7
        return at(COPPER, t)
    return Img().each(fn)


@block("shrouds")
def shrouds():
    img = Img()
    for y in range(16):
        for x in range(16):
            d1, d2 = (x + y) % 8, (x - y) % 8
            if d1 == 0 or d2 == 0:
                img.set(x, y, at(TARRED, 2.6 + ((x + y) % 2) * 0.9 + (0.6 if d1 == 0 else 0.0)))
            elif d1 == 1 or d2 == 1:
                img.set(x, y, at(TARRED, 0.9))
    for ry in (3, 11):                                       # ratlines
        for x in range(16):
            img.set(x, ry, at(ROPE, 2.4 + (x % 2) * 1.0)); img.set(x, ry + 1, at(ROPE, 0.9))
    for x, y in ((0, 0), (8, 8), (0, 8), (8, 0), (4, 4), (12, 12), (4, 12), (12, 4)):      # knots
        img.set(x, y, at(ROPE, 3.8))
    return img


@block("ships_ladder")
def ships_ladder():
    img = Img()
    for y in range(16):
        for rx in (2, 12):
            img.set(rx, y, at(STEEL, 3.6)); img.set(rx + 1, y, at(STEEL, 1.6))
    for ry in (1, 5, 9, 13):
        for x in range(2, 14):
            img.set(x, ry, at(STEEL, 3.9 if x not in (2, 13) else 2.8)); img.set(x, ry + 1, at(STEEL, 1.0))
        for rx in (2, 12):
            img.set(rx, ry, at(WHITE, 3.6)); img.set(rx + 1, ry + 1, at(IRON, 1.5))
    return img


@block("chain")
def chain():
    # links two pixels long, alternately seen flat and edge on; tiles in both directions
    def fn(x, y):
        k = (x + y * 3) % 4
        return at(IRON, (3.9, 2.6, 1.0, 2.2)[k] + (noise(x, y, 221) - 0.5) * 0.4)
    return Img().each(fn)


@block("steel_deck_hatch")
def steel_deck_hatch():
    img = metal(WHITE, 222, level=2.5, streak=0.3)
    plate_frame(img, STEEL, 0, 0, 15, 15)
    plate_frame(img, [WHITE[0], WHITE[1], WHITE[2], WHITE[4], WHITE[4]], 2, 2, 13, 13)
    def fn(x, y, d):                                         # the locking wheel
        if 2.6 <= d <= 3.9:
            return at(STEEL, 2.2 + ring_shade(x - 7.5, y - 7.5) * 1.6)
        if d < 1.3:
            return at(AZURE, 2.6 - d)
        if (abs(x - 7.5) < 1 or abs(y - 7.5) < 1) and d < 2.6:
            return at(STEEL, 1.4)
        return None
    disc(img, 7.5, 7.5, 3.9, fn)
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14), (7, 1), (8, 14)):
        img.set(x, y, at(STEEL, 0.6))
    for x in (4, 5, 10, 11):                                 # hinges along the top edge
        img.set(x, 0, at(IRON, 2.6)); img.set(x, 1, at(IRON, 1.2))
    return img


def steel_door_base(seed):
    img = metal(WHITE, seed, level=2.6, streak=0.3)
    for y in range(16):
        img.set(0, y, at(STEEL, 3.6)); img.set(1, y, at(WHITE, 1.2))
        img.set(15, y, at(STEEL, 0.8)); img.set(14, y, at(WHITE, 1.6))
    return img


@block("steel_ships_door_top")
def steel_ships_door_top():
    img = steel_door_base(223)
    for x in range(16):
        img.set(x, 0, at(STEEL, 3.6)); img.set(x, 1, at(WHITE, 1.2))
    def fn(x, y, d):
        if d <= 2.6:
            return CLEAR if d <= 2.2 else (40, 70, 100, 255)
        return at(STEEL, 2.2 + ring_shade(x - 7.5, y - 7.5) * 1.6)
    disc(img, 7.5, 7.5, 4.3, fn)
    for ang in range(0, 360, 60):
        img.set(int(round(7.5 + math.cos(math.radians(ang)) * 3.6)), int(round(7.5 + math.sin(math.radians(ang)) * 3.6)),
                at(STEEL, 0.6))
    for y in (3, 13):                                        # dog levers
        img.set(12, y, at(IRON, 3.0)); img.set(13, y, at(IRON, 2.0)); img.set(13, y + 1, at(IRON, 1.0))
    for x in range(3, 13):
        img.set(x, 15, at(AZURE, 2.2))
    return img


@block("steel_ships_door_bottom")
def steel_ships_door_bottom():
    img = steel_door_base(224)
    for x in range(3, 13):
        img.set(x, 0, at(AZURE, 1.6))
    def fn(x, y, d):                                         # the locking wheel
        if 2.4 <= d <= 3.6:
            return at(STEEL, 2.0 + ring_shade(x - 7.5, y - 5.5) * 1.6)
        if d < 1.2:
            return at(IRON, 2.6)
        if (abs(x - 7.5) < 1 or abs(y - 5.5) < 1) and d < 2.4:
            return at(STEEL, 1.2)
        return None
    disc(img, 7.5, 5.5, 3.6, fn)
    for y in (2, 11):
        img.set(12, y, at(IRON, 3.0)); img.set(13, y, at(IRON, 2.0)); img.set(13, y + 1, at(IRON, 1.0))
    for x in range(1, 15):                                   # the sill: a raised coaming with hazard paint
        img.set(x, 13, at(STEEL, 3.4)); img.set(x, 14, at(YELLOW if (x // 2) % 2 else BLACK, 2.6))
        img.set(x, 15, at(STEEL, 0.8))
    return img


@block("cargo_net")
def cargo_net():
    img = Img()
    for y in range(16):
        for x in range(16):
            d1, d2 = (x + y) % 5, (x - y) % 5
            if d1 == 0 or d2 == 0:
                img.set(x, y, at(ROPE, 2.2 + ((x * 3 + y) % 2) * 0.9 + (0.7 if d1 == 0 and d2 == 0 else 0.0)))
    for i in range(16):                                      # a bound edge
        t = 2.6 + (i % 2) * 0.9
        img.set(i, 0, at(ROPE, t + 0.5)); img.set(0, i, at(ROPE, t + 0.5))
        img.set(i, 15, at(ROPE, t - 1.0)); img.set(15, i, at(ROPE, t - 1.0))
    return img


@block("figurehead_dolphin")
def figurehead_dolphin():
    # smooth grey skin, lighter across the top of every face, with a few carved flow lines
    def fn(x, y):
        t = 2.5 + (7.5 - y) / 16.0 * 1.4 + (noise(x // 4, y // 2, 231) - 0.5) * 0.5 + (noise(x, y, 232) - 0.5) * 0.25
        if (x + y * 2) % 11 == 0:
            t -= 0.6
        return at(DOLPHIN, t)
    return Img().each(fn)


@block("figurehead_lion")
def figurehead_lion():
    # gilded fur: short carved locks, each lit at the top left
    def fn(x, y):
        lock = (x + (y // 2) * 3) % 4
        t = 2.4 + (0.9, 0.2, -0.7, 0.0)[lock] + (0.4 if y % 2 == 0 else -0.2) + (noise(x, y, 233) - 0.5) * 0.4
        return at(GOLD, t)
    return Img().each(fn)


def searchlight_lens(lit):
    img = metal(STEEL, 234, level=2.1)
    def fn(x, y, d):
        if d > 5.4:
            return at(STEEL, 2.4 + ring_shade(x - 7.5, y - 7.5) * 1.6)
        if d > 4.6:
            return at(IRON, 1.6)
        if lit:
            return at(WARM, 4.4 - d * 0.55 + (0.3 if (x + y) % 3 == 0 else 0.0))
        if x == 7 or y == 7:
            return at(STEEL, 1.2)                            # the guard bars
        c = GLASS[1] if x + y in (11, 12) else GLASS[0]
        return blend(at(IRON, 1.2), c, 0.55 if x + y in (11, 12) else 0.35)
    disc(img, 7.5, 7.5, 6.4, fn)
    return img


BLOCK["searchlight_lens"] = lambda: searchlight_lens(False)
BLOCK["searchlight_lens_lit"] = lambda: searchlight_lens(True)


@block("tyre")
def tyre():
    def fn(x, y):
        t = 1.5 + (noise(x, y, 235) - 0.5) * 0.5 + (7.5 - y) / 16.0 * 0.9
        if (x + y) % 4 == 0:
            t -= 0.8                                         # tread
        elif (x + y) % 4 == 1:
            t += 0.5
        return at(RUBBER, t)
    return Img().each(fn)


@block("bottle_glass")
def bottle_glass():
    img = Img()
    for y in range(16):
        for x in range(16):
            c = BOTTLE[0]
            if (x + y) % 9 == 0:
                c = BOTTLE[2]
            elif (x + y) % 9 == 1 or y % 8 == 0:
                c = BOTTLE[1]
            img.set(x, y, c)
    return img


@block("deck_chair_canvas")
def deck_chair_canvas():
    base = canvas(dye_ramp((236, 232, 218)), 236)
    blue = canvas(dye_ramp((64, 156, 255)), 237)
    return Img().each(lambda x, y: (blue if (x // 2) % 2 else base).get(x, y))


def flag_line_tex(colour, seed):
    # read by a plane 16 wide and 8 high: the line across the top, five small pointed flags beneath it
    ramp, white = dye_ramp(colour), dye_ramp((236, 232, 218))
    img = Img()
    sag = (0, 0, 1, 1, 1, 2, 2, 2, 2, 2, 2, 1, 1, 1, 0, 0)
    for x in range(16):
        img.set(x, sag[x], at(ROPE, 2.4 + (x % 2) * 1.0))
    for n in range(5):
        x0 = n * 3 + 1
        r = ramp if n % 2 == 0 else white
        for dx, depth in ((0, 4), (1, 5), (2, 3)):
            x = x0 + dx
            for dy in range(depth):
                t = 3.2 - dy * 0.35 + (0.5 if dx == 0 else -0.4 if dx == 2 else 0.0) + (noise(x, dy, seed) - 0.5) * 0.3
                img.set(x, sag[x] + 1 + dy, at(r, t))
    return img


for _i, (_name, _colour) in enumerate(DYES):
    BLOCK["signal_flag_line_" + _name] = (lambda c=_colour, s=_i: flag_line_tex(c, 240 + s))

# --- item sprites ----------------------------------------------------------------------------------------

def legend(**ramps):
    """{'o': (RAMP, t), ...} -> colours."""
    return {ch: (v if len(v) == 4 and isinstance(v[0], int) else at(v[0], v[1])) for ch, v in ramps.items()}


@item("rope_coil")
def rope_coil():
    return sprite([
        "................",
        ".....oooooo.....",
        "...ooLLlLLloo...",
        "..oLLlooooLLlo..",
        ".oLlooddddoolLo.",
        ".oLLod....doLlo.",
        ".olLod....doLLo.",
        ".oLlod....dolLo.",
        ".oLLood..dooLlo.",
        "..olLoooooolLo..",
        "..oLLlLLlLLLlo..",
        "...oolLLlLloo...",
        ".....ooooolLo...",
        "..........oLlo..",
        "...........oLo..",
        "............o...",
    ], legend(o=(ROPE, 0), L=(ROPE, 3.6), l=(ROPE, 2.3), d=(ROPE, 1)))


@item("canvas_bolt")
def canvas_bolt():
    return sprite([
        "................",
        "................",
        "..oooooooooooo..",
        ".oCsoCCCCCCCCCo.",
        "oCscoCCcCCCCCCco",
        "oCcsoCCCCCcCCCco",
        "oCscoCcCCCCCCcco",
        "oCcsoCCCCCCCcceo",
        "oCscoCCCcCCcceeo",
        ".oCsocccccceeeo.",
        "..oooooooooCCCo.",
        "..........oCCcco",
        "..........occceo",
        "...........oooo.",
        "................",
        "................",
    ], legend(o=(CANVAS, 0), C=(CANVAS, 4), c=(CANVAS, 3), s=(CANVAS, 1), e=(CANVAS, 2)))


@item("brass_fittings")
def brass_fittings():
    return sprite([
        "................",
        "..oooo....ooo...",
        ".oHBBbo..oHBbo..",
        ".oBo.obo.oBbdo..",
        ".oBo.obo..ooo...",
        ".oBbbbdo........",
        "..ooooo.........",
        "................",
        "..ooo......ooo..",
        ".oHBBoooooobBbo.",
        ".oBBBBBBBBBBbbo.",
        "..ooooBbbdoooo..",
        ".....oBbbdo.....",
        "....ooBbbdoo....",
        "...oHBBBbbbdo...",
        "...oooooooooo...",
    ], legend(o=(BRASS, 0), H=(BRASS, 4), B=(BRASS, 3), b=(BRASS, 2), d=(BRASS, 1)))


@item("tar_bucket")
def tar_bucket():
    return sprite([
        "................",
        "....oooooooo....",
        "...o........o...",
        "..oooooooooooo..",
        "..oLSssssssSdo..",
        "..oTTTtTTTTTTo..",
        "..oTtTTTTTtTTo..",
        "..oLSsssssssdo..",
        "..oLSssssssddo..",
        "...oLSsssssdo...",
        "...oLSssssddo...",
        "...oLSssssddo...",
        "....oLSsssdo....",
        "....oLSssddo....",
        ".....oooooo.....",
        "................",
    ], legend(o=(IRON, 0.5), L=(STEEL, 4), S=(STEEL, 3), s=(STEEL, 2), d=(STEEL, 1), T=(BLACK, 0.6), t=(BLACK, 3.4)))


def ball(img, cx, cy, r):
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if d <= r:
                light = 2.6 - (x - cx + y - cy) / r * 1.3
                img.set(x, y, at(IRON, 0) if d > r - 0.9 else at(IRON, light + 0.6))
    return img


@item("round_shot")
def round_shot():
    img = ball(Img(), 7.5, 7.5, 6)
    for x, y in ((5, 4), (4, 5), (5, 5)):
        img.set(x, y, at(STEEL, 4))
    return img


@item("chain_shot")
def chain_shot():
    img = Img()
    for i in range(4, 12):
        img.set(i, 15 - i, at(STEEL, 3.4 if i % 2 else 1.4))
        img.set(i, 16 - i, at(STEEL, 1.0 if i % 2 else 2.8))
    ball(img, 3.8, 11.2, 3.4)
    ball(img, 11.2, 3.8, 3.4)
    img.set(3, 10, at(STEEL, 4))
    img.set(10, 3, at(STEEL, 4))
    return img


@item("grapple_shot")
def grapple_shot():
    return sprite([
        "................",
        "..oo...oo...oo..",
        ".oSo..oSSo..oSo.",
        ".osSo.oSso.oSso.",
        "..osSooSsooSso..",
        "...osSSSsSSso...",
        "....oosSssoo....",
        "......oSso......",
        "......oSso......",
        "......oBbo......",
        "......orRo......",
        ".......oRro.....",
        "......orRo......",
        ".....orRo.......",
        "......oo........",
        "................",
    ], legend(o=(IRON, 0), S=(STEEL, 4), s=(STEEL, 2), B=(BRASS, 3), b=(BRASS, 1.6), R=(ROPE, 3.4), r=(ROPE, 1.6)))


@item("boarding_line")
def boarding_line():
    return sprite([
        "..........ooo...",
        ".........oSSSo..",
        "........oSo.oSo.",
        "........oo..osSo",
        "...........osSo.",
        "..........osSo..",
        ".........oBbo...",
        "........orRo....",
        ".......orRo.....",
        "..ooooorRo......",
        ".oRRRRRRo.......",
        "oRroooorRo......",
        "oRo....oRo......",
        "oRroooorRo......",
        ".oRRRRRRo.......",
        "..oooooo........",
    ], legend(o=(IRON, 0), S=(STEEL, 4), s=(STEEL, 2), B=(BRASS, 3), b=(BRASS, 1.6), R=(ROPE, 3.4), r=(ROPE, 1.6)))


@item("wyrmscale")
def wyrmscale():
    img = Img()
    for y in range(1, 15):
        half = 6.2 - abs(y - 6.0) * (0.35 if y < 6 else 0.72)
        for x in range(16):
            d = abs(x - 7.5)
            if d <= half:
                edge = d > half - 1 or y in (1, 14)
                t = 0.2 if edge else 2.6 - (x - 7.5) * 0.22 - (y - 7) * 0.12 + (0.9 if (y + int(d)) % 4 == 0 else 0)
                img.set(x, y, at(WYRM, t))
    img.set(5, 4, at(AZURE, 4))
    img.set(5, 5, at(AZURE, 3.6))
    return img


@item("sextant")
def sextant():
    return sprite([
        "................",
        ".......oo.......",
        "......oSSo......",
        "......oSso......",
        ".....oBoobo.....",
        ".....oBo.obo....",
        "....oBbo.oAbo...",
        "....oBo...obo...",
        "...oBbo...oBbo..",
        "...oBo.ooo.obo..",
        "..oBboobHboobbo.",
        "..oBBBBBbbbbbbo.",
        ".oHBABABABABAbo.",
        ".obbbbbbbbbbbbo.",
        "..oooooooooooo..",
        "................",
    ], legend(o=(BRASS, 0), H=(BRASS, 4), B=(BRASS, 3), b=(BRASS, 2), S=(STEEL, 3.5), s=(STEEL, 2), A=(AZURE, 2)))


@item("captains_log")
def captains_log():
    return sprite([
        "................",
        "..ooooooooooo...",
        ".oAAAAAAAAAAAo..",
        ".oAHAAAAAAAHAoo.",
        ".oAAAAhhhAAAAoPo",
        ".oAAAhAhAhAAAoPo",
        ".oAAAhhhhhAAAoPo",
        ".oAAAhAhAhAAAoPo",
        ".oaaaahhhaaaaoPo",
        ".oRRRRRRRRRRRoPo",
        ".oaaaaaaaaaaaoPo",
        ".oaHaaaaaaaHaoPo",
        ".oaaaaaaaaaaaoPo",
        ".ooooooooooooPPo",
        "..oPPPPPPPPPPPo.",
        "...ooooooooooo..",
    ], legend(o=(AZURE, 0), A=(AZURE, 1.8), a=(AZURE, 1), H=(BRASS, 3), h=(BRASS, 4), R=(ROPE, 3), P=(CANVAS, 4)))


@item("ships_door")
def ships_door_item():
    return sprite([
        "....oooooooo....",
        "....oWWWWWWo....",
        "....oWoHHoWo....",
        "....oWHGgHWo....",
        "....oWHggHWo....",
        "....oWoHHoWo....",
        "....oWWWWWWo....",
        "....owwwwwwo....",
        "....oWddddBo....",
        "....oWdwwdHo....",
        "....oWddddWo....",
        "....oWWWWWWo....",
        "....oWddddWo....",
        "....oWdwwdWo....",
        "....oBBBBBBo....",
        "....oooooooo....",
    ], legend(o=(MAHOGANY, 0), W=(MAHOGANY, 3), w=(MAHOGANY, 2), d=(MAHOGANY, 1), B=(BRASS, 3), H=(BRASS, 4),
              G=(208, 234, 255, 255), g=(132, 198, 255, 255)))


@item("hammock")
def hammock_item():
    return sprite([
        "................",
        "................",
        "................",
        "oo............oo",
        "oRo..........oRo",
        ".oRo........oRo.",
        ".oRRoooooooorRo.",
        "..oCCCCCCCCCCo..",
        "..oCCcCCCCcCCo..",
        "..oAAAAAAAAAAo..",
        "...oCCCCCCCCo...",
        "...occCCCCcco...",
        "....occcccco....",
        ".....oooooo.....",
        "................",
        "................",
    ], legend(o=(ROPE, 0), R=(ROPE, 3.4), r=(ROPE, 2), C=(CANVAS, 4), c=(CANVAS, 2.4), A=(AZURE, 2)))


@item("anchor")
def anchor_item():
    return sprite([
        "......oooo......",
        ".....oSssSo.....",
        ".....oSooso.....",
        ".....oSssso.....",
        "....oooSsooo....",
        "...oSSSSsssso...",
        "....oooSsooo....",
        "......oSso......",
        "......oSso......",
        ".oo...oSso...oo.",
        "oSso..oSso..osso",
        "oSSo..oSso..osso",
        ".oSsooSSssoosso.",
        "..oSSSSsssssso..",
        "...ooooSsoooo...",
        "......oooo......",
    ], legend(o=(IRON, 0), S=(IRON, 4), s=(IRON, 2.6)))


@item("sail")
def sail_item():
    return sprite([
        "................",
        "oooooooooooooooo",
        "oWWwWWWwWWWwWWwo",
        "oooooooooooooooo",
        ".oCCCCCCCCCCCco.",
        ".oCCCCCCCCCCcco.",
        ".oCCCCCCCCCCcco.",
        ".osssssssssssso.",
        ".oCCCCCCCCCCcco.",
        ".oCCCCCCCCCcceo.",
        ".oCCCCCCCCCcceo.",
        ".osssssssssssso.",
        "..oCCCCCCCccco..",
        "..oCCCCCCcccco..",
        "...oooooooooo...",
        "................",
    ], legend(o=(TARRED, 1), W=(MAHOGANY, 3), w=(MAHOGANY, 2), C=(CANVAS, 4), c=(CANVAS, 3), e=(CANVAS, 2),
              s=(CANVAS, 1)))


@item("ships_lantern")
def ships_lantern_item():
    return sprite([
        "................",
        "......oooo......",
        ".....oB..Bo.....",
        ".....oB..Bo.....",
        "....oooooooo....",
        "....oHBBBBbo....",
        "...oooooooooo...",
        "...oBYyYYyYbo...",
        "...oByYWWYybo...",
        "...oBYWWWWYbo...",
        "...oByYWWYybo...",
        "...oBYyYYyybo...",
        "...oooooooooo...",
        "...oHBBBBBBbo...",
        "....oooooooo....",
        "................",
    ], legend(o=(BRASS, 0), H=(BRASS, 4), B=(BRASS, 3), b=(BRASS, 2), Y=(WARM, 2), y=(WARM, 1.4), W=(WARM, 4)))


@item("steel_ships_door")
def steel_ships_door_item():
    return sprite([
        "....oooooooo....",
        "....oWWWWWWo....",
        "....oWoSSoWd....",
        "....oWSGgSWd....",
        "....oWSggSWo....",
        "....oWoSSoWd....",
        "....oWWWWWWo....",
        "....oAAAAAAo....",
        "....oWWssWWo....",
        "....oWsWWsWd....",
        "....oWsWWsWo....",
        "....oWWssWWd....",
        "....oWWWWWWo....",
        "....oSSSSSSo....",
        "....oYBYBYBo....",
        "....oooooooo....",
    ], legend(o=(STEEL, 0), W=(WHITE, 3.2), S=(STEEL, 3), s=(STEEL, 1.6), d=(IRON, 2), A=(AZURE, 2), Y=(YELLOW, 2.6),
              B=(BLACK, 2), G=(208, 234, 255, 255), g=(132, 198, 255, 255)))


@item("boatswains_whistle")
def boatswains_whistle():
    return sprite([
        "................",
        "..........rr....",
        ".........r..r...",
        "........r....r..",
        "........r....r..",
        ".........r..r...",
        "..........oo....",
        ".........oHo....",
        "........oHBo....",
        ".......oHBo.....",
        "......oHBo......",
        "..ooooHBo.......",
        ".oHHBBBboo......",
        ".oBboobBBBo.....",
        ".obo..obbbo.....",
        "..o....ooo......",
    ], legend(o=(BRASS, 0), H=(BRASS, 4), B=(BRASS, 3), b=(BRASS, 1.8), r=(AZURE, 2)))



# --- contact sheet ---------------------------------------------------------------------------------------

FONT = {
    "a": "010101111101101", "b": "110101110101110", "c": "011100100100011", "d": "110101101101110",
    "e": "111100110100111", "f": "111100110100100", "g": "011100101101011", "h": "101101111101101",
    "i": "111010010010111", "j": "001001001101010", "k": "101101110101101", "l": "100100100100111",
    "m": "101111111101101", "n": "110101101101101", "o": "010101101101010", "p": "110101110100100",
    "q": "010101101011001", "r": "110101110101101", "s": "011100010001110", "t": "111010010010010",
    "u": "101101101101111", "v": "101101101101010", "w": "101101111111101", "x": "101101010101101",
    "y": "101101010010010", "z": "111001010100111", "_": "000000000000111", "/": "001001010100100",
    "0": "111101101101111", "1": "010110010010111", "2": "110001010100111", "3": "110001010001110",
    "4": "101101111001001", "5": "111100110001110", "6": "011100110101010", "7": "111001010010010",
    "8": "010101010101010", "9": "010101011001110", " ": "000000000000000",
}


def text(img, x, y, s, colour):
    for ch in s:
        bits = FONT.get(ch, FONT["_"])
        for i, bit in enumerate(bits):
            if bit == "1":
                img.set(x + i % 3, y + i // 3, colour)
        x += 4


def sheet(images):
    """images: [(label, Img)]. Each texture at 8x on a checker, its name beneath."""
    cols, cw, ch = 9, 144, 144
    rows = (len(images) + cols - 1) // cols
    out = Img(cols * cw + 8, rows * ch + 20, (22, 28, 38, 255))
    text(out, 6, 6, "neroships content textures  block and item  8x", (132, 198, 255, 255))
    for n, (label, img) in enumerate(images):
        ox, oy = 8 + (n % cols) * cw, 20 + (n // cols) * ch
        for y in range(128):
            for x in range(128):
                c = img.get(x // 8, y // 8)
                bg = (58, 64, 74) if ((x // 8) + (y // 8)) % 2 else (46, 52, 62)
                a = c[3] / 255.0
                out.px[(oy + y) * out.w + ox + x] = (int(bg[0] + (c[0] - bg[0]) * a), int(bg[1] + (c[1] - bg[1]) * a),
                                                     int(bg[2] + (c[2] - bg[2]) * a), 255)
        text(out, ox, oy + 131, label[:34], (226, 230, 236, 255))
    return out


def finished(name, img):
    """The block texture as it ships: the painter's image after the Neroland block style."""
    from neroland_style import finish     # here, so tools that only read the names need no Pillow
    done = finish(pillow(img), name, "neroships").tobytes()
    out = Img(img.w, img.h)
    out.px = [tuple(done[i:i + 4]) for i in range(0, len(done), 4)]
    return out


def pillow(img):
    from PIL import Image
    out = Image.new("RGBA", (img.w, img.h))
    out.putdata(img.px)
    return out


def write(path, img, raw=None):
    """Writes one file. A block texture passes the painter's image as raw: save_block finishes and marks it."""
    if raw is None:
        path.write_bytes(png.encode(img.w, img.h, img.px))
    else:
        from neroland_style import save_block
        save_block(pillow(raw), str(path), "neroships")


def matches(path, img, block_texture):
    """The file on disk has these pixels and, for a block texture, carries the finished mark."""
    try:
        data = path.read_bytes()
        return png.decode(data) == (img.w, img.h, img.px) and (not block_texture or MARK in data)
    except Exception:                                    # a missing or corrupt file is drift, not a crash
        return False


def expected():
    """({file: the image it must hold}, {block texture file: the painter's image before the finishing step})"""
    out = {}
    raw = {}
    images = []
    for kind, table in (("block", BLOCK), ("item", ITEM)):
        for name in sorted(table):
            img = table[name]()
            if (img.w, img.h) != (16, 16):
                raise SystemExit("%s/%s is not 16x16" % (kind, name))
            path = TEXTURES / kind / (name + ".png")
            if kind == "block":
                raw[path] = img
                img = finished(name, img)
            out[path] = img
            images.append((name if kind == "block" else "item/" + name, img))
    out[SHEET] = sheet(images)
    return out, raw


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--check", action="store_true", help="verify the files on disk; write nothing")
    args = parser.parse_args()
    files, raw = expected()
    owned = {p for p in files if p != SHEET}
    orphans = [p for kind in ("block", "item") for p in sorted((TEXTURES / kind).glob("*.png")) if p not in owned]
    bad = []
    for path, img in files.items():
        ok = matches(path, img, path in raw)
        if not ok and not args.check:
            path.parent.mkdir(parents=True, exist_ok=True)
            write(path, img, raw.get(path))
            ok = matches(path, img, path in raw)
        if not ok:
            bad.append(path)
    rel = lambda p: p.relative_to(REPO).as_posix()
    for p in bad:
        print("DRIFT   " + rel(p))
    for p in orphans:
        print("ORPHAN  " + rel(p))
    print("%d textures (%d block, %d item) and the contact sheet: %s" % (
        len(owned), len(BLOCK), len(ITEM), "FAILED" if bad or orphans else "ok, every file re-read"))
    return 1 if bad or orphans else 0


if __name__ == "__main__":
    sys.exit(main())
