"""Draws the pieces a style lays on its streets. x runs across the road, z from its open end to its
entrance, and y is 0 at the ground. The middle column repeats, so a road can have any width."""


class Road:
    def __init__(self, wide, deep, use="street"):
        self.wide, self.deep, self.use = wide, deep, use
        self.blocks, self.marks = {}, {}
        self.across, self.back = [(wide // 2, wide // 2)], []

    def put(self, x, y, z, block, label=None):
        self.blocks[x, y, z] = "minecraft:" + block
        self.marks.pop((x, y, z), None)
        if label:
            self.marks[x, y, z] = label

    def both(self, x, y, z, block, label=None, other=None):
        """The same on the other side, with another block there if it has a direction."""
        self.put(x, y, z, block, label)
        self.put(self.wide - 1 - x, y, z, other or block, label)

    def ground(self, of):
        """of(x, z) says the block and label for each spot."""
        for x in range(self.wide):
            for z in range(self.deep):
                if spot := of(x, z):
                    self.put(x, 0, z, *spot)

    def cover(self, edge=1):
        """What gathers on it wherever nothing stands: leaves on some spots, moss on the others. Within
        `edge` of a side it gets thicker."""
        for x, y, z in list(self.blocks):
            if y or (x, 1, z) in self.blocks:
                continue
            side = "edge" if min(x, self.wide - 1 - x) < edge else "road"
            if (x * 7 + z * 13 + x * z * 5) % 11 < 6:
                self.put(x, 1, z, "leaf_litter", side + " leaves")
            else:
                self.put(x, 1, z, "moss_carpet", side + " moss")

    def about(self, ints):
        out = {"use": self.use}
        for key, spans in (("across", self.across), ("back", self.back)):
            if spans:
                out[key] = ints(v for s in sorted(spans) for v in s)
        return out
