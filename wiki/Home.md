# NeroShips

NeroShips is the ship mod of the Neroland mod family: build a ship out of ordinary blocks and sail it as those same
live blocks.

**Current version: 0.1.0-alpha.2.** A hull can be launched into ship storage with the Ship Helm, sailed on water
from its helm with a six-step engine telegraph, anchored, and moored back into the world, turned to any of the four
headings, with every block and every item kept. Each ship has an owner, captains and crew. Players, mobs and items
stand on a ship's deck and are carried with it, and the blocks aboard can be used, broken and placed as on land. A
ship may be up to 64 blocks across and 48 tall, with several decks; its weight sets how deep it floats and how it
handles, and it rises and falls gently on the water.

## Pages

- [Ship Helm](Ship-Helm.md): launching a hull, taking the wheel, the helm screen, and the limits.
- [Mooring and Ship Storage](Mooring-and-Ship-Storage.md): where a launched ship's blocks go, how mooring works and
  what happens if a server stops part way.
- [Sailing](Sailing.md): the wheel, the engine telegraph, the anchor, the pilot panel, what stops a ship and who
  sees it.
- [Weight and Draft](Weight-and-Draft.md): what a ship weighs, how deep it floats, overloading, how weight
  changes its handling, and the bob.
- [Crew and Roles](Crew-and-Roles.md): owners, captains, crew and visitors, and what each may do.
- [Using a Ship](Using-a-Ship.md): opening, breaking and placing blocks aboard, and the limits.
- [Commands](Commands.md): the privacy export and the operator commands.
- [Gallery](Gallery.md): the creative showcase harbour and its screenshot command.

## Requirements

- Minecraft 26.4
- Fabric (with Fabric API), NeoForge or Forge
- Neroland Core 1.32.0 or newer

## Configuration

`config/neroships.properties`:

| Key | Default | What it does |
|-----|---------|--------------|
| `telemetryEnabled` | `true` | Anonymous NeroShips-only crash reports. Set `false` to opt out (takes effect on restart). |
| `plotOriginX` | `20000000` | Block X where ship storage starts. Server setting. Changing it affects new launches only. |
| `plotOriginZ` | `20000000` | Block Z where ship storage starts. Server setting. Changing it affects new launches only. |
| `plotBaseY` | `200` | Lowest Y of a stored hull. Server setting. A stored hull uses the blocks from one below this to its own height above it (at most 96), so it must fit the dimension's build height. |
| `shipTopSpeed` | `0.15` | A ship's top speed ahead, in blocks per tick (astern is half of it). Server setting. |
| `shipTurnRate` | `1.5` | A ship's fastest turn, in degrees per tick. Server setting. |
| `minWaterDepth` | `1` | Fewest blocks of water a ship needs under every block of its lowest layer, whatever its draft. `0` lets a ship sail over land. Server setting. |
| `keelClearance` | `1.0` | Blocks of water a ship keeps under its keel beyond its draft. Server setting. |
| `maxShipSpan` | `64` | Widest hull, in blocks, east to west and north to south (at most 128). Server setting. |
| `maxShipHeight` | `48` | Tallest hull, in blocks (at most 96). Server setting. |
| `maxShipBlocks` | `16384` | Most blocks in a hull (at most 65,536). Server setting. |
| `transferBlocksPerTick` | `2048` | Blocks moved per tick while a ship launches or moors. Server setting. |
| `massMultiplier` | `1.0` | Scales every ship's weight (0.1 to 10). Server setting. |
| `shipBobbing` | `1.0` | Scales how much ships rise and fall on the water; `0` holds them still. Server setting. |

## Privacy

A ship afloat records its owner, captains and crew as game account ids (never names), and the name its owner gave
it; all of it goes when the ship is moored. `/neroships privacy export` shows you what is kept about you, and
Neroland Core's data erasure takes you off every ship. Who is at the wheel is kept in memory only, for as long as
they have it. A ship's position is never logged. See `PRIVACY.md` in the repository for the full notice.
