# Weight and Draft

Every ship afloat has a weight, worked out from its blocks and its cargo. The weight decides how deep the ship
floats (its **draft**), how quickly it gathers way and turns, and how much it rises and falls on the water. Ships
never pitch or roll: they only turn about the helm and move up and down.

## What a ship weighs

Each block aboard counts as one of six weights, in tonnes:

| Class | Tonnes | Blocks |
|-------|--------|--------|
| Light | 0.15 | Wool, carpets, leaves, hay, wooden slabs, fences, gates, trapdoors, buttons and pressure plates, ladders, scaffolding, torches, lanterns, candles, banners; every NeroShips block of wood, canvas or rope (deck planking, caulked planks, wooden masts, spars, sails, the Ship Helm, wooden railings and portholes, crates, seats, figureheads) |
| Wood | 0.5 | Planks, logs, wooden stairs and doors, beds, chests, barrels, crafting tables, bookshelves, lecterns, glass and glass panes |
| Heavy | 2 | Stone, cobblestone, smooth stone, stone bricks, bricks, deepslate, terracotta, furnaces, smokers, blast furnaces, cauldrons, iron bars, doors, trapdoors and chains; every NeroShips block of brass or steel (hull plating, the Brass and Steel Helms, steel masts, brass and steel railings and portholes, ship's lanterns, instruments, the funnel) |
| Very heavy | 6 | Iron, raw iron, gold, copper, diamond and netherite blocks, anvils, obsidian, crying obsidian, lodestones |
| Anything else | 0.4 | Every block not in a class above (stone stairs and slabs among them) |

The classes are block tags, so a data pack can move a block from one to another: `neroships:mass/light`,
`neroships:mass/medium`, `neroships:mass/heavy` and `neroships:mass/very_heavy`.

Cargo adds 0.02 tonnes for every filled slot of a container aboard (a chest, barrel, furnace, and so on), however
full the stack is. The server setting `massMultiplier` (default 1) scales every ship's weight.

The weight is worked out from the ship's blocks when it is first needed, and again within a second of a block or a
container aboard changing. It is never worked out every tick.

## How deep a ship floats

A block of water weighs one tonne. Each column of the hull (each place its blocks stand on, seen from above) is
treated as watertight from its lowest block upwards, so a hull with a hold floats on the air inside it as a real ship
does, and the hold stays dry. The ship settles until the water it pushes aside weighs as much as the ship: a wide,
flat hull floats shallow, a narrow keel sits deeper, and loading the hold lowers the ship.

- The shallowest draft is a quarter of a block: even a raft of wool sits a little in the water.
- A ship always keeps half a block of its height above the water. A ship heavier than its hull can carry at that
  depth is **overloaded**: it floats at the limit and sails at half its usual speed. Weight alone never sinks a ship;
  water coming in through a breach does (see [Flooding and Sinking](Flooding-and-Sinking.md)). The helm screen and
  the pilot panel warn about it.

When the weight changes, the ship eases to its new draft at a fiftieth of a block a tick, so it settles over a second
or two rather than jumping.

A ship finds the water's surface when it is launched (or, for a ship launched before 0.1.0-alpha.2, the first time it
sails) and floats with its waterline at that surface. A ship launched on dry land has no waterline and keeps its
height.

## How a ship handles

Ships up to 40 tonnes handle at the full rates set by `shipTopSpeed` and `shipTurnRate`. A heavier ship is slower
in everything, by its weight against 40 tonnes:

| | Share of the full rate | A 300-tonne ship | A 3,500-tonne ship |
|---|---|---|---|
| Top speed | the fourth root, never below 35% | 60% | 35% |
| Gathering and losing way | the square root, never below 10% | 37% | 11% |
| Turning | the cube root, never below 25% | 51% | 25% |

An overloaded ship's top speed is halved again. A heavy ship needs room to stop: plan your mooring.

## Water under the keel

A ship needs water under every block of its lowest layer: from its waterline down to its draft plus `keelClearance`
blocks (default 1), and never less than `minWaterDepth`. With `minWaterDepth` set to `0` a ship needs no water at
all. A deep ship that runs into shallows stops, and the pilot is told the water is too shallow.

## The bob

Ships afloat rise and fall gently on the water. A light ship bobs about an eighth of a block every three seconds; a
heavy one half as much, more slowly. Each ship keeps its own rhythm, so a harbour of ships does not move in step.
Players and everything else on deck rise and fall with it. The server setting `shipBobbing` (0 to 1, default 1)
scales the bob; 0 holds every ship still. The bob is worked out the same way by the server and by every player's
game, so it costs no network traffic.

## Wake

A ship moving faster than about one and a half blocks a second throws up spray at its bow and stern. Players who set
*Particles* to *Decreased* see less of it, and *Minimal* none.
