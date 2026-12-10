# Sailing

A launched ship sails as its own blocks: the hull stays in [ship storage](Mooring-and-Ship-Storage.md), and players
near the ship see those blocks where the ship is, turned to its heading. In this version sailing is an operator
tool; anyone and anything standing on the deck is carried along.

## Piloting

Run `/neroships pilot` (or `/neroships pilot <ship>`) in the ship's dimension, then steer with your movement keys:

| Key | What it does |
|-----|--------------|
| Forward | Ahead. The ship speeds up gently, reaching top speed in two seconds. |
| Back | Astern, at up to half speed. Held while moving ahead, it brakes first. |
| Left / Right | Turn anticlockwise / clockwise about the helm. |
| Jump | Stop: brakes to a halt in half a second. |

With no key held the ship coasts to a stop over four seconds. Your own character still walks with the same keys;
piloting does not hold you in place. Run `/neroships pilot release` to let go. Logging out, dying, changing
dimension and mooring the ship let go too. A ship has one pilot at a time.

The ship's top speed, its turn rate and the water it needs are server settings: `shipTopSpeed`, `shipTurnRate` and
`minWaterDepth` (see the configuration on the [home page](Home.md)).

## What stops a ship

Every tick the server tests where the ship would be next. Each hull block, turned to the ship's heading, must not
overlap a block in the world (water and lava do not count, and a block only touching the hull is fine), and under
every block of the hull's lowest layer there must be at least `minWaterDepth` blocks of water. A move that fails is
not made. The ship then tries the move without the turn, the turn without the move, and the move along each
direction alone, so a ship meeting a wall at an angle slides along it, and one turning beside a quay keeps moving.

A ship never sails into an area that is not loaded: the move is refused, and no chunk is ever loaded for it. A ship
launched on dry land stays put unless `minWaterDepth` is `0`.

A sailing ship's position is saved when it stops and every five seconds while it moves, and before it moors or the
server stops. `/neroships moor` moors the ship where it has sailed to.

## On board

A ship's blocks are solid wherever the ship is: players, mobs, armour stands and dropped items stand, walk, jump and
land on its deck, climb its steps, slabs and stairs as they would on land, and take fall damage only as far as they
fell onto it. Sneaking stops you at the deck's edge.

Whatever stands on the deck, or is in the air no more than 3 blocks above it (in the middle of a jump, say), moves
and turns with the ship about its helm, so it keeps its place on board. Standing on a roof or bridge above the
deck does not carry you; standing on the ship's own roof does. Entities never stop a ship: it sails through them.

At a heading between the four quarter turns, each block collides as the box that encloses it, up to about a fifth
of a block wider at each side than the block you see. The height of the deck is always exact.

When the ship moors, mobs, armour stands and items on board are set down at the same place on the moored deck.

The ship's blocks work while it is afloat: open its chests, pull its levers, break and place blocks. See
[Using a Ship](Using-a-Ship.md).

## Who sees a ship

A player in the ship's dimension within their view distance of it is sent the ship's blocks and its position and
heading, and sees it move smoothly. A player further away, or in another dimension, is sent nothing about it. The
ship is lit by its own light (a lamp on deck lights the deck), and its colours follow the biome under it.

Who pilots a ship, and who is on board, is kept in memory only while it lasts; nothing about a player is saved.
