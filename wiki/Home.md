# NeroShips

NeroShips is the ship mod of the Neroland mod family: build a ship out of ordinary blocks and sail it as those same
live blocks.

**Current version: 0.1.0-alpha.1.** This is the first step: a hull can be launched into ship storage with the
Ship Helm and moored back into the world, turned to any of the four headings, with every block and every item kept.
Ships do not move, show or carry anyone yet.

## Pages

- [Ship Helm](Ship-Helm.md): launching a hull, what counts as the hull, and the limits.
- [Mooring and Ship Storage](Mooring-and-Ship-Storage.md): where a launched ship's blocks go, how mooring works and
  what happens if a server stops part way.
- [Commands](Commands.md): the operator commands, including the gallery workboat.

## Requirements

- Minecraft 26.4
- Fabric (with Fabric API), NeoForge or Forge
- Neroland Core 1.32.0 or newer

## Configuration

`config/neroships.properties`:

| Key | Default | What it does |
|-----|---------|--------------|
| `telemetryEnabled` | `true` | Anonymous NeroShips-only crash reports. Set `false` to opt out (takes effect on restart). This build sends nothing. |
| `plotOriginX` | `20000000` | Block X where ship storage starts. Server setting. Changing it affects new launches only. |
| `plotOriginZ` | `20000000` | Block Z where ship storage starts. Server setting. Changing it affects new launches only. |
| `plotBaseY` | `200` | Lowest Y of a stored hull. Server setting. Each plot uses the 18 blocks from one below this, so it must fit the dimension's build height. |

## Privacy

Version 0.1.0-alpha.1 stores no player data at all. Ship storage records a ship's number, its blocks' place in
storage and where it will moor; nothing in it names or identifies a player. When ships arrive in full, a ship's
position is shown only to its owner and crew.
