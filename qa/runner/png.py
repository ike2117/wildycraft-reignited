"""Minimal PNG validation: structure, CRCs, dimensions and a not-blank check."""
from __future__ import annotations

import struct
import zlib

SIGNATURE = b"\x89PNG\r\n\x1a\n"
_CHANNELS = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}
MIN_COLORS = 4        # a real frame has far more distinct colours
MIN_LUMA_RANGE = 8    # ... and visible contrast


def check_png(path):
    """Return (width, height, problem). problem is None for a usable screenshot."""
    try:
        data = path.read_bytes()
    except OSError as e:
        return 0, 0, "unreadable: %s" % e
    if not data:
        return 0, 0, "empty file"
    if not data.startswith(SIGNATURE):
        return 0, 0, "not a PNG file"
    pos, ihdr, idat, ended = 8, None, [], False
    while pos + 8 <= len(data):
        length, ctype = struct.unpack(">I4s", data[pos:pos + 8])
        body = data[pos + 8:pos + 8 + length]
        crc = data[pos + 8 + length:pos + 12 + length]
        if len(body) != length or len(crc) != 4:
            return 0, 0, "truncated PNG (capture incomplete?)"
        if zlib.crc32(ctype + body) & 0xFFFFFFFF != struct.unpack(">I", crc)[0]:
            return 0, 0, "corrupt PNG chunk %s" % ctype.decode("latin-1")
        if ctype == b"IHDR":
            ihdr = struct.unpack(">IIBBBBB", body)
        elif ctype == b"IDAT":
            idat.append(body)
        elif ctype == b"IEND":
            ended = True
            break
        pos += 12 + length
    if ihdr is None or not idat or not ended:
        return 0, 0, "truncated PNG (capture incomplete?)"
    width, height, depth, color, _, _, interlace = ihdr
    if width == 0 or height == 0:
        return width, height, "zero-sized image"
    if color not in _CHANNELS or depth not in (8, 16) or interlace != 0:
        return width, height, "unsupported PNG format (type %d, depth %d, interlace %d)" % (
            color, depth, interlace)
    try:
        raw = zlib.decompress(b"".join(idat))
    except zlib.error as e:
        return width, height, "corrupt image data: %s" % e
    problem = _blank_problem(raw, width, height, _CHANNELS[color], depth // 8, color)
    return width, height, problem


def _blank_problem(raw, width, height, channels, bytes_per_sample, color):
    bpp = channels * bytes_per_sample
    stride = width * bpp
    if len(raw) < (stride + 1) * height:
        return "truncated image data"
    prev = bytearray(stride)
    colors, lo, hi = set(), 255, 0
    for y in range(height):
        start = y * (stride + 1)
        ftype = raw[start]
        line = bytearray(raw[start + 1:start + 1 + stride])
        if not _unfilter(ftype, line, prev, bpp):
            return "corrupt image data (filter %d)" % ftype
        for x in range(0, stride, bpp):
            px = bytes(line[x:x + bpp:bytes_per_sample])  # high byte of each sample
            colors.add(px[:3] if color in (2, 6) else px[:1])
            luma = px[0] if color in (0, 3, 4) else (px[0] * 3 + px[1] * 6 + px[2]) // 10
            lo, hi = min(lo, luma), max(hi, luma)
        if len(colors) >= MIN_COLORS and hi - lo >= MIN_LUMA_RANGE:
            return None
        prev = line
    return "image looks blank (%d colour(s), brightness %d-%d)" % (len(colors), lo, hi)


def _unfilter(ftype, line, prev, bpp):
    n = len(line)
    if ftype == 0:
        return True
    if ftype == 1:
        for i in range(bpp, n):
            line[i] = (line[i] + line[i - bpp]) & 0xFF
    elif ftype == 2:
        for i in range(n):
            line[i] = (line[i] + prev[i]) & 0xFF
    elif ftype == 3:
        for i in range(n):
            left = line[i - bpp] if i >= bpp else 0
            line[i] = (line[i] + ((left + prev[i]) >> 1)) & 0xFF
    elif ftype == 4:
        for i in range(n):
            a = line[i - bpp] if i >= bpp else 0
            b, c = prev[i], (prev[i - bpp] if i >= bpp else 0)
            p = a + b - c
            pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
            pred = a if pa <= pb and pa <= pc else (b if pb <= pc else c)
            line[i] = (line[i] + pred) & 0xFF
    else:
        return False
    return True
