"""Writes Minecraft's own file format, as far as structures need it."""

import struct


def tag(v, ints=()):
    """A value's kind and bytes. Lists of the class `ints` are saved as one block of numbers."""
    if isinstance(v, bool):
        return 1, struct.pack(">b", v)
    if isinstance(v, int):
        return 3, struct.pack(">i", v)
    if isinstance(v, float):
        return 6, struct.pack(">d", v)
    if isinstance(v, str):
        text = v.encode()
        return 8, struct.pack(">H", len(text)) + text
    if isinstance(v, ints):
        return 11, struct.pack(">i", len(v)) + b"".join(struct.pack(">i", i) for i in v)
    if isinstance(v, list):
        all_ = [tag(i, ints) for i in v]
        kind = all_[0][0] if all_ else 0
        return 9, struct.pack(">bi", kind, len(all_)) + b"".join(b for _, b in all_)
    out = b""
    for k, w in v.items():
        kind, b = tag(w, ints)
        name = k.encode()
        out += struct.pack(">bH", kind, len(name)) + name + b
    return 10, out + b"\0"


def state(s):
    """A block written as name[property=value,...]."""
    name, _, rest = s.partition("[")
    out = {"id": name}
    if rest:
        out["properties"] = dict(p.split("=") for p in rest[:-1].split(","))
    return out
