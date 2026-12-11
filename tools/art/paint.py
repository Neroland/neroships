"""16x16 painters: a tiny image type, deterministic noise and the shared material painters.

Everything is a pure function of its arguments, so a rerun paints the same pixels. Light comes from the top
left: highlights sit on top and left edges, shadows on bottom and right edges.
"""

import math

CLEAR = (0, 0, 0, 0)


def noise(x, y, seed=0):
    """Deterministic hash noise in 0..1."""
    n = (x * 374761393 + y * 668265263 + seed * 2246822519 + 0x9E3779B9) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    n ^= n >> 16
    return n / 4294967295.0


def at(ramp, t):
    """Colour at position t (0..4) along a five-step ramp, interpolated and clamped."""
    t = max(0.0, min(4.0, t))
    i = min(3, int(t))
    f = t - i
    a, b = ramp[i], ramp[i + 1]
    return (int(round(a[0] + (b[0] - a[0]) * f)), int(round(a[1] + (b[1] - a[1]) * f)),
            int(round(a[2] + (b[2] - a[2]) * f)), 255)


class Img:
    def __init__(self, w=16, h=16, fill=CLEAR):
        self.w, self.h = w, h
        self.px = [fill] * (w * h)

    def get(self, x, y):
        return self.px[y * self.w + x]

    def set(self, x, y, c):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.px[y * self.w + x] = c if len(c) == 4 else (c[0], c[1], c[2], 255)

    def rect(self, x1, y1, x2, y2, c):
        """Fills x1..x2, y1..y2 inclusive."""
        for y in range(y1, y2 + 1):
            for x in range(x1, x2 + 1):
                self.set(x, y, c)

    def each(self, fn):
        """fn(x, y) -> colour or None (leave)."""
        for y in range(self.h):
            for x in range(self.w):
                c = fn(x, y)
                if c is not None:
                    self.set(x, y, c)
        return self

    def copy(self):
        out = Img(self.w, self.h)
        out.px = list(self.px)
        return out

    def blit(self, other, ox, oy):
        for y in range(other.h):
            for x in range(other.w):
                c = other.get(x, y)
                if c[3]:
                    self.set(ox + x, oy + y, c)

    def scaled(self, k):
        out = Img(self.w * k, self.h * k)
        for y in range(out.h):
            for x in range(out.w):
                out.px[y * out.w + x] = self.px[(y // k) * self.w + (x // k)]
        return out


def shade(c, f):
    return (max(0, min(255, int(round(c[0] * f)))), max(0, min(255, int(round(c[1] * f)))),
            max(0, min(255, int(round(c[2] * f)))), c[3] if len(c) == 4 else 255)


def blend(c, over, t):
    return (int(round(c[0] + (over[0] - c[0]) * t)), int(round(c[1] + (over[1] - c[1]) * t)),
            int(round(c[2] + (over[2] - c[2]) * t)), 255)


def sprite(rows, legend):
    """Pixel art from text: one character per pixel, '.' is clear, anything else is looked up in legend."""
    img = Img(len(rows[0]), len(rows))
    for y, row in enumerate(rows):
        if len(row) != img.w:
            raise ValueError("ragged sprite row %d: %r" % (y, row))
        for x, ch in enumerate(row):
            if ch != ".":
                img.set(x, y, legend[ch])
    return img


# --- materials -------------------------------------------------------------------------------------------

def planks(ramp, seed, band=4, offsets=(6, 14, 2, 10), seam=None):
    """Deck planking: horizontal planks with staggered butt joints, grain, seams and nail heads."""
    def fn(x, y):
        b, row = y // band, y % band
        joint = offsets[b % len(offsets)]
        pid = b * 2 + (1 if x >= joint else 0)
        t = 2.1 + (noise(pid, 7, seed) - 0.5) * 1.0
        t += (noise(x // 3 + pid * 5, y, seed + 1) - 0.5) * 0.7 + (noise(x, y, seed + 2) - 0.5) * 0.35
        if row == 0:
            t += 0.55
        if row == band - 1:
            return seam if seam else at(ramp, 0.25 + noise(x, y, seed + 3) * 0.4)
        if x == joint:
            t = 0.5
        elif x == (joint + 1) % 16:
            t += 0.4
        if row == 1 and x in ((joint + 2) % 16, (joint - 2) % 16):
            t = 0.2
        return at(ramp, t)
    return Img().each(fn)


def grain(ramp, seed, vertical=False, level=2.2):
    """Smooth fitted wood with long grain streaks; tiles in both directions."""
    def fn(x, y):
        a, b = (y, x) if vertical else (x, y)
        t = level + (noise(a // 4, b, seed) - 0.5) * 1.1 + (noise(a, b, seed + 1) - 0.5) * 0.4
        if noise(a // 6, b, seed + 2) > 0.9:
            t -= 0.8
        return at(ramp, t)
    return Img().each(fn)


def metal(ramp, seed, level=2.3, streak=0.5):
    """Brushed metal or paint, borderless so any element slice of it looks right."""
    def fn(x, y):
        t = level + (noise(x // 5, y, seed) - 0.5) * streak + (noise(x, y, seed + 1) - 0.5) * 0.35
        t += (7.5 - y) / 16.0 * 0.4
        return at(ramp, t)
    return Img().each(fn)


def rivet(img, x, y, ramp):
    img.set(x, y, at(ramp, 4))
    img.set(x + 1, y + 1, at(ramp, 0.6))
    img.set(x + 1, y, at(ramp, 1.6))
    img.set(x, y + 1, at(ramp, 1.6))


def plating(ramp, seed, chips=None):
    """Hull plating: two strakes of bevelled plate with offset butt joints and rivets."""
    img = metal(ramp, seed, level=2.2, streak=0.4)
    joints = (11, 4)
    for s in range(2):
        top = s * 8
        jx = joints[s]
        for x in range(16):
            img.set(x, top, at(ramp, 3.5 + noise(x, top, seed) * 0.4))
            img.set(x, top + 7, at(ramp, 0.7 + noise(x, top + 7, seed) * 0.4))
        for y in range(top + 1, top + 7):
            img.set(jx, y, at(ramp, 0.7))
            img.set((jx + 1) % 16, y, at(ramp, 3.5))
        for rx in ((jx + 3) % 16, (jx - 3) % 16, (jx + 8) % 16):
            img.set(rx, top + 2, at(ramp, 3.9))
            img.set(rx, top + 3, at(ramp, 1.2))
    if chips:
        for y in range(16):
            for x in range(16):
                if noise(x, y, seed + 9) > 0.975:
                    img.set(x, y, at(chips, 1.5 + noise(x, y, seed + 10)))
    return img


def rope(ramp, seed):
    """Laid rope: diagonal strands. Tiles, so a thin element of any direction reads as rope."""
    tones = (1.1, 2.3, 3.5, 2.4)
    return Img().each(lambda x, y: at(ramp, tones[(x + y) % 4] + (noise(x, y, seed) - 0.5) * 0.5))


def canvas(ramp, seed):
    """Sailcloth: an over-under weave, soft vertical folds and one stitched seam."""
    folds = (0.1, 0.25, 0.3, 0.2, 0.0, -0.25, -0.4, -0.3, -0.1, 0.1, 0.3, 0.25, 0.05, -0.2, -0.35, -0.15)
    def fn(x, y):
        t = 2.9 + ((x + y) % 2) * 0.22 + (noise(x, y, seed) - 0.5) * 0.35 + folds[x]
        if y == 8:
            t = 1.3 if x % 3 else 2.2
        elif y == 9:
            t += 0.35
        return at(ramp, t)
    return Img().each(fn)


def glow(ramp, seed):
    """A lamp face: bright core falling off to the edge."""
    def fn(x, y):
        d = math.hypot(x - 7.5, y - 7.5) / 8.0
        return at(ramp, 4.2 - d * 2.4 + (noise(x, y, seed) - 0.5) * 0.3)
    return Img().each(fn)


def ring_shade(dx, dy):
    """Light term for a raised round rim lit from the top left: about -1 (shadow) to +1 (highlight)."""
    d = math.hypot(dx, dy) or 1.0
    return -(dx + dy) / (d * 1.414)
