"""Writes the game's binary NBT format, as much of it as structure templates need.

A dict is a compound, a list a list of one kind of thing, a str a string, an int an int and a float a double.
"""
import gzip
import struct

END, INT, DOUBLE, STRING, LIST, COMPOUND = 0, 3, 6, 8, 9, 10


def kind(value):
    for number, known in ((INT, int), (DOUBLE, float), (STRING, str), (LIST, list), (COMPOUND, dict)):
        if isinstance(value, known) and not isinstance(value, bool):
            return number
    raise TypeError("no NBT for %r" % (value,))


def text(value):
    # The game writes other characters in a way of its own.
    if not value.isascii():
        raise ValueError("only ASCII: %r" % value)
    return struct.pack(">H", len(value)) + value.encode("ascii")


def payload(value):
    found = kind(value)
    if found == INT:
        return struct.pack(">i", value)
    if found == DOUBLE:
        return struct.pack(">d", value)
    if found == STRING:
        return text(value)
    if found == LIST:
        kinds = {kind(each) for each in value} or {END}
        if len(kinds) > 1:
            raise TypeError("a list of several kinds")
        return struct.pack(">bi", kinds.pop(), len(value)) + b"".join(payload(each) for each in value)
    return b"".join(struct.pack(">b", kind(each)) + text(name) + payload(each) for name, each in value.items()) + struct.pack(">b", END)


def file(value):
    """A whole file. Without a time in it, so that it is the same every time."""
    return gzip.compress(struct.pack(">b", COMPOUND) + text("") + payload(value), mtime=0)
