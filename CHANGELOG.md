# Changelog

All notable changes to NeroShips are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project uses
[Semantic Versioning](https://semver.org/).

## [0.1.0-alpha.1]

First step towards sailing: a hull can be lifted out of the world into ship storage and set back down, turned to
any of the four headings, with every block, block state and container kept. Ships do not move, draw or carry
anyone yet.

### Added

- The **Ship Helm** block, in the NeroShips creative tab (no recipe yet). Right-click it to launch the hull it
  stands in: every block connected to the helm face to face, at most 512 blocks within 16 by 16 by 16. A larger
  hull, or one reaching into an unloaded area, is refused with a chat message.
- Ship storage: a launched hull's blocks move, unchanged, into a plot in a reserved region of the same dimension
  (by default from X 20,000,000, Z 20,000,000, Y 200; settable with `plotOriginX`, `plotOriginZ` and `plotBaseY`
  in `config/neroships.properties`). A plot's chunks stay loaded while its ship is afloat.
- Mooring: the hull goes back into the world at the ship's position, snapped to the block grid and turned to the
  nearest of the four headings, with each block turned to match. Mooring is refused, naming the cell and the
  block in the way, when any destination cell is not empty.
- A transfer journal: a launch or mooring is written down before the first block moves. If the server stops part
  way, the next start finishes or undoes it, so exactly one copy of the ship exists.
- Operator commands: `/neroships moor [ship]`, `/neroships debug pose <x> <y> <z> <quarterTurns> [ship]`,
  `/neroships gallery` and `/neroships gallery clear` (a small workboat with a chest, a furnace, a lever and a
  redstone lamp, ready to launch).
- Unit tests for the pose maths, the four headings, hull scanning limits, plot layout and the journal, and server
  GameTests for launching and mooring, a blocked mooring and journal recovery.

### Changed

- Needs Neroland Core 1.32.0: the command arguments use Core's `CommandArguments`, as Minecraft 26.4 accepts only
  its own argument types and stops world loading on a raw Brigadier one.
- The creative tab's icon is now the Ship Helm.

## [0.0.1-alpha.1]

Project scaffold.

### Added

- One entry point per loader (Fabric, NeoForge, Forge) for Minecraft 26.4.
- Hard dependency on Neroland Core 1.31.1 (accepts any Core from 1.31.1 below 2.0).
- The NeroShips creative tab (empty for now).
- `config/neroships.properties` with the `telemetryEnabled` opt-out.
- Anonymous, opt-out crash reporting, inert in this build (no reporting project is configured yet).
- Empty mixin configuration, Fabric access widener and access transformer, ready for later use.
- A plain JUnit test, a NeoForge server GameTest and a Fabric client game test (development only, never shipped).
