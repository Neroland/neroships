# Changelog

All notable changes to NeroShips are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project uses
[Semantic Versioning](https://semver.org/).

## [Unreleased]

## [0.8.0] - 2027-01-01

### Added

- **A company can run your ferry.** If you belong to a company, for example one from NeroEconomy, the Ferry page at the
  helm says who the fares go to. Press it to choose yourself or one of your companies. If the company closes or you leave
  it, the fares come to you again.

### Changed

- Server and players need the same NeroShips version.

## [0.7.0] - 2027-01-01

### Added

- **Sleep in any bed aboard.** Vanilla beds and the beds of other mods, such as NeroDecor's beds and Crew Bunk, now work
  on a ship afloat just like the hammock: you stay in bed while the ship sails and turns, and wake on the deck. Your
  respawn point stays where it was.
- **Chairs of other mods work aboard.** Sit on NeroDecor's chairs, sofas and stools on a ship under way and you stay on
  them as she sails and turns.

### Changed

- Server and players need the same NeroShips version.
- Built against the newest Forge and NeoForge builds.

### Fixed

- Sitting on a chair of another mod aboard no longer sends you far away from the ship.
- Getting up from any seat on a ship, NeroShips' own chairs and benches included, puts you on the deck beside it.

## [0.6.0] - 2027-01-01

### Added

- Port calls on a route, beaten pirate ships, slain sea monsters and salvage count towards NeroTrophies' Trophy Seasons:
  four season challenges.

### Changed

- Needs Neroland Core 1.42.0.
- Built against Nerospace 2.25.3.

### Fixed

- For contributors: `tools/launch.py`, which the Run, Debug and Server tasks use, also starts on Python 3.8.

## [0.5.0] - 2026-12-29

### Added

- **Hulls of living wood heal by themselves.** Planks of living trees (Neroland Core's block tag `neroland:living_wood`) in a
  ship's hull slowly close cracks and small holes while the ship is afloat and out of a fight. A hole of more than four
  blocks side by side still needs a Tar Bucket or a Field Repair Kit.

### Changed

- Needs Neroland Core 1.40.0.
- Built against NeroLogistics 0.21.0 and Nerospace 2.25.0.
- Crash reports leave out follow-up errors that another mod's failed start causes.

## [0.4.0] - 2026-12-28

### Changed

- **Block textures** have new, slightly brighter shading. Every block keeps its own colours.
  Caulked Planks, the three portholes, bottle glass, the glow of lanterns, buoys, harbour lights, drives and
  other lit parts that share it, and the screen of the Steel Helm are unchanged.
- For contributors: block textures are finished by `tools/neroland_style.py` (`--check`), which `tools/gen_textures.py`
  calls for every block texture it writes.

## [0.3.0] - 2026-12-28

### Added

- **Ship trouble in the companion app.** With NeroLink, the app can show the holes in your ship's hull, whether she is taking
  on water, sinking or under attack, and whether she sails in peace. Only her own crew sees it.

### Changed

- Needs Neroland Core 1.39.2.

## [0.2.0] - 2026-12-28

Life on dangerous seas: far from harbour there are monsters and pirates now, and guns to meet them with. Every ship, world
and server can opt out.

### Added

- **Sea monsters.** Razorfins hunt swimmers, a Grasper takes hold of a ship and crushes her hull with its arms, and the
  Tidewyrm circles, spits, rams and leaps over her. Danger builds up while a ship makes way over open ocean, with a warning
  ten seconds ahead, and never near a harbour, the world spawn or claimed land.
- **Pirate ships.** A cutter, a brig or a three-masted galleon comes under black sails, fires, grapples and boards you with
  her corsairs. Beat her crew or sink her, then claim her at the helm: she is a real ship, with her guns and a stocked hold.
- **Deck Cannons** with Round, Chain and Grapple Shot. Aim and fire one yourself, or fire a whole broadside from the wheel
  with a key (R). Aboard, a gun loads itself again from the ship's cargo.
- **Hull damage.** Hits crack and hole a hull without removing blocks, and a holed block lets water in. Mend it with a Tar
  Bucket or Neroland Core's Field Repair Kit.
- **Boarding Line**, to swing to a deck up to 20 blocks away, and the **Salvage Winch**, which hauls up goods from beaten
  pirate ships and from sunken chests nobody has opened.
- The **Tidewyrm Figurehead**, carved round a Wyrmscale.
- **Sail in peace**: a switch on the helm screen for the ship's owner. Nothing comes for her, and her guns stay silent.
- Server settings `dangerousSeas`, `seaMonsters`, `pirateShips`, `dangerRate`, `harbourSafeRadius`, `prizeCapture` and
  `shipCombat` (players' ships fighting each other, off by default). There is no danger on Peaceful difficulty.
- `/neroships danger <kind>` for operators.
- A second quest chapter, Dangerous Seas (10 quests), five milestones, six trophies and the `neroships:pirates_beaten`
  channel for quest packs. The gallery shows a pirate brig, her corsairs and the monsters, and the demo world a Deck Cannon
  and the Salvage Winch.

### Changed

- A hole that lets in only a few blocks of water no longer sinks a large ship.
- Ships bump into each other and stop instead of passing through.
- Players and servers both need this version: the network protocol changed.

## [0.1.0] - 2026-12-28

The first full release. It is everything the betas brought, and NeroShips is no longer a beta.

### Changed

- Needs Neroland Core 1.39.1, which fixes chunks that failed to save on Forge 1.21.6 to 1.21.10.
- Built against NeroLogistics 0.20.0, NeroSpace 2.24.0 and NeoForge 21.1.269 for Minecraft 1.21.1.
- For contributors: the Run, Debug and Server tasks in the workspace now build the Neroland mods they need before the game
  starts, through `tools/launch.py`, and the Fabric jars Gradle asks for whichever loader you start. They also cover
  Minecraft 26.4.1.

## [0.1.0-beta.25] - 2026-12-27

### Added

- **Ships carry colony freight.** When a trade lane runs between two NeroColonies colonies and a ship has a saved berth
  in both, the lane can send its goods by ship. They wait at the pier until she docks, sail with her, and arrive when she
  docks at the other colony. A starship can carry them to another world.
- Any ship that visitors may use takes freight. It needs no hoist, takes no room in her holds and weighs nothing. The
  pilot is told how many shipments came aboard or went ashore, and the Route page shows how many are aboard.
- Goods are never lost with a ship. If she is moored, or the berth leaves her route, they go back to the colony that sent
  them.
- The server settings `colonyFreight` (on or off) and `colonyFreightPerShip` (how many shipments one ship carries, 4 by
  default).

### Changed

- Needs Neroland Core 1.39.0 or newer.
- Players and servers both need this version: the network protocol changed.

## [0.1.0-beta.24] - 2026-12-27

### Added

- **Star Chart.** The list of worlds on the helm screen is now a chart of the sky: suns, planets, moons and your own
  stations on their orbits. Pick one with the mouse or the keyboard to see whether it has air and which stops of your
  route are there, then set off. Worlds you have not visited yet are drawn dim. With Nerospace installed it shows
  Nerospace's own sky.
- A Chart Table aboard a ship with a Star Drive opens the Star Chart.
- **Routes across worlds.** A route's stops may lie in different worlds. The Route page names the world of each stop, the
  Star Chart marks where the route goes and picks the next stop for you, and the panel at the wheel says how far to climb
  before you can set off for it.
- A ship on her way to a stop in another world comes out over that stop's berth, or on the side of the station it is on.

### Fixed

- A player on a slow connection could fall through the deck when they logged in, teleported or arrived in another world
  aboard a ship, because the ship's blocks reach them a moment later. They are now kept on deck until they have them.

### Changed

- Players and servers both need this version: the network protocol changed.
- Built against NeroLogistics 0.19.1 and Nerospace 2.23.1.

## [0.1.0-beta.23] - 2026-12-26

### Fixed

- NeroLink: the "drop anchor" action now reads the request id the way the NeroLink app sends it (`requestId`), so a
  repeated request gets the first answer back and does not act or count twice. The older name `request_id` still works.
- A crash caused by another mod's broken mixin is no longer reported as a NeroShips crash when Java leaves the cause out.

### Changed

- Needs Neroland Core 1.38.1 or newer. Built against NeroLogistics 0.18.0, Nerospace 2.23.0 and the newest NeoForge
  beta for Minecraft 26.4.1.

## [0.1.0-beta.22] - 2026-12-25

### Added

- **Starships.** Put a Star Drive aboard an airship, climb to the top of the sky and set off for another world. The ship,
  her cargo and everyone on deck go together.
- **Star Drive.** Made from a Lift Drive, Starsteel and Void Crystals. Feed it coal or charcoal, or connect Neroland
  energy; a heavier ship needs more for each journey.
- A **Stars page** on the helm screen, reached from the Route page. It shows the charge, the cost of a trip and the worlds
  you can leave for, and marks those with no air.
- With Nerospace installed, a starship reaches the planets and moons you have visited by rocket and the stations you
  own. The way home to the Overworld is always open.
- Everyone aboard gets ten seconds' warning, and you can call the journey off.
- A journey is recorded like a launch: after a crash the ship is whole, in one world or the other, never in both.
- A "first journey" milestone and the Ship's Log quest "Another Sky".
- The server settings `starEnergyPerTonne` and `starVisitedWorldsOnly`.
- The gallery's airship and the demo world's deck gear have a Star Drive.

### Changed

- Players and servers both need this version: the network protocol changed.

## [0.1.0-beta.21] - 2026-12-25

### Added

- **Tower berths for airships.** Put a Berth Marker on a tower and set it to Airships on its screen. An airship that stops
  near it comes level with the tower, eases herself in and drops anchor in the air.
- An airship docked at a tower uses no energy and never sinks.
- The panel at the wheel also says how far up or down a tower berth is, and the ship's place is outlined in the air.
- A tower can be a ship's home berth and a stop on her route, with ferries and Cargo Hoists as at a pier.
- The gallery's airship is docked at a tower.

### Changed

- Players and servers both need this version: the network protocol changed.

## [0.1.0-beta.20] - 2026-12-25

### Added

- **Airships.** Put a Lift Drive aboard any ship and she can fly. At the wheel, hold jump to take off and climb, hold
  sprint to descend, and let go of both to hover.
- **Lift Drive.** Each one holds up 100 tonnes. Feed it coal or charcoal, or connect Neroland energy.
- Airships land on water or on open ground, and can be launched from dry land.
- Out of energy, an airship sinks slowly and still answers the wheel, so you can steer her to a safe landing.
- The panel at the wheel shows an airship's height, the room below her, her energy and the weight she can hold.
- The launch preview warns about an airship that is too heavy to fly or has empty Lift Drives.
- A "first flight" milestone and the Ship's Log quest "Off the Water".
- The server settings `liftPerDrive`, `liftEnergyRate` and `airshipCeiling`.
- The gallery has an airship hovering beside its fleet, and the demo world shows a Lift Drive among its deck gear.

### Changed

- Players and servers both need this version: the network protocol changed.

## [0.1.0-beta.19] - 2026-12-25

### Added

- **Cargo Hoist.** Stand one on the pier within 8 blocks of a berth, with a chest or barrel beside it, and it loads or
  unloads the ships that dock there.
- **Cargo orders.** Every stop on a ship's Route page has a cargo button: Load, Unload or leave her cargo alone. The
  hoists start as soon as she docks, so a freighter can work a whole route.
- Hoists use Cargo Crates, Cargo Barrel Racks, barrels and NeroStorage's freight crates aboard. Chests are never touched.
- With NeroLogistics, a hoist beside an Item Duct unloads straight into the network.
- A redstone signal holds a hoist.
- The server setting `cargoHoistRate` sets how many items a hoist moves each second (64 by default).
- The gallery's berth and the demo world's harbour show a Cargo Hoist.
- The privacy export lists the cargo order of each stop.

### Changed

- The Remove button on the Route page is now an X, to make room for the cargo button.
- Players and servers both need this version: the network protocol changed.

## [0.1.0-beta.18] - 2026-12-25

### Added

- **Ferries.** Open your ship to passengers and set a fare on the helm screen's new Ferry page. She needs a route of two
  stops or more, and visitors allowed aboard.
- **Ticket Box.** Passengers use it twice to take a ticket to the next stop. They pay you when she docks there with them
  still aboard; if she never arrives, or they get off early, nobody pays.
- Fares are in credits and need a mod that provides them, such as NeroEconomy. Without one, every trip is free.
- The server setting `maxFerryFare` caps the fare (1,000 by default; 0 makes every ferry free).
- The gallery and the demo world's exhibit show the Ticket Box.
- The privacy export lists whether ships you own run as ferries, and their fare.

### Changed

- Players and servers both need this version: the network protocol changed.

## [0.1.0-beta.17] - 2026-12-24

### Added

- **Routes.** The helm screen has a Route page. While the ship lies in a berth, set it as her home berth or add it to
  her route, up to eight stops. Press Sail to beside any of them to set a course for it.
- **The way there.** On a course, the pilot panel names the next berth and shows how far it is, in which direction and
  how far to turn. Dock there and the course moves on to the next stop, round and round.
- **Berths and routes on the map.** With a map mod such as NeroMaps, berths within 128 blocks of you are marked by name.
  A ship's home berth, stops and next leg show to her owner, captains and crew only.
- A new milestone for sailing a whole route, and a Ship's Log quest for it with NeroQuests.
- The gallery's ship has a home berth and a route to look at.
- The privacy export lists the home berth and route of ships you own.

### Changed

- Requires Neroland Core 1.37.4.
- Players and servers both need this version: the network protocol changed.

## [0.1.0-beta.16] - 2026-12-24

### Added

- **Berths.** Put a Berth Marker at the water's edge and use it to set how ships lie there: bow to the left, bow to
  the right, bow in or stern in, and how long and wide the berth is. Its outline shows in the water.
- **Docking.** Near a berth, the pilot sees where the ship will lie, how far there is to go and whether the berth is
  free, too small, too shallow or blocked. Set the telegraph to Stop close to it and the ship eases herself in, comes
  to rest exactly in place and drops anchor. Touch a steering key to take her back.
- Name a berth by using a renamed item or a Name Tag on its marker. Land claims are respected.
- A new milestone for your first docking, and a Ship's Log quest for it with NeroQuests.
- The gallery has a berth to dock its ship in, and the demo world's Berth Marker faces the water.

### Changed

- The Berth Marker now faces the way you look when you place it. Markers placed in earlier versions face north; use
  one to set up its berth, or break it and place it again if the water is on another side.
- The colony Harbour has a mooring post where its berth marker stood.
- Players and servers both need this version: the network protocol changed.

## [0.1.0-beta.15] - 2026-12-24

### Added

- A NeroShips exhibit in Neroland Core's demo world (Singleplayer, Nero Mods Demo) on Minecraft 26.3 and newer: a
  coaster moored in its own basin, ready to board and launch, the three helms with the ship's instruments, a small
  harbour, working deck gear, and a mast with its sails set, each with a short sign.

### Changed

- Requires Neroland Core 1.37.3.
- Updated the Neroland build plugins to 0.6.1.

### Fixed

- The creative inventory no longer crashes when a Forge client joins a server without NeroShips.
- Ships float at the height their weight asks for. The water under a hull's own overhanging sides was taken for the surface, which set most hulls a block or two too low; ships already afloat are set right when their world is next opened.
- A ship is no longer drawn black in places, on some sides of its hull or just after a launch or joining a world.

## [0.1.0-beta.14] - 2026-12-24

### Added

- **Launch preview.** Using the helm of a moored ship now shows what would sail before anything moves: the hull is
  outlined in the world, with an arrow at the bow and the waterline she will float at. A panel gives her blocks, size,
  weight, draft and the water below the keel.
- **Clear reasons.** The preview marks what stops a launch (too large, land you may not build on, half a door left
  behind) and what is worth checking (a second helm, too heavy, openings below the waterline, shallow water), and says
  how to fix it.
- **Leave the pier behind.** Trim any side of the hull, or cut single blocks off it by sneaking and using them with an
  empty hand, and launch only the ship. The bow can be turned without placing the helm again.
- The gallery has a workboat joined to a pier to try the preview on.

### Changed

- Using a moored helm opens the preview. Sneak and use it to launch straight away, as before.
- Players and servers both need this version: the network protocol changed.
- Rewritten store page description: shorter, current, with a first-hour guide.

## [0.1.0-beta.13] - 2026-12-24

### Added

- **Sleep in a hammock aboard a ship afloat**, at anchor or under way. You stay in the hammock as the ship moves, count
  towards skipping the night, and wake on the deck beside it. The usual rules for beds apply where the ship is. Your
  respawn point stays where it was, because a hammock can sail away. If the ship moors while you sleep, you wake on
  its moored deck.

### Changed

- **Ships are faster to draw on Minecraft 1.21.9 and newer.** A ship's blocks are now worked out once and reused every
  frame, and worked out again only when a block aboard changes, as on older Minecraft lines.

## [0.1.0-beta.12] - 2026-12-24

### Fixed

- **The game no longer crashes on Forge for Minecraft 1.20 to 1.20.4, and on NeoForge for 1.20.2 to 1.20.4.** Both
  loaders measure how far a player can reach in their own way, which the hook for using and breaking blocks aboard a
  ship did not expect.
- **The game no longer crashes on Forge for Minecraft 1.21.3 to 1.21.8.** Forge's version of two drawing steps takes
  more information than the plain game's, which the hook that draws ships did not expect.
- **Ships afloat are drawn where they are on Minecraft 1.20 to 1.20.4.** They were drawn as if you always looked level
  and south, so a ship seemed to float beside you or was not in view at all. The outline of a ship block is fixed too.

### Changed

- Requires Neroland Core 1.37.1.
- Updated Forge for 1.20.6, 1.21.1, 1.21.11 and 26.1.2 to 26.4.1, NeoForge for 26.4.1 to 26.4.1.5-beta and Fabric API
  for 26.3 and 26.4.1.
- Crash report tags `dist` and `runtime` are now named `mc_side` and `build`.

## [0.1.0-beta.11] - 2026-12-20

### Fixed

- **You no longer fall through a ship's deck when you launch it from the helm.** Launching moves the hull's blocks out
  of the world at once, but the ship's own blocks reach your game a moment later, so you could drop into the deck in
  between and then fall through it into the water. While the ship's blocks are on their way you now stay at the
  height you stood at, and if your feet sank into the deck you are lifted back onto it. The same applies when you log
  in or respawn on a ship afloat.

## [0.1.0-beta.10] - 2026-12-20

### Added

- Minecraft 26.4.1 on NeoForge, Fabric and Forge.

### Changed

- The Minecraft 26.4 builds now declare 26.4 only; 26.4.1 has its own builds.
- Requires Neroland Core 1.37.0.
- Updated NeoForge for 26.4 to 26.4.0.34-beta and Forge for 26.4 to 26.4-67.0.8.
- Updated the Neroland build plugins to 0.6.0.

## [0.1.0-beta.9] - 2026-12-20

### Fixed

- **Placing a Hammock no longer fails.** The Hammock created a vanilla bed block entity, which Minecraft accepts only
  for vanilla beds, so placing one (by hand, with `/neroships gallery` or by moving a ship) stopped with "Invalid block
  entity minecraft:bed". The Hammock now has no block entity and is drawn from its own model on every Minecraft line.
  It still sleeps and sets a spawn point like a bed.

### Changed

- Built against Neroland Core 1.36.0.

## [0.1.0-beta.8] - 2026-12-17

### Added

- **42 new blocks and one new item** (114 blocks and 7 items in all):
  - Planking: Teak and Whitewashed Deck Planking, each with stairs and a slab.
  - Hull: Green and Yellow Hull Plating and Copper Sheathing, each with stairs and a slab.
  - Rigging: Steel Spar, Crow's Nest, Shrouds (climbable) and Signal Flag Line.
  - Access: Chain Railing, Steel Deck Hatch, Steel Ship's Door and Ship's Ladder.
  - Deck fittings: Deck Chair, Mess Table, Sea Chest (27 slots, like the Cargo Crate), Searchlight, Deck Winch,
    Ventilator Cowl, Signal Cannon (fires a blank with gunpowder, then rests 2 seconds) and Fog Horn (a long low note,
    by hand or on a redstone pulse, then rests 3 seconds).
  - Decor: Dolphin and Lion Figureheads, Stern Lantern, Rope Pile, Cargo Net and Ship in a Bottle.
  - Harbour: Yellow Channel Buoy, Pier Lamp, Dock Cleat, Tyre Fender and Harbour Bell.
  - Item: the Boatswain's Whistle, which pipes a call on use.
- **Name plates.** Use a named item (a renamed Name Tag, for example) on a Pier Nameboard or a Ship Plaque to letter it
  with that name; the item is kept. Sneak-use with an empty hand to clear it. On land anyone who may build there may
  letter a plate; aboard, the owner and captains may. A Ship Plaque on an afloat ship shows the ship's name instead.
  The text is drawn on the plate up to 16 blocks away.
- **Captain's Log.** Using it lists the afloat ships you own, captain or crew, with each ship's name, your role, its
  state (under way, at rest, anchored, taking on water or in transfer) and its weight. It never shows where a ship is.
- **Anchor block aboard.** On an afloat ship the Anchor works like the capstan: owners and captains let go or weigh
  anchor with it.
- **Propellers turn.** A propeller on a ship under way spins, faster at higher speed.
- **Seats afloat.** The Captain's Chair, the Deck Bench and the new Deck Chair now seat you on a ship afloat; the seat
  travels with the ship and is set down on the moored deck. The hammock still refuses on a ship afloat.

### Changed

- The gallery's content wall shows every new block and item; the harbour footprint reaches further north to make room.
- The gallery fleet uses the new blocks: the coaster has a teak deck and a stern lantern, the tall ship shrouds, a
  crow's nest and a lion figurehead, and the steamer green topsides with a yellow funnel.
- The Colony Harbour's nameboard is now a Pier Lamp.
- Network protocol 5 (a new message carries a ship's name to players who can see it, for Ship Plaques). Server and
  clients must both run 0.1.0-beta.8.
- Requires Neroland Core 1.35.3. Forge for 26.4 updated to 26.4-67.0.6.

## [0.1.0-beta.7] - 2026-12-17

### Added

- Gallery images in `art/gallery/`, taken by the new `captureGallery` Gradle task (a Fabric 26.4 client game test that
  builds the gallery scene and saves 1920x1080 screenshots; see `art/gallery/README.md`).

## [0.1.0-beta.6] - 2026-12-17

### Fixed

- Forge 1.21 and newer: decks, carrying, using blocks aboard, ship chunks and drawing ships did not work. Forge reads mixin configs only from the jar manifest, which did not name them, so these mixins never ran there. The jar now lists them (Neroland convention plugins 0.6.0).

## [0.1.0-beta.5] - 2026-12-15

### Fixed

- On Minecraft 26.3 and 26.4, the helm screen's text fields answer the right keys again: Enter renames the ship,
  Escape closes the screen and Tab moves on while you are typing.

### Changed

- Requires Neroland Core 1.35.2. Built against NeoForge 26.4.0.34-beta and Forge 26.1.2-64.1.7, 26.2-65.1.9,
  26.3-66.1.12 and 26.4-67.0.5.

## [0.1.0-beta.4] - 2026-12-14

### Changed

- Build: Gradle 9.9.4 and the Neroland convention plugins 0.5.0 (Stonecutter 0.10.1, Fabric Loom 1.20.2,
  ForgeGradle 7.0.42).
- Dependencies: Fabric API 0.155.5+26.1.2, Fabric API 0.161.2+26.2, Fabric API 0.169.4+26.3, Sentry 8.68.0.
- CI: every GitHub Action now follows its latest major tag, so fixes and minor updates arrive without a change here.
- Tooling: markdownlint 0.42.2 for the local Gradle helper server.

## [0.1.0-beta.3] - 2026-12-14

### Changed

- **Better models** for the Steel Helm (a console on a column with a sloped desk, a hooded heading screen, a throttle
  and a steel wheel), the Anchor (shank, wooden stock, brass ring and two angled flukes), the Seabird and Serpent
  Figureheads (a gull with swept wings on a scroll bracket; a rearing serpent with an open jaw, horns and fins), the
  Fender (a rounded rubber cylinder in a rope net) and the Mooring Post (iron band and cap, a cross pin and two turns
  of rope with a hanging end). Ids, shapes and recipes are unchanged.
- **Faster ships on Minecraft 1.21.8 and older.** A ship's blocks are now built into a mesh once and redrawn from it
  each frame, instead of being rebuilt from their block models every frame. The mesh is rebuilt when a block aboard
  changes and every five seconds for light.
- Requires Neroland Core 1.35.1. Updated NeoForge for 26.4 to 26.4.0.31-beta, Forge for 26.2 to 26.2-65.1.8 and the
  Fabric API for 26.4 to 0.169.4+26.4.

## [0.1.0-beta.2] - 2026-12-12

### Fixed

- Launching or mooring a ship no longer crashes the server on Minecraft 1.21.1 and older (a null neighbour position
  in the settling block updates after the move).

### Changed

- Requires Neroland Core 1.34.0. Updated NeoForge for 26.4 to 26.4.0.21-beta and Forge for 26.4 to 26.4-67.0.4.

## [0.1.0-beta.1]

Ships get owners, a bridge, a content set and weight: the Ship Helm now launches, steers and anchors a ship, the engine
is worked by a six-step telegraph, each ship has an owner, captains and crew who decide who may sail it and use it,
72 blocks and 6 items fit out a ship and its harbour, and larger multi-deck hulls float as deep as their weight makes
them and rise and fall gently on the water.

### Added

- **Owners, captains and crew.** The player who launches a ship owns it. The owner can name up to 16 captains, who
  may steer, anchor, moor and build on the ship, and up to 32 crew, who may use its blocks and open its containers.
  A **Visitors** setting (on for a new ship) lets anyone else use the doors, levers and buttons aboard, never its
  containers. Operators may do everything. See the new wiki page *Crew and Roles*.
- **Taking the wheel at the helm.** Right-click the Ship Helm of a ship afloat to take the wheel; sneak, right-click
  it again or use the helm screen to leave it. No command is needed to sail any more.
- **The helm screen.** Sneak and right-click a ship's helm with an empty hand: it shows the ship's name, owner, your
  role, size and state, with buttons to take or leave the wheel, weigh or drop anchor, moor (saying what is in the
  way when mooring is refused) and claim an ownerless ship. The owner can rename the ship, switch Visitors, and add
  and remove captains and crew by the name of an online player.
- **Anchoring.** A ship lies at anchor after it is launched, when the person at the wheel leaves it, and when
  someone allowed to presses *Drop anchor*; it brakes to a stop first. At anchor it does not move and ignores the
  telegraph. Whether a ship is at anchor is saved with it.
- **The engine telegraph**: Full astern, Slow astern, Stop, Slow ahead, Half ahead and Full ahead. Tap forward and
  back to step it; hold left and right to turn; hold jump to stop.
- **The pilot panel**: while you have the wheel, a panel in Neroland Core's notification corner shows the heading,
  the speed in blocks a second, the telegraph step and the anchor. Short NeroShips messages (anchor down, something
  in the way, water too shallow, not allowed) appear as Neroland Core notifications.
- Ship names (up to 32 characters; formatting codes are removed).
- `/neroships privacy export`, for every player: what NeroShips keeps about you, as JSON to copy. NeroShips also
  answers Neroland Core's data export and erasure. See `PRIVACY.md`.
- Land claims: on a server with a land-claim mod, launching a hull and claiming a ship need permission to build
  there.
- The gallery's ship afloat has no owner, so anyone may sail it, and new labels say how to take the wheel and open
  the helm screen.
- **The ship content set: 72 blocks and 6 items**, in the NeroShips creative tab, each with a recipe and a tooltip.
  See the new wiki pages *Helms*, *Hull and Decking*, *Rigging and Sails*, *Deck Fittings*, *Harbour* and *Items and
  Materials*.
  - Two more helms, the **Brass Helm** and the **Steel Helm**, which work exactly like the Ship Helm. Everything that
    looks for a helm now uses the block tag `neroships:helms`.
  - Deck planking in three finishes plus caulked planks, and hull plating in five colours, each with stairs and slabs
    (stairs and slabs can be waterlogged; the plating's stairs and slabs are also made on a stonecutter).
  - Railings in wood, brass and steel, a rope fence, three portholes, a gangway, a deck hatch and a ship's door.
  - Masts, a spar and a flagpole; a **Sail** that furls and unfurls with its whole column (empty hand or shears) and
    takes any dye; a **Pennant** that takes any dye; a rope ladder.
  - Seats: the **Captain's Chair** and the **Deck Bench**, on land and on a moored ship. Aboard a ship afloat they
    show a notice instead.
  - The **Hammock**, a two-block bed; aboard a ship afloat it does not let you sleep.
  - The **Cargo Crate** and **Cargo Barrel Rack**: 27 slots each, contents dropped when broken, comparator output.
  - The **Ship's Bell** (rings when used or powered, then rests half a second), the **Signal Lamp** and the
    **Harbour Light** (use or redstone switch them), the **Ship's Lantern** and two channel buoys.
  - Instruments that answer in a notice: the **Binnacle** (the ship's heading), the **Depth Sounder** (water under the
    keel to a tenth of a block, the depth less the ship's draft, up to 64 blocks, loaded ground only), the **Chart Table** (the ship's name, size and block count) and the
    **Capstan**, which drops or weighs the anchor for the ship's owner and captains. None of them shows a coordinate.
  - Figureheads, a propeller, a fender, a life ring, a ship plaque and a **Funnel** that smokes while powered and
    aboard a ship under way.
  - Harbour blocks: a bollard, a mooring post, a pier nameboard and a berth marker.
  - Items: Rope Coil, Canvas Bolt, Brass Fittings, Tar Bucket (gives its bucket back in crafting), the **Sextant**
    (reads the way you face, never coordinates) and the **Captain's Log**.
- **Multi-deck ships.** A hull may now be up to 64 blocks across, 48 tall and 16,384 blocks by default (server
  settings `maxShipSpan`, `maxShipHeight` and `maxShipBlocks`, up to 128, 96 and 65,536). A large hull launches and
  moors a slice at a time over a few ticks (`transferBlocksPerTick`, 2,048 by default); its blocks are locked while it
  moves, and a server that stops part way still leaves exactly one copy.
- **Weight and draft.** A ship weighs what its blocks and cargo weigh (block tags `neroships:mass/light`, `medium`,
  `heavy` and `very_heavy`, which class every NeroShips block: wood, canvas and rope light, brass and steel heavy;
  server setting `massMultiplier`) and floats as deep as that weight makes it. A heavier
  ship gathers way, stops and turns more slowly and has a lower top speed; an overloaded one is slower still. It
  needs water down to its draft plus `keelClearance` (1 block by default).
- **Bob and wake.** A ship afloat rises and falls gently on the water, a light one more than a heavy one, and its
  deck and riders with it (server setting `shipBobbing`, 0 to hold ships still). A ship under way leaves a wake.
- The helm screen and the pilot panel show the ship's weight and draft, and warn when it is overloaded.
- The gallery has a content wall: every NeroShips block once and every item in a frame, in eight labelled columns on
  a quay west of the harbour, and a fleet basin east of the harbour with three larger ships of two, three and four
  decks, built from NeroShips blocks and labelled with their weight and draft. The gallery's footprint now reaches 39
  blocks west of you and 84 east, 49 north, and from 10 blocks below your feet to 26 above; `gallery clear` removes
  the wall, the fleet, their labels and frames.
- **Watertight hulls, flooding and sinking.** The water outside never stands inside a whole hull: a hold below the
  waterline stays dry, so nobody swims, drowns or sees water fog there, and the sea is not drawn through the floor.
  Knock a hole in the hull below the waterline and water comes in through it, a block a second through each open face
  (server setting `floodRate`, 0.05 by default), filling the hold from the bottom up. The water weighs a tonne a block,
  so the ship settles deeper as it fills; once the water inside stands level with the sea, or the hull can no longer
  carry the weight, the ship founders and sinks slowly to the bottom, steering lost and its telegraph at Stop. Close
  the hole and the water is pumped out, and a sunk ship rises as it empties. Full blocks, closed doors and trapdoors,
  stairs, slabs and glass panes are watertight (block tag `neroships:watertight`); fences, ladders, open hatches and
  railings let water through. The helm screen and the pilot panel warn when a ship is taking on water or sinking, and
  everyone aboard is told once. The water aboard and how far a ship has sunk are saved with it. Server setting
  `shipFlooding` turns flooding off (a whole hull stays dry either way). See the new wiki page *Flooding and Sinking*.
- The gallery's fleet basin has a holed launch beside the coaster, which fills and goes down after its launch.
- **Map layers** for any map mod reading Neroland Core's map API: `neroships:ships` (your owned, captained and
  crewed ships, with a card) and `neroships:course` (the course ahead of the ship you are steering), plus a located
  alert to the owner when a ship anchors after its pilot left the wheel.
- **Companion app module** (`neroships`, schema 1; see `USING-NEROLINK.md`): sections `ships` and `fleet_summary`,
  the `anchor` action for owners and captains, and anchored, weighed and moored events to the owner.
- **Milestones**: eight player record gates (`first_launch`, `weighed_anchor`, `first_voyage`, `first_mooring`,
  `named_ship`, `first_crew`, `big_ship`, `heavy_hauler`) and the threshold channel `neroships:ships_launched`.
- **Ship's Log** quest chapter for NeroQuests (13 quests, items and XP), with the starter rigging hook
  `neroships:hook/starter_rigging`.
- **Trophies**: six trophies and the Shipwright collection (completion: Old Salt), as Neroland Core trophy data.
- **Harbour** for NeroColonies: three blueprint levels and a morale bonus, generated by
  `tools/gen_colony_blueprints.py`; opens the Fisher trade.

### Changed

- Built with the shared Neroland build plugins 0.4.0.
- The Steel Porthole is crafted from Steel Hull Plating around glass instead of iron ingots, so its recipe no longer
  matches NeroDecor's Porthole.
- While you steer a ship your own movement is held: the movement keys only steer, so you stay at the wheel. Sneak
  still leaves it.
- The helm screen is redrawn in one flat style: the ship's name large with a coloured state chip, figure tiles for
  blocks, size (length, beam and height), weight and draft, and the bridge, ship and footer rows on one three-column
  grid. Labels shrink or are shortened instead of running into each other, the panel is only as tall as what you may
  do, Visitors is an on/off switch, Rename works only for a new name (and on Enter), and Done closes the screen. Long
  lines on the pilot panel shrink to fit it.

### Fixed

- The server no longer stops when water flows beside, or a bucket is used on, a ship block that cannot hold water
  (a helm, for one).
- The server no longer stops with a "Ticking entity" error shortly after ships are launched. Ship storage began
  20,000,000 blocks out, where the game's own collision maths loses precision, and gravel falling in the freshly made
  ground under the stored ships hit it. Storage now begins at X 3,000,000, Z 3,000,000, and `plotOriginX` and
  `plotOriginZ` accept at most 4,000,000 either way. Ships already afloat stay where they are stored until moored.
- A player no longer falls through the deck of a moving ship. The client carried its player by a step worked out from
  the game clock, which the server corrects every second; the step now comes from where the deck really stood, and the
  ship is drawn between the same two poses it is stood on.
- Ladders and rope ladders on a ship afloat can be climbed.
- Forge for Minecraft 1.20 to 1.21.5 registers its commands, its server start and stop handling and its client
  screens: version switches nested inside one another had left them out.

### Changed

- Ships launched before this version have no owner: anyone may sail, use and moor them, and anyone may claim one on
  its helm screen.
- Steering is now set by the telegraph: forward and back step it one place per tap instead of being held.
- `/neroships pilot` stays as an operator tool for taking any ship's wheel from a distance. `/neroships privacy` is the
  only subcommand open to every player; the others still need operator permission.
- The network protocol is now version 4: clients and servers must both run 0.1.0-beta.1.
- New ships are stored in larger plots (ten chunks square, 96 blocks tall), every chunk of the hull held loaded while
  afloat; ships launched earlier keep their old plots until they moor.
- Built against NeoForge 26.4.0.16-beta and Neroland Core 1.32.1: NeoForge renamed its gui layers to hud layers during
  the 26.4 beta, and the pilot panel now registers through the new event, so the game starts on current NeoForge 26.4.
- Ported to Minecraft 1.20, 1.20.1, 1.20.2, 1.20.3, 1.20.4, 1.20.5, 1.20.6, 1.21.1, 1.21.3, 1.21.4, 1.21.5, 1.21.8,
  1.21.10, 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2 and 26.3 as well as 26.4: the same 57 cells as the other Neroland mods
  (Fabric on every line, NeoForge from 1.20.2, Forge on every line but 1.20.5). On the older lines a few things
  differ: below 26.3 the block outline on a ship is a plain line and the server has no support-block resend to stop;
  below 26.2 ships are drawn after entities; on 1.21.8 and older a ship's blocks are drawn through the block renderer
  every frame (large ships cost more there) and take their tint from the plot's biome; below 1.21.11 the outline uses
  the default line width, and on 1.21.1 there is no high-contrast outline; on 1.21.4 and older blocks moved by a
  launch or mooring see the move as a piston move; below 1.21.6 the Fabric pilot panel draws through the older HUD
  callback. Below 1.20.5 vanilla has no block interaction range, so reach to a ship block is answered where vanilla
  measures it (using and breaking a block, and the "still valid" test of chests, barrels, furnaces, brewing stands and
  block menus such as the crafting table); a container from another mod aboard may close when its own distance test
  runs. Below 1.20.3 lamps click like a lever (there are no copper bulb sounds).

## [0.1.0-alpha.1]

First steps towards sailing: a hull can be lifted out of the world into ship storage, sailed on water as its own
live blocks, and set back down, turned to any of the four headings, with every block, block state and container
kept. Players, mobs and items can stand on a ship's deck and are carried along as it sails and turns, and the
blocks aboard can be used, broken and placed as on land.

### Added

- Anonymous crash reports: NeroShips now reports its own errors to its Sentry project (EU servers), with no
  personal data: never an IP address, username, UUID, position, world data or chat. On by default; set
  `telemetryEnabled=false` in `config/neroships.properties` to turn it off. See `PRIVACY.md`.
- The NeroShips logo: a ship built of blocks, carrying the Neroland core-prism on its sail, in front of a ship's
  wheel. It is the mod-list icon, and `art/` now holds the website and CurseForge descriptions.
- The **Ship Helm** block, in the NeroShips creative tab (no recipe yet). Right-click it to launch the hull it
  stands in: every block connected to the helm face to face, at most 512 blocks within 16 by 16 by 16. A larger
  hull, or one reaching into an unloaded area, is refused with a chat message.
- Ship storage: a launched hull's blocks move, unchanged, into a plot in a reserved region of the same dimension
  (by default from X 3,000,000, Z 3,000,000, Y 200; settable with `plotOriginX`, `plotOriginZ` and `plotBaseY`
  in `config/neroships.properties`). A plot's chunks stay loaded while its ship is afloat.
- Mooring: the hull goes back into the world at the ship's position, snapped to the block grid and turned to the
  nearest of the four headings, with each block turned to match. Mooring is refused, naming the cell and the
  block in the way, when any destination cell is not empty.
- A transfer journal: a launch or mooring is written down before the first block moves. If the server stops part
  way, the next start finishes or undoes it, so exactly one copy of the ship exists.
- Operator commands: `/neroships moor [ship]`, `/neroships debug pose <x> <y> <z> <quarterTurns> [ship]`,
  `/neroships gallery` and `/neroships gallery clear`.
- The gallery (creative mode, operators): `/neroships gallery` builds a lit stone harbour north of you with two
  workboats on its water, each with a Ship Helm, a chest, a furnace, a lever and a redstone lamp. One stays moored,
  ready to launch with its helm; the other is launched straight away and turned to face north, so a ship afloat
  can be seen next to the blocks it is built from, and its chest, furnace and lever can be used from its deck. The build replaces everything in its footprint (31 by 26 blocks,
  from 4 below your feet to 7 above). `/neroships gallery clear` moors the gallery's ship back into its place and
  empties the whole footprint; nothing drops. Building again elsewhere clears the last gallery first.
- `/nshipsgallery capture [time]`, a client command that rebuilds the gallery where you stand, pins the time and
  weather, hides the HUD and saves a fixed set of screenshots to `screenshots/neroships/`.
- Sailing: an operator takes a ship's helm with `/neroships pilot [ship]` and steers it with the movement keys
  (forward and back for ahead and astern, left and right to turn, jump to stop); `/neroships pilot release` lets
  go, and so do logging out, dying, changing dimension and mooring. The ship speeds up and slows down gently and
  turns about its helm. Top speed (`shipTopSpeed`, 0.15 blocks a tick), turn rate (`shipTurnRate`, 1.5 degrees a
  tick) and the water a ship needs under its lowest layer (`minWaterDepth`, 1 block) are server settings in
  `config/neroships.properties`.
- World collision: every hull block is tested, turned to the ship's heading, against the blocks around it (water
  and lava do not block). A move into a block, into water too shallow or into an area that is not loaded is not
  made; the ship tries the move without the turn, the turn without the move, then each direction alone, so it
  slides along a wall it meets at an angle. No chunk is ever loaded for a ship's move. A moving ship's position is
  written to its record when it stops and every 100 ticks, and `/neroships moor` moors it where it has sailed to.
- Drawing: players within view distance of an afloat ship in their dimension receive its blocks and block entities
  and see them where the ship is, turned to its heading and moving smoothly between ticks, lit by the ship's own
  light. Players further away receive nothing about the ship.
- Standing on the deck: players, mobs, armour stands and dropped items stand, walk, jump and land on a ship's
  blocks wherever the ship is, at any heading, with steps, slabs and stairs climbed as on land and falls ending on
  the deck. A sneaking player stops at a deck's edge. At a heading between the four quarter turns each block
  collides as the box enclosing it, slightly wider than the block; the deck's height is always exact.
- Carrying: whatever stands on a deck, or is in the air up to 3 blocks above it, moves and turns with the ship
  about its helm, so it keeps its place on board. The server carries mobs, armour stands and items; each player's
  own game carries them, and the server accepts a player standing on a ship (no "moved wrongly" correction and no
  flying kick for it). When a ship moors, the entities on board are set down at the same place on the moored deck.
  Entities never stop a ship.
- Using blocks aboard: look at a ship's block and its outline appears at the ship's heading; right-click opens its
  chests and furnaces and works its doors, levers and buttons, mining breaks it, and pick-block copies it. The game's
  own packets carry the block, so no new network traffic is added. How far you can reach is measured from your eyes
  to the block where the ship really is, decided by the server, and an open chest closes once the ship has sailed
  out of reach.
- Building aboard: a block placed against a ship becomes part of it and faces the way you look on board, whatever
  the ship's heading. A ship keeps the size it was launched with: a block (or the second half of a door, tall plant
  or bed) that would stand outside that box is refused with a message.
- Drops and experience from a ship's blocks appear at the ship, where the block was broken.
- The Ship Helm of an afloat ship cannot be broken, and right-clicking it does not launch the ship a second time.
- NeroShips' own network channel, `neroships:main`.
- Unit tests for the pose maths, the four headings, hull scanning limits, plot layout, the journal, the steering
  integrator, the collision and water-depth rules, the tracking range, the network payloads, the deck geometry and the
  standing and aboard rules, reach, picking and placing on a ship, and server GameTests for launching and mooring, a blocked mooring, journal recovery,
  sailing into a wall and mooring, riders carried through a turn and set down on mooring, using, placing and breaking blocks on a moved and
  turned ship, and building and clearing the gallery.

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
