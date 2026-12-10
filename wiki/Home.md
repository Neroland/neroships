# NeroShips

NeroShips is the ship mod of the Neroland mod family: build a ship out of ordinary blocks and sail it as those same
live blocks.

**Current version: 0.0.1-alpha.1.** This is an early scaffold: the mod loads, adds its (empty) creative tab and its
config file, and does nothing else yet.

## Requirements

- Minecraft 26.4
- Fabric (with Fabric API), NeoForge or Forge
- Neroland Core 1.31.1 or newer

## Configuration

`config/neroships.properties`:

| Key | Default | What it does |
|-----|---------|--------------|
| `telemetryEnabled` | `true` | Anonymous NeroShips-only crash reports. Set `false` to opt out (takes effect on restart). This build sends nothing. |

## Privacy

Version 0.0.1-alpha.1 stores no player data at all. When ships arrive, a ship's position is shown only to its owner
and crew.
