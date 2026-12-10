# NeroShips

NeroShips is the ship mod of the Neroland mod family: build a ship out of ordinary blocks and sail it as those same
live blocks.

**Current version: 0.1.0-alpha.1.** A hull can be launched into ship storage with the Ship Helm, sailed on water
by an operator, and moored back into the world, turned to any of the four headings, with every block and every item
kept. Players, mobs and items stand on a ship's deck and are carried with it, and the blocks aboard can be used,
broken and placed as on land.

## Pages

- [Ship Helm](Ship-Helm.md): launching a hull, what counts as the hull, and the limits.
- [Mooring and Ship Storage](Mooring-and-Ship-Storage.md): where a launched ship's blocks go, how mooring works and
  what happens if a server stops part way.
- [Sailing](Sailing.md): piloting a ship, how it moves, what stops it and who sees it.
- [Using a Ship](Using-a-Ship.md): opening, breaking and placing blocks aboard, and the limits.
- [Commands](Commands.md): the operator commands.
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
| `plotBaseY` | `200` | Lowest Y of a stored hull. Server setting. Each plot uses the 18 blocks from one below this, so it must fit the dimension's build height. |
| `shipTopSpeed` | `0.15` | A ship's top speed ahead, in blocks per tick (astern is half of it). Server setting. |
| `shipTurnRate` | `1.5` | A ship's fastest turn, in degrees per tick. Server setting. |
| `minWaterDepth` | `1` | Blocks of water a ship needs under every block of its lowest layer. `0` lets a ship sail over land. Server setting. |

## Privacy

Version 0.1.0-alpha.1 stores no player data at all. Ship storage records a ship's number, its blocks' place in
storage and where it is; nothing in it names or identifies a player. Who pilots a ship is kept in memory only, for
as long as they pilot it. When ships arrive in full, a ship's
position is shown only to its owner and crew.
