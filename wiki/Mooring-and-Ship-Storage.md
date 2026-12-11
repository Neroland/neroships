# Mooring and Ship Storage

## Ship storage

A launched hull's blocks are kept, unchanged, in a plot in a reserved region far out in the same dimension: by
default from X 20,000,000 and Z 20,000,000, with the hull's lowest layer at Y 200 (see the configuration on the
[home page](Home.md)). Each plot is ten chunks square (160 blocks) with one chunk of gap between plots, holds a hull up
to 128 blocks across and 96 tall, and sits on a grid of 64 plots per row; these rows begin 4,096 chunks south of the
storage origin. Every chunk a ship's hull fills is held loaded while it is afloat, so its blocks keep their state; the
plot is released when the ship moors. A ship launched by an earlier version keeps its smaller plot (three chunks
square, the middle chunk held loaded) until it moors.

The plot area is cleared before a hull is moved in. Keep the storage region away from anything you build: it is
meant to be empty, far from any base.

## Mooring

Mooring puts the hull back into the world at the ship's current position, snapped to the block grid and turned to
the nearest of the four headings; each block turns with it (a chest facing north on a ship turned a quarter turn
clockwise faces east). A ship is moored where it has [sailed](Sailing.md) to, or where `/neroships debug pose` put
it; mooring is started with `/neroships moor` (see [Commands](Commands.md)). Mooring snaps the helm to the block it
is over, so a ship stopped against a wall moors against it.

Mooring is refused, and nothing moves, when any cell the hull would fill is not empty (water is fine), is outside
the world's build height, is not loaded, or is inside the ship's own storage. The message names the cell, and for a
block in the way, the block.

## If the server stops part way

Every launch and mooring is written down before the first block moves, and its progress is saved after the blocks
are copied and again after the old copy is removed. A large hull is copied and removed a slice at a time over several ticks; the progress is saved the same way. If
the server stops in between, the next start resolves it:
a transfer that had not yet removed the old copy is undone, and one that had is finished. Either way exactly one
copy of the ship is left, with all its blocks and items.
