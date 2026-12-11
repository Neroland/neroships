"""Minimal PNG codec (8-bit RGBA, non-interlaced), standard library only.

``encode`` writes RGBA; ``decode`` reads back any 8-bit RGB/RGBA/grey/palette non-interlaced PNG to RGBA, which is
enough to verify what this kit writes. Drift checks compare decoded pixels, never bytes, so a different zlib
build does not count as drift.
"""

import struct
import zlib

SIGNATURE = b"\x89PNG\r\n\x1a\n"


def _chunk(kind, data):
    return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data) & 0xFFFFFFFF)


def encode(width, height, pixels):
    """pixels: row-major list of (r, g, b, a) tuples, len == width * height."""
    if len(pixels) != width * height:
        raise ValueError("pixel count does not match the size")
    raw = bytearray()
    for y in range(height):
        raw.append(0)
        for x in range(width):
            raw.extend(pixels[y * width + x])
    return (SIGNATURE
            + _chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
            + _chunk(b"IDAT", zlib.compress(bytes(raw), 9))
            + _chunk(b"IEND", b""))


def _paeth(a, b, c):
    p = a + b - c
    pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
    if pa <= pb and pa <= pc:
        return a
    return b if pb <= pc else c


def decode(data):
    """Returns (width, height, pixels). Raises ValueError on anything malformed (bad CRC included)."""
    if data[:8] != SIGNATURE:
        raise ValueError("not a PNG")
    pos, idat, header, palette, trns = 8, bytearray(), None, None, None
    while pos < len(data):
        length, kind = struct.unpack(">I4s", data[pos:pos + 8])
        body = data[pos + 8:pos + 8 + length]
        (crc,) = struct.unpack(">I", data[pos + 8 + length:pos + 12 + length])
        if zlib.crc32(kind + body) & 0xFFFFFFFF != crc:
            raise ValueError("bad CRC in " + kind.decode("ascii", "replace"))
        if kind == b"IHDR":
            header = struct.unpack(">IIBBBBB", body)
        elif kind == b"PLTE":
            palette = body
        elif kind == b"tRNS":
            trns = body
        elif kind == b"IDAT":
            idat.extend(body)
        elif kind == b"IEND":
            break
        pos += 12 + length
    if header is None:
        raise ValueError("no IHDR")
    width, height, depth, colour, _, _, interlace = header
    if depth != 8 or interlace != 0 or colour not in (0, 2, 3, 4, 6):
        raise ValueError("unsupported PNG variant")
    channels = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[colour]
    stride = width * channels
    raw = zlib.decompress(bytes(idat))
    if len(raw) != height * (stride + 1):
        raise ValueError("pixel data has the wrong length")
    pixels, prev = [], bytearray(stride)
    for y in range(height):
        kind = raw[y * (stride + 1)]
        line = bytearray(raw[y * (stride + 1) + 1:(y + 1) * (stride + 1)])
        for i in range(stride):
            a = line[i - channels] if i >= channels else 0
            b = prev[i]
            c = prev[i - channels] if i >= channels else 0
            if kind == 1:
                line[i] = (line[i] + a) & 255
            elif kind == 2:
                line[i] = (line[i] + b) & 255
            elif kind == 3:
                line[i] = (line[i] + ((a + b) >> 1)) & 255
            elif kind == 4:
                line[i] = (line[i] + _paeth(a, b, c)) & 255
            elif kind != 0:
                raise ValueError("bad filter")
        for x in range(width):
            p = line[x * channels:(x + 1) * channels]
            if colour == 6:
                pixels.append(tuple(p))
            elif colour == 2:
                pixels.append((p[0], p[1], p[2], 255))
            elif colour == 0:
                pixels.append((p[0], p[0], p[0], 255))
            elif colour == 4:
                pixels.append((p[0], p[0], p[0], p[1]))
            else:
                i = p[0]
                alpha = trns[i] if trns and i < len(trns) else 255
                pixels.append((palette[i * 3], palette[i * 3 + 1], palette[i * 3 + 2], alpha))
        prev = line
    return width, height, pixels
