"""Write small valid PNGs for the self-tests."""
import struct
import zlib


def png_bytes(width=64, height=36, blank=False):
    rows = b""
    for y in range(height):
        row = bytearray([0])
        for x in range(width):
            v = 40 if blank else (x * 7 + y * 3) % 256
            row += bytes((v, 255 - v if not blank else 40, 40, 255))
        rows += bytes(row)

    def chunk(kind, body):
        return struct.pack(">I", len(body)) + kind + body + struct.pack(">I", zlib.crc32(kind + body) & 0xFFFFFFFF)
    return (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
            + chunk(b"IDAT", zlib.compress(rows)) + chunk(b"IEND", b""))
