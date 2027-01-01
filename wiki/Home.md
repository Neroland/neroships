# NeroShips

NeroShips is the ship mod of the Neroland mod family: build a ship out of ordinary blocks and sail it as those same
live blocks.

**Current version: 0.8.0.** A hull can be launched into ship storage with the Ship Helm, sailed on water
from its helm with a six-step engine telegraph, anchored, and moored back into the world, turned to any of the four
headings, with every block and every item kept. Each ship has an owner, captains and crew. Players, mobs and items
stand on a ship's deck and are carried with it, and the blocks aboard can be used, broken and placed as on land. A
ship may be up to 64 blocks across and 48 tall, with several decks; its weight sets how deep it floats and how it
handles, and it rises and falls gently on the water. A whole hull keeps the water out; a holed one fills and sinks.
A ship can [carry goods between colonies](Sailing.md#carrying-colony-freight). A ship with a Lift Drive aboard [flies](Airships.md) and docks at a tower, and with a Star Drive too she [reaches other worlds](Starships.md). Far from harbour the [seas are dangerous](Dangerous-Seas.md): sea monsters and pirate ships, against which you arm your ship, or let her sail in peace. It adds 121 ship blocks and 12 items to build and fit out a ship and its harbour.

![Some of the ship blocks](images/new-content-beta8.png)

## Pages

- [Ship Helm](Ship-Helm.md): launching a hull, taking the wheel, the helm screen, and the limits.
- [Mooring and Ship Storage](Mooring-and-Ship-Storage.md): where a launched ship's blocks go, how mooring works and
  what happens if a server stops part way.
- [Sailing](Sailing.md): the wheel, the engine telegraph, the anchor, the pilot panel, what stops a ship and who
  sees it.
- [Airships](Airships.md): Lift Drives, taking off, hovering, landing and what happens when the energy runs out.
- [Starships](Starships.md): the Star Drive, the Star Chart, setting off for another world, routes across worlds, and what a journey takes.
- [Weight and Draft](Weight-and-Draft.md): what a ship weighs, how deep it floats, overloading, how weight
  changes its handling, and the bob.
- [Flooding and Sinking](Flooding-and-Sinking.md): why a whole hull stays dry, how a breach lets water in, and how a
  ship sinks and is saved.
- [Dangerous Seas](Dangerous-Seas.md): Razorfins, the Grasper, the Tidewyrm and pirates; Deck Cannons, repairs, boarding,
  prizes and salvage; and how to sail in peace.
- [Crew and Roles](Crew-and-Roles.md): owners, captains, crew and visitors, and what each may do.
- [Using a Ship](Using-a-Ship.md): opening, breaking and placing blocks aboard, and the limits.
- [Commands](Commands.md): the privacy export and the operator commands.
- [Map Layers](Map-Layers.md): your ships and your course on a map, and the anchor alert.
- [Companion App](Companion-App.md): what the NeroLink app shows and can do.
- [Quests and Milestones](Quests-and-Milestones.md): milestones, the two quest chapters, the trophies and Trophy Seasons.
- [Colony Harbour](Colony-Harbour.md): the Harbour a NeroColonies colony can build.

Blocks and items, with their recipes:

- [Helms](Helms.md): the Ship Helm, Brass Helm and Steel Helm.
- [Hull and Decking](Hull-and-Decking.md): deck planking, hull plating, copper sheathing, railings, portholes, the
  gangway, hatches, doors and the ship's ladder.
- [Rigging and Sails](Rigging-and-Sails.md): masts, spars, sails, pennants, signal flags, the crow's nest, shrouds
  and the rope ladder.
- [Deck Fittings](Deck-Fittings.md): instruments, the anchor and capstan, bell, signal cannon, fog horn, seats,
  hammock, cargo, lamps, the ship plaque and decoration.
- [Harbour](Harbour.md): bollards, mooring posts, cleats, fenders, buoys, the harbour light and bell, pier lamps,
  the pier nameboard, and berth markers that ships dock at.
- [Items and Materials](Items-and-Materials.md): rope, canvas, brass fittings, tar, the sextant, the captain's log
  and the boatswain's whistle.

Showcase:

- [Demo World](Demo-World.md): board and launch a ship in a ready-built exhibit from the Singleplayer menu.
- [Gallery](Gallery.md): the creative showcase harbour and its screenshot command.

## Requirements

- Minecraft 1.20, 1.20.1, 1.20.2, 1.20.3, 1.20.4, 1.20.5, 1.20.6, 1.21.1, 1.21.3, 1.21.4, 1.21.5, 1.21.8, 1.21.10, 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4 or 26.4.1 (NeoForge from 1.20.2, Forge on every line but 1.20.5)
- Fabric (with Fabric API), NeoForge or Forge
- Neroland Core 1.42.0 or newer

## Configuration

`config/neroships.properties`:

| Key | Default | What it does |
|-----|---------|--------------|
| `telemetryEnabled` | `true` | Anonymous NeroShips-only crash reports. Set `false` to opt out (takes effect on restart). |
| `plotOriginX` | `3000000` | Block X where ship storage starts, from -4000000 to 4000000. Server setting. Changing it affects new launches only. |
| `plotOriginZ` | `3000000` | Block Z where ship storage starts, from -4000000 to 4000000. Server setting. Changing it affects new launches only. |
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
| `shipFlooding` | `true` | Whether a breached hull takes on water and can sink; a whole hull is dry inside either way. Server setting. |
| `floodRate` | `0.05` | Water, in blocks a tick, that comes in through each open face of a breach below the waterline (0 to 1). Server setting. |
| `maxFerryFare` | `1000` | The highest [ferry](Sailing.md#running-a-ferry) fare an owner may ask, in credits (at most 1,000,000). `0` makes every ferry free. Server setting. |
| `cargoHoistRate` | `64` | Items a [Cargo Hoist](Harbour.md#cargo-hoist) moves each second (1 to 1,024). Server setting. |
| `colonyFreight` | `true` | Whether ships take [colony freight](Sailing.md#carrying-colony-freight). When off, goods already aboard still arrive. Server setting. |
| `colonyFreightPerShip` | `4` | Shipments of colony freight one ship carries (1 to 64). Server setting. |
| `liftPerDrive` | `100` | Tonnes one [Lift Drive](Airships.md) holds in the air (1 to 100,000). Server setting. |
| `liftEnergyRate` | `0.5` | Energy an [airship](Airships.md) uses each tick for every tonne she weighs while hovering (0 to 100). Climbing uses three times as much, descending half; `0` makes flight free. Server setting. |
| `airshipCeiling` | `300` | The greatest height an airship climbs to (-64 to 4,000). Server setting. |
| `starEnergyPerTonne` | `1000` | Energy a [journey to another world](Starships.md) takes for every tonne the ship weighs (0 to 100,000), at least 50,000 in all. `0` makes journeys free. Server setting. |
| `dangerousSeas`, `seaMonsters`, `pirateShips` | `true` | What [dangerous seas](Dangerous-Seas.md#sailing-in-peace) hold; `dangerousSeas=false` makes every sea a peaceful one. Server settings. |
| `dangerRate` | `1.0` | How soon danger finds a ship far from harbour (0 to 10). Server setting. |
| `harbourSafeRadius` | `192` | How far round a harbour the sea is safe, in blocks (0 to 2,048). Server setting. |
| `prizeCapture` | `true` | Whether a beaten pirate ship can be claimed. Server setting. |
| `shipCombat` | `false` | Whether players' ships can damage each other. Server setting. |
| `starVisitedWorldsOnly` | `true` | Whether a [starship](Starships.md) only reaches Nerospace worlds the one at the helm has already visited by rocket. Server setting. |

## Privacy

A ship afloat records its owner, captains and crew as game account ids (never names), and the name its owner gave
it; all of it goes when the ship is moored. `/neroships privacy export` shows you what is kept about you, and
Neroland Core's data erasure takes you off every ship. Who is at the wheel is kept in memory only, for as long as
they have it. A ship's position is never logged. See `PRIVACY.md` in the repository for the full notice.
