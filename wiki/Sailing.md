# Sailing

A launched ship sails as its own blocks: the hull stays in [ship storage](Mooring-and-Ship-Storage.md), and players
near the ship see those blocks where the ship is, turned to its heading. In this version sailing is an operator
tool and the ship carries nobody: a player on the deck stays behind.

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

## Who sees a ship

A player in the ship's dimension within their view distance of it is sent the ship's blocks and its position and
heading, and sees it move smoothly. A player further away, or in another dimension, is sent nothing about it. The
ship is lit by its own light (a lamp on deck lights the deck), and its colours follow the biome under it.

Who pilots a ship is kept in memory only while they pilot it; nothing about a player is saved.
