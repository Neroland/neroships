# NeroShips — agent guide

> Distribution: uploads go to CurseForge and GitHub Releases only. Do not add references to any other mod-hosting platform.

NeroShips is the ship mod of the Neroland mod family, built on **Neroland Core**. A player builds a ship out of
ordinary blocks and sails it: the ship stays a set of live blocks, drawn and collided at a moving position and
steered by the server.

**Status: 0.8.0, with ferry fares paid to a company, beds and seats of other mods aboard, deeds for Trophy Seasons, living wood that heals in a hull, block textures in the Neroland block style, ship damage in the companion app (link schema 2), dangerous seas (sea monsters, pirates, guns, hull damage, salvage), colony freight, the Star Chart and routes across worlds, starships, tower berths, airships, cargo hoists, ferries, home berths and routes, berths and docking, launch preview, launch, mooring, sailing, using blocks aboard, owners, roles, the helm and anchoring, the
ship content set, multi-deck hulls with weight, draft and heave, and the content expansion (name plates, seats afloat,
the anchor block, spinning propellers, the captain's log, sleeping in a hammock afloat)** (`mod_version`; Core pin 1.42.0).
`progression.ShipDeeds` reports to Core's deeds each time (port calls, pirates, sea monsters, salvage, journeys; an id is
never renamed), and `data/neroships/neroland_seasons/` ships NeroTrophies' season challenges over them (`SeasonDataTest`).

The Ship Helm launches a hull (face-connected; by default at most 16,384 blocks within 64x64 and 48 tall, hard caps
128x128x96 and 65,536) into a plot of ship storage in the same dimension, and
`/neroships moor` puts it back, snapped to the grid and the nearest cardinal heading, blocks turned with their own
`rotate`. Every transfer is journalled before the first block moves and resolved (completed or rolled back) on
server start, so exactly one copy exists. An operator pilots an afloat ship (`/neroships pilot`) with the movement
keys; the server steers it (`ship.motion.Steering`) and tests every next pose against world collision and water
depth (`ship.motion.MoveRule`, loaded chunks only, slide fallbacks). Players within view distance receive the ship's
plot chunk as a real client chunk (handshake `ShipTrack` → `ShipReady` → chunk packet) and draw it at the
interpolated pose. Entities stand, walk and land on the deck (`deck.ShipBodies` adds the ship's turned block boxes
to vanilla's collider list) and are carried with it: the server carries non-player entities aboard, the client
carries its own player, and the server's movement checks accept a player standing on a ship. Blocks aboard are used
through vanilla's own packets, which carry the block's plot position: the client's crosshair pick carries the eye ray
into each nearby ship's plot (`client.ShipPick`) and draws the outline at the ship's pose, and one server rule
(`Player.isWithinBlockInteractionRange`, `use.ShipUse.reaches`) measures reach to a ship block from the player's eyes
carried into plot space, so use, break, place, pick-block and every menu's "still valid" test accept a player on
board and refuse one far away. A placed block faces the way the player looks on board (the yaw is turned into plot
space for the use), lands in the plot and must stay within the ship's recorded size; the hull never grows. The helm of
an afloat ship cannot be broken or launched again. Drops from a ship block appear at the ship.

Since 0.1.0-beta.1 every afloat ship's record carries a `ship.crew.ShipCrew` (owner, up to 16 captains, up to 32
crew, as UUIDs only; `publicBoarding`, default on), a name (`ShipNames.clean`) and an `anchored` flag. The launcher
owns a new ship; a record without a crew (older ships, the gallery's) is unowned and permissive, and claimable.
Every permission question goes through the pure `ship.crew.CrewRules`, reached on the server through
`server.ShipAccess` (operators pass everything): the helm block (`server.ShipHelm`: right-click opens the launch
preview of a moored hull (sneak launches at once) or toggles the wheel afloat; sneak + empty hand opens the helm screen), the helm menu (`menu.HelmMenu`: every button and
`HelmEdit` re-checked against the open menu, reach and 8 actions/s), pilot input (`ShipPilots` re-checks the pilot
every 20 ticks), and the use hooks (`ServerPlayerGameModeMixin`: use, containers, break; `BlockItemMixin`: place).
Launch and claim respect Core's `ClaimChecks`. Steering is a six-step telegraph (`ship.motion.Throttle`, stepped by
taps in `ship.motion.Conn`, which also holds the anchor: anchored after launch, when the pilot leaves and by the
helm button, braking to rest first; an anchored ship ignores input and its pose is locked). The pilot gets the
`PilotHud` panel (`client.PilotPanel`, reserved in Core's notification corner) and one-shot `ShipNotice`s
(`NeroNotifications.post`). The ship store is the one player-keyed store: `data.ShipData` registers its eraser
(erased owner → unowned, lists and name cleared; then `backupNow`) and exporter, and `/neroships privacy export`
is open to every player. Mooring deletes the record, crew and name with it. Who is at the wheel, tracking and who is
aboard are session memory.

The launch preview (0.1.0-beta.14) surveys a moored hull without touching it. `server.LaunchPreviews` holds one preview
per player in session memory (helm, `ship.hull.HullOptions`: cut cells, trimmed bounds, bow turns), re-surveys on a
block change near it (`LevelMixin`) or an action (8/s), and ends it on launch, cancel, 32 blocks, ten idle minutes, a
dimension change, logout, erasure and server stop. `server.LaunchSurvey` is the read-only report (what sails as
`CellRuns`, marks, weight, draft, water under the keel, blockers and warnings with their fix), sent to that player as
`LaunchView`; `PreviewAction` comes back and is validated against the sender's own preview. Launch surveys again and
refuses when the hull is not the one last shown. `ShipTransfer.launch(level, helm, options, ...)` applies the same
options, so preview and launch scan alike, and refuses to split a two-part block (`ship.transfer.HullPairs`). Cuts are
sneak-uses with an empty main hand, taken in `ServerPlayerGameModeMixin`. A new blocker or warning goes in
`LaunchSurvey` with a lang line that names the fix.

Berths (0.1.0-beta.16): a Berth Marker (`block.BerthMarkerBlock`, facing out over the water) holds a
`ship.berth.BerthPlan` (lie, length, beam, gap) and one cleaned name (`BerthMarkerBlockEntity`, world data, no player
id), set on its screen (`menu.BerthMenu`, land claims through `Nameplates.mayLetter`). `server.Berths` knows the markers
of loaded chunks only and never loads one. Within 48 blocks the pilot is sent a `BerthGuide` (state, the ship's place,
the way to it). `server.ShipSailing.dock` takes over when the telegraph is at Stop within `ship.berth.Docking`'s capture
limits of a free berth and the ship has been under way since she last docked: each step passes `MoveRule`, a steering
key gives the ship back, 40 ticks without moving give up, and arrival is exact, anchors and records `first_docking`.

Routes (0.1.0-beta.17): a ship keeps one `ship.voyage.Voyage` (home berth, up to eight `Stop`s, the course, the calls of
the current round) in `ShipStore`'s side map `voyages`, not on `ShipRecord`; it goes with the record, when the owner's
data is erased, and is in the owner's export. `server.Voyages` is the one place that changes it: from the helm screen's
Route page (`HelmEdit` ops, `mayPilot`), where a berth is saved only while the ship lies in it, and on docking
(`arrived`: the course moves on; a full round of two stops or more records `route_completed`). The Route page gets
distances and bearings, never positions, and only for the ship's own people (`maySee`). Berth names and positions are
never logged and never reach the link module.

Ferries (0.1.0-beta.18): a ship keeps one `ship.voyage.Ferry` (open, fare, the company that collects) in `ShipStore`'s side map `ferries`, with the
same life as its voyage. `server.Ferries` is the one place that changes it (helm screen's Ferry page, `HelmEdit`
`FERRY_OPEN`/`FERRY_FARE`, `mayManage`) and it runs only for an owned ship with public boarding and two stops. A visitor
takes a ticket at the Ticket Box (first use shows the price, a second at the same price takes it: `TicketBook`, session
memory); the fare is paid through Core's `CurrencyApi.transfer` only when the ship docks at the ticket's stop with the
holder aboard (`DeckRule.onBoard`, lenient by `BOARD_LIFT` because the client carries its own player). No provider means
free. Never charge without a ticket at that price, and never tell the owner who travelled: counts and a sum only.
The owner may send the fares to a company through Core's `economy.Businesses` (`HelmEdit.FERRY_PAYEE`, the owner alone, not
operators). Only the account is stored; the company's name is shown to the owner only and never logged.

Cargo (0.1.0-beta.19): each `Stop` of a voyage carries a `CargoOrder` (none, load, unload), changed on the Route page
(`HelmEdit.STOP_CARGO`, `mayPilot`). On docking, or on a new order while she lies there, `server.CargoHoists` starts one
job for the ship with the Cargo Hoists that serve the berth (`ship.cargo.HoistRules`) on land the one who brought her in
may use. A lift every 20 ticks moves up to `cargoHoistRate` items per hoist between the containers beside it and the
ship's holds (block tag `neroships:cargo_holds`, never a chest); unloading may also go into a NeroLogistics network
(`compat.nerologistics`, `isModLoaded` plus one bridge class guarded against `LinkageError`). Always put down before taking away, in one
tick. Jobs are session memory with no player in them.

Airships (0.1.0-beta.20): a ship with Lift Drives aboard (`LiftDriveBlock`, Core energy or `neroships:lift_fuel`) flies.
`ship.motion.Flight` (pure) holds the rules and `server.ShipFlight` applies them each sailing tick; `ShipStore` keeps
only a phase per ship (`flying`: AIRBORNE or LANDED; absent = on the water) and `ShipRecord.waterline` is NaN off the
water. Jump climbs and sprint descends (`Steering.STOP` / `DESCEND`, stripped from the telegraph's flags when drives are
aboard). Drives hold `liftPerDrive` tonnes each and burn `liftEnergyRate` per tonne. Out of energy or overloaded she
SINKS slowly and stays steerable, never falls. In the air `MoveRule` runs without a water test; mooring is refused; a
ship whose chunk is not loaded waits and burns nothing. Landing needs half the keel layer on solid ground.

Tower berths (0.1.0-beta.21): `BerthPlan.tower` makes a marker a berth for airships in the air; `Berth.Place` then has a
height (the deck the helm stands on level with the marker's floor, `Place.tower()`). `Berths` guides an airborne ship only
to towers and any other only to water berths. `Docking` moves the height first, then eases in (`CAPTURE_RISE`), and a
climb or descend key gives the ship back. `ShipFlight.towered`: anchored in a tower berth she burns nothing and never
sinks; it is looked at every 20 ticks and still holds while the marker's chunk is not loaded.

Starships (0.1.0-beta.22): an airship with Star Drives aboard (`StarDriveBlock`, `DriveBlock` shared with the Lift Drive)
leaves for another world from the helm screen's Star Chart (`HelmEdit.STAR_GO` / `STAR_STAY`, `mayPilot`). Pure rules in
`ship.star` (`StarRules`: cost, how far to climb, where to come out; `StarWorld`: one destination). `server.StarTravel`
holds the countdowns (session memory, no player), loads the far side with a portal ticket that lapses, finds room and calls
`ShipTransfer.journey`: a third journalled transfer (`ShipLifecycle.JOURNEYING`, copy to a plot in the other dimension, then
clear), which recovery completes or rolls back like a launch. People and things aboard are teleported once the ship is
over. Destinations: the Overworld, and through `compat.nerospace` the planets the one at the helm has visited
(`starVisitedWorldsOnly`) and the stations they own; checked again on the order, never stored or logged.
`ShipTracking` forgets and re-sends a ship whose plot changed. After a change here run `starship_visits_another_world` and
`StarJourneyClientGameTest`.

Star Chart and routes across worlds (0.1.0-beta.24): `ship.star.StarChart` (pure) joins Nerospace's system chart (Core's
`MapLayerRegistry.system`, as the viewer) with `StarTravel.places` into the bodies `HelmStars` carries: other players'
stations are left out, a body without a key cannot be set off for. `client.StarChartLayout` (pure) places them,
`client.StarBodyButton` draws and picks them. The Chart Table opens it (`Fittings.chart`, `Voyages.maySee`). A `Stop` in
another world is shown by the world's name only; `StarTravel.choices` brings the ship out over the berth she has a course
for. The course still moves on only on docking.

A player aboard when a ship is first sent to them gets a `ship.deck.DeckHold` (pure; `server.DeckPlaces`, kept by
`ShipTracking`): they are put back at their place on her while they fall through a deck their client does not have yet.

Colony freight (0.1.0-beta.25): `server.ShipFreight` is the carrier `neroships:ship` in Core's freight contract, used by
NeroColonies' trade lanes. It quotes `NEXT_CARRIER` when a ship open to visitors has a saved berth (`Voyage.berths`: home
and stops) in both places; nothing loads a chunk. `ship.freight.FreightLedger` (pure over Core's `FreightHold`) loads
waiting goods when she docks (or lies there with someone at the wheel), delivers them when she docks at the other end, and
once a second sends back what can't arrive: ship moored or erased, berth off her route, seven days aboard, five minutes
waiting with no ship. `ship.storage.FreightStore` (`neroships:freight`, a second `SavedData`) is world data: the carrier is
the ship's number, never put a player in it. Freight takes no hold slots and weighs nothing. Settings `colonyFreight` and
`colonyFreightPerShip`.

Dangerous seas (0.2.0). Pure rules in `ship.damage`, `ship.combat` (`CombatRules.mayDamage` is the one rule on who may
harm a ship, `DangerRules`, `Helmsman`, `Aim`, `Grapple`, `Leap`, `GrasperRules`, `WyrmRules`, `Swim`, `PirateKind`) and
`ship.motion.HullContact`; the world side in `server`:
- **State.** `SeaLife` per ship (peaceful, `HullDamage`, `PirateState`) in `ShipStore`'s side map `seas`, with the world
  totals `pirates_sent` / `pirates_beaten`. World data only. Who fought, fired or is hunted is session memory with an
  eraser (`Pirates.forget`, `SeaMonsters.forget`), and is never logged, sent or shown.
- **Damage.** `ShipCombat.strike` after `ShipCombat.mayDamage`, always both. A block is never removed: a holed one is
  `Flooding.HOLE` in the hull grid until `ShipCombat.mend`. `HullMarks` sends the marks, `client.ShipDamage` draws them.
  A shot never changes a block of the world, and unowned or gallery ships take no harm.
- **Living wood** (block tag `neroland:living_wood`, Core's, may be empty). `ship.damage.LivingHull` (pure) heals one step of one
  mark every 600 ticks, from `ShipCombat.tick`, never in a fight and never a hole of more than four blocks. The GameTest
  `living_wood_heals` covers it.
- **Guns.** `Guns` loads, aims (in the ship's space) and fires; `CannonShotEntity` flies, unsaved; `ShotHits` finds what
  it hits in every ship's plot. `Grapples` holds the lines (session memory), `Salvage` works the winch, `ShipContact`
  keeps hulls apart.
- **Danger.** `Dangers` counts the way a piloted ship makes over open ocean and sends `SeaMonsters` or `Pirates` after a
  warning; `Dangers.open` is where the sea is safe. Every way to opt out goes through `ShipCombat.dangerous` / `mayDamage`.
- **Pirates.** `Pirates` builds a `command.fixture.PirateShip` straight into a plot (`Coming` waits for its chunks), steers
  her through `ShipSailing` with `Helmsman` and counts her crew (`entity.Corsair`, the number of its ship saved). While
  she is hostile `ShipAccess` refuses everybody; `Pirates.claimed` makes her an ordinary ship. Her hold lies under the
  waterline on purpose, so that she can be sunk.
- **Creatures.** The server moves `entity.SeaMonster`s a step a tick, through loaded chunks only. Their models, textures and
  rigs come from `tools/gen_sea_art.py` (`--check`; edit the Python); `tools/preview_sea_models.py` draws them.
- After a change run the GameTests `SeaMonsterTests` and `PirateTests` and `:fabric:26.4.1:captureSeas`, which meets
  every danger on the real client and writes pictures to `build/seas-capture/`.

The content set (121 blocks, 12 items) is defined once in `tools/content/design.py`; `tools/gen_textures.py` and
`tools/gen_resources.py` write every model, texture, blockstate, loot table, recipe, unlock, tag and the English
fragment `tools/lang/content.en_us.json` (merged into `en_us.json`; never hand-edit generated files) and the
`tools/content/manifest.json` that `registry.ContentTable` mirrors (`ContentTableTest` and `AssetCompletenessTest`
fail on any drift). `ModBlocks`/`ModItems` register from the table by archetype; helms are found by the block tag
`neroships:helms` (`ShipHelmBlock.isHelm`). Behaviour aboard follows the ship's rules: any bed aboard an
afloat ship, vanilla's and other mods' included, is slept in by vanilla's rules asked at the ship (`server.BedSleep`, from `BedBlockMixin`; the respawn point stays), the sleeper
keeps the plot position as their bed and is put at the ship on both sides every tick (`deck.SleepAboard`), and mooring or
launching wakes them; seats work afloat (`ship.deck.SeatRules`: the seat entity is carried with the ship, follows it
on the client and is set down on the moored deck). Another mod's seat is an entity made at its block in the plot:
`server.SeatsAboard` (from `EntityMixin`) takes it to the ship when somebody mounts it and keeps it there, clients
do the same from the `SeatAboard` payload (`client.ClientSeats`), and whoever gets off any seat is put on the deck
(`deck.SeatCarry`). Keep this general: never name another mod's block or entity. The capstan and the Anchor block (`server.Fittings.anchor`)
anchor/weigh through `server.ShipHelm` behind `mayPilot`; instruments answer in notices and never show a coordinate;
sounds aboard play at the ship's world position (the bell, harbour bell, fog horn and signal cannon rest on a
scheduled tick; the whistle on the item cooldown); a funnel smokes and a propeller turns (`ship.fitting.PropellerSpin`,
the `frame` state drawn by `ShipRenderer`) on a ship under way. Name plates (Pier Nameboard, Ship Plaque;
`block.NameplateBlockEntity`, one cleaned line of at most 24 characters, no player id) are lettered from a named item
and cleared by a sneak-use (`block.Nameplates`: land claims, or `mayEdit` aboard); a plaque on an afloat ship shows the
ship's name, which reaches the client in `ShipName`. `client.render.NameplateRenderer` draws the text (culled at 16
blocks); below 1.21.9 it goes through the shims in `client.render.compat`. The Captain's Log lists the reader's own
afloat ships (`ship.fitting.LogLines`), never a position.

Multi-deck hulls, weight and heave: large hulls go to v2 plots (`PlotLayout.V2`: 10x10 chunks on an 11-chunk stride,
96 tall, every hull chunk force-loaded; older records keep v1) and move a slice at a time
(`ship.transfer.TransferSlices`, `transferBlocksPerTick`, one job at a time, blocks locked while it runs, every slice
journalled so recovery stays exact). `server.ShipBuoyancy` weighs each afloat ship from its plot (blocks by the
`neroships:mass/*` block tags, generated from `tools/content/design.py` (every NeroShips block has a class; wood,
canvas and rope light, brass and steel heavy; `MassTagsTest`), through `ship.buoyancy.ShipMass`, plus 0.02 t per filled container slot, times
`massMultiplier`), recounted at most once a second after a change (`LevelMixin`, `BlockEntityMixin`). Its draft is
the depth at which the hull's submerged volume holds its mass (`Hydrostatics`, eased 0.02 a tick, overloaded when
mass exceeds the whole hull's capacity), its handling scales with `Handling` (f = 40 / max(m, 40): speed f^1/4, at
least 0.35, halved when overloaded; acceleration sqrt f; turn cbrt f), and it floats at `Waterline` minus its draft
while `Heave` raises the presented pose by a small, slow swell (`shipBobbing`). The move test needs water down to
draft plus `keelClearance` and tests the hull deck by deck (`MoveRule.Hull` segments). Clients get `ShipBuoy`
(protocol 5), apply the same heave, and draw a wake behind a ship under way. The helm screen and pilot panel show
weight, draft and an overload warning. The gallery adds a fleet basin of three multi-deck ships built from NeroShips blocks
the holed launch and an airship docked at a tower (`command.GalleryFleet`, `GalleryFleetLayout`, `command.fixture`).

Watertight hulls and flooding: the pure `ship.buoyancy.Flooding` reads a ship as a grid of EMPTY, OPEN and TIGHT cells
(`deck.HullWater`: air; a full collision cube or a closed block in the generated tag `neroships:watertight` is tight;
anything else open). A column's hull is every cell at or above its lowest tight block. Water reaches a hull cell only
from outside through submerged non-tight cells (breached); every other hull cell is dry. Water comes in at `floodRate`
(0.05) per opening (at most 16), up to the breached volume below the waterline, weighs a tonne a block and is added
to the mass; a ship founders when swamped (the water aboard level with the sea) or overloaded with water aboard, sinks
0.01 a tick while `MoveRule` finds the lowered pose clear (`ShipBuoyancy.sink`, called from the sailing tick, which
then ignores steering), holds while still filling, and rises 0.01 a tick once the breach is closed and the water
drained (0.01 a tick). `ShipRecord` carries `flood` and `sunk` (written at most once a second and on server stop;
mooring deletes them with the record). Each cell's class (OUTSIDE, SOLID, DRY, WET) rides on `ShipBodies.Body`; the
`LevelMixin` answers no fluid at a world block in a DRY cell (`ShipBodies.dryAt`) except during the server's own fluid
ticks (`ServerLevelMixin`), so entities and the camera see a dry hold while world water spreads as without the ship.
The client draws a water mask over dry columns at the waterline (`client.ShipWater`, vanilla's boat technique) and the
flood water standing in breached cells; `ShipBuoy` carries the surface, local waterline, flood and flags. Notices
(`neroships.notice.leaking`, `.sinking`), the helm screen and the pilot panel warn; `shipFlooding` turns inflow off.

0.1.0-beta.15 adds `demo/NeroShipsDemoModule`, the exhibit for Core's Nero Mods Demo world (`>=26.3` only): the gallery's
`Coaster` fixture moored in a walled basin, with at least one block of water between it and the walls so the hull scan
takes in the ship alone, and four stops of helms, harbour blocks, deck gear and rigging. It launches nothing and stores no
owner. After a change to a fixture, the launch rules or a content block, check it with `:fabric:26.4.1:captureDemo` (shots
in `fabric/src/gametest/resources/demo_shots.json`, images in `art/demo/`).

## Repository layout

| Path | What lives there |
|------|------------------|
| `common/src/main/java/za/co/neroland/neroships/` | Loader-agnostic code (vanilla + Core APIs only, no loader imports) |
| `common/src/main/resources/` | Shared assets, lang, `neroships-common.mixins.json`, `META-INF/accesstransformer.cfg`, `pack.mcmeta`, mod-list logo |
| `common/src/test/java/` | Plain-JVM JUnit 5 tests (wired into the NeoForge cell) |
| `fabric/`, `forge/`, `neoforge/` | One branch per loader: entry points, `PlatformInfo` implementation, manifest templates |
| `fabric/src/main/resources/neroships.accesswidener` | Fabric access widener (header only for now) |
| `neoforge/src/gametest/` | Server GameTests, dev-only mod `neroships_gametest` (never packaged) |
| `neoforge/src/gametest/.../ShipTransferTests` | Launch/moor conservation through four headings, blocked mooring, journal recovery at every phase (structure `workboat_bay`) |
| `neoforge/src/gametest/.../ShipSailingTests` | A piloted workboat, anchor weighed and telegraph at full ahead, sails east under the server tick, stops at a wall, then moors with every block and item (structure `sailing_basin`: water three deep, a stone wall at x 22) |
| `neoforge/src/gametest/.../ShipDeckTests` | Two armour stands on a workboat (one standing, one dropped onto the deck) sail ahead and turn with it, stay at their ship-local places, and are set down on the moored deck (structure `sailing_basin`) |
| `neoforge/src/gametest/.../ShipSleepTests` | At night, a player sleeps in a hammock on a workboat afloat, stays in it every tick while the ship sails and turns, keeps their respawn point, wakes on the deck with the hammock free, and is woken by mooring (structure `sailing_basin`, environment `night`) |
| `neoforge/src/gametest/.../ShipFurnitureTests` | `beds_and_seats_aboard` (vanilla only): a vanilla bed slept in and a foreign seat ridden under way, both off onto the deck. `nerodecor_rooms_aboard` and `nerodecor_rooms_stay_whole`: NeroDecor's seats, beds and storage aboard, and its two-block pieces through launch and mooring in four headings; both pass at once without NeroDecor, so put its jar in the run's `mods` folder (structure `sailing_basin` or `workboat_bay`, environment `night_rooms`, its own batch) |
| `neoforge/src/gametest/.../ShipUseTests` | On a workboat moved and turned 60 degrees, a player on deck reaches and opens the chest (the menu stays valid until the ship moves away), pulls the lever, places a furnace that faces the way they look on board, is refused a block outside the ship's size and breaking the helm, and breaks the placed furnace; a far player reaches nothing; the afloat helm does not launch again; a captain's chair set aboard seats the player afloat (structure `sailing_basin`) |
| `neoforge/src/gametest/.../ShipCrewTests` | Roles against the real server: the owner takes the wheel, weighs, sails and anchors (an anchored ship ignores the telegraph); a stranger aboard is refused the wheel, anchor (also the Anchor block), moor, claim, break and the chest; crew open the chest but not the wheel, and a captain takes it (structure `sailing_basin`) |
| `neoforge/src/gametest/.../GalleryTests` | `/neroships gallery` builds the harbour and the content wall (every block, every item framed), launches and turns its ship, then launches the three fleet ships (afloat, heavier ones deeper) and the holed launch (taking on water); `clear` removes the fleet, moors the workboat back and leaves the whole footprint empty with no labels, frames or drops (structure `gallery_yard`, empty 126x39x53, origin 40 11 50; environment `sliced_transfers`) |
| `neoforge/src/gametest/.../ContentTests` | Every block placed through its own item by a mock player (wall fittings on a support), facing rules, door and hammock halves, the helm tag; then the seat, the cargo crate (menu, comparator, contents dropped), the bell's cooldown, the signal lamp by use and redstone, the harbour light, the sail (furl, unfurl, dye), the pennant dye, the door, the instruments, the sea chest, the signal cannon and fog horn cooldowns, the pier nameboard lettered and cleared, the sextant and the tar bucket's remainder (structure `content_yard`: a 25x25 stone floor) |
| `neoforge/src/gametest/.../ShipFleetTests` | A two-deck coaster launched in slices over several ticks into a v2 plot spanning chunks, sailed across a chunk border and moored with every block and item; a ballasted coaster floats deeper than a light one by its weight; launch and moor stopped mid-copy, mid-clear and after clear recover exactly (structure `fleet_yard`, flooded in code; environment `sliced_transfers`, which runs these one batch at a time) |
| `neoforge/src/gametest/.../ShipFlightTests` | A workboat with a Lift Drive takes off, hovers, crosses the basin's wall and settles on the water; lands exactly on stone, burns nothing there, takes off, runs dry and sinks slowly while turning; moors with every block and item; an airship docks at a tower in the air, exactly in place, and burns nothing there; `starship_visits_another_world`: a workboat with a Star Drive goes to another dimension with every block and item, is rolled back or completed after a stop at each journal phase, and moors whole (structure `sailing_basin`) |
| `neoforge/src/gametest/.../ShipFloodTests` | The whole launch floats with its hold below the waterline, takes no water and world water where its hold lies answers as no fluid; the holed launch takes on water, floats deeper, its hold turns wet, it founders and rests on the floor, then moors (structure `fleet_yard`, flooded in code; environment `sliced_transfers`) |
| `neoforge/src/gametest/.../ShipBerthTests` | A workboat sails off, stops near a Berth Marker's berth, docks exactly in place and lies at anchor; the course moves on, the berth becomes her home, a passenger with a ticket pays the owner and one who left does not, and mooring forgets the route (structure `sailing_basin`) |
| `neoforge/src/gametest/.../ShipCargoTests` | A workboat docks with a load order: a redstone signal holds the hoist, then the barrel's goods and nothing else end up in her crate; a new order puts them back ashore, and her chest is never touched (structure `sailing_basin`) |
| `neoforge/src/gametest/.../ShipFreightTests` | Core's `FreightConformance` on the ship carrier; a workboat with freight aboard docks: it arrives and comes out exactly once, waiting goods come aboard, and mooring her sends them back (structure `sailing_basin`) |
| `neoforge/src/gametest/.../LaunchPreviewTests` | The preview's report on a workboat joined to a pier with a second helm, the cut and turned bow it launches with, and a trimmed side that would split a door (structure `sailing_basin`) |
| `neoforge/src/gametest/.../Steps` | The step driver the long GameTests use (one check a tick over `onEachTick`, cleanup on success or failure) |
| `fabric/src/gametest/` | Client game tests, dev-only mod `neroships_clientgametest` (never packaged): the start-up smoke test with the launch preview (from helm to ship afloat at the gallery's pier), `SleepAboardClientGameTest` (the client's sleeper stays in the hammock of a moving ship, turned with it, and wakes on deck; then sits on a foreign seat under way and gets off on deck), `StarJourneyClientGameTest` (to another world and back on the Star Chart, the player still on deck) and the gallery capture |
| `tools/` | `ecj.prefs` (analyzer settings), `gen_logo.py` (family logo), `content/` (`design.py`, `models.py`, the manifest), `gen_textures.py`, `gen_resources.py`, `gen_colony_blueprints.py` (the NeroColonies Harbour, `--check`), the Gradle MCP server |
| `art/` | Logo outputs (the block-built ship emblem, from `tools/gen_logo.py`) and the website / CurseForge descriptions |
| `wiki/` | Player-facing wiki pages, published to the public GitHub wiki |

Common packages so far:

| Package | What lives there |
|---------|------------------|
| (root) | `NeroShipsCommon`: `MOD_ID`, `LOGGER`, the numbered `init()` |
| `platform` | `PlatformInfo` (loader facts), `NetworkPlatform` (per-loader payload send) and `Services` (resolved once during init) |
| `network` | `ShipNetwork` (channel `neroships:main`, protocol 18, payloads declared once, loaders register them), `ShipPayloads` (clientbound `ShipTrack`, `ShipMove`, `ShipForget`, `PilotState`, `PilotHud` (with `PilotFlight` for an airship), `ShipBuoy` (a ship's mass, draft and heave inputs, its water surface, local waterline, flood water and flooding/sinking flags), `ShipName` (a tracked ship's name, for plaques; sent on tracking and when it changes), `SeatAboard` (an entity ridden aboard and its place in the plot), `ShipNotice`, `HelmView`, `HelmRoute` (the Route page), `HelmFerry` (the Ferry page: counts, no player), `HelmStars` (the Star Chart), `LaunchView` and `LaunchViewEnd` (the launch preview), `BerthGuide` (a berth's outline, and how the pilot's ship lies against it); serverbound `ShipReady`, `PilotInput` (flags; `RELEASE` = leave the wheel), `HelmEdit`, `PreviewAction`), `ClientSink` (where clientbound payloads land; common code never touches client classes) |
| `config` | `NeroShipsConfig` (Core `ConfigSchema`, file `config/neroships.properties`: `telemetryEnabled`, and the server keys `plotOriginX`, `plotOriginZ`, `plotBaseY`, `shipTopSpeed`, `shipTurnRate`, `minWaterDepth`, `keelClearance`, `maxShipSpan`, `maxShipHeight`, `maxShipBlocks`, `transferBlocksPerTick`, `massMultiplier`, `shipBobbing`, `shipFlooding`, `floodRate`, `maxFerryFare`, `cargoHoistRate`, `colonyFreight`, `colonyFreightPerShip`, `liftPerDrive`, `liftEnergyRate`, `airshipCeiling`, `starEnergyPerTonne`, `starVisitedWorldsOnly`) |
| `telemetry` | `NeroShipsTelemetry` (opt-out Sentry, EU DSN), `SentryLogAppender`, `ForeignMixinFailure` |
| `registry` | `ModCreativeTab` (id `neroships`, title `itemGroup.neroships`, through Core's `RegistrationProvider`), `ContentTable` (pure: every block and item row, mirroring `tools/content/manifest.json`), `ModBlocks` and `ModItems` (registered from the table by archetype, in tab order), `ModBlockEntities` (`neroships:cargo`, shared by the cargo crate, barrel rack and sea chest; `neroships:nameplate`, the nameboard and plaque; `neroships:berth`, the Berth Marker; `neroships:hoist`, the Cargo Hoist, which saves nothing), `ModEntities` (`neroships:seat`), `ModTags` (`neroships:helms`) |
| `block` | `ShipHelmBlock` (facing = bow; use goes to `server.ShipHelm`; `isHelm` = the helm tag), `FittingBlock` (horizontal fittings: bow, player and wall facing rules, support, waterlogging) and `ShapedBlock` (plain), `FaceFittingBlock`, `ShipPillarBlock`, `GangwayBlock`, `VanillaShapes` (stairs, door, hatch, railing, ladder, porthole), `ShipLanternBlock`, `BuoyBlock`, `SailBlock` (column furl, dye), `PennantBlock`, `HammockBlock` (a `BedBlock`), `SeatBlock`, `CargoCrateBlock`/`CargoRackBlock` + `CargoBlockEntity` + `Cargo`, `ShipsBellBlock` (also the harbour bell) and `FogHornBlock`, `SignalCannonBlock`, `AnchorBlock`, `PropellerBlock` (`frame` 0..3), `NameboardBlock`/`PlaqueBlock` + `NameplateBlockEntity` + `Nameplates`, `SignalLampBlock`/`HarbourLightBlock` + `ToggleLights`, `FunnelBlock`, `InstrumentBlock` (binnacle, sounder, chart table, ticket box), `CapstanBlock`; helpers `ShipShapes`, `Waterlog`, `ShipWaterlogged` (the waterlogging interface the block classes implement: a row without the `waterlogged` property takes and gives no water), `Dyes`, `ShipBlockPlaces` (where a ship block is seen in the world) |
| `item` | `ShipBlockItem`, `ShipDoorItem`, `BuoyItem`, `ShipItem` (tooltips through `Tooltips`), `SextantItem` (bearing only), `CaptainsLogItem` (the reader's own afloat ships), `WhistleItem` |
| `entity` | `SeatEntity` (the invisible seat a chair or bench puts a player on; carried with an afloat ship and set down on mooring; renderer: vanilla `NoopRenderer`, registered per loader) |
| `ship.fitting` | Pure: `Soundings` (the depth sounder's count, bearings from a yaw), `NameplateText` (cleaning, length, text fit), `PropellerSpin` (spin frame from speed and time), `LogLines` (the captain's log's lines) |
| `menu` | `MenuOpener` (the only way a GUI opens), `ModMenus` (`neroships:helm`, `neroships:berth`), `HelmMenu` (the helm screen's server side: buttons, `edit`, the per-viewer `HelmView`; names resolved at build time, never stored), `BerthMenu` (the Berth Marker's screen: buttons re-checked, settings as data slots) |
| `data` | `ShipData` (Core `PlayerDataErasure` eraser + `PlayerDataExport` exporter over the ship store; `useDetachedForTest`) |
| `ship.crew` | Pure: `Role`, `ShipCrew` (owner/captains/crew/publicBoarding, caps, codec, `erase`, `claimedBy`), `CrewRules` (every permission), `ShipNames` (cleaning), `CrewExport` (a player's own ships as JSON, no other player's id) |
| `ship` | `ShipRecord` (id, dimension, plot layout version, index and origin, size, helm cell, pose, bow, lifecycle, crew, name, anchored, waterline, flood water, how far it has sunk), `ShipLifecycle` (LAUNCHING, AFLOAT, MOORING), `Heading`, `ShipBlocks` (Cell/BlockPos/Direction/Rotation adapters) |
| `ship.hull` | Pure: `Cell`, `HullProbe` (HULL/OUTSIDE/UNLOADED), `HullScanner` (face flood fill, `Limits` span / height / blocks from the server settings; `TOO_LARGE`, `TOO_TALL`; a failed scan tells what it reached and where it stopped), `HullOptions` (the preview's cuts, trims and bow turns over a probe), `CellRuns` (a hull as run lengths for the wire), `HullEdges` (a hull's crease edges, for the outline) |
| `ship.buoyancy` | Pure: `MassClass` (NONE 0, LIGHT 0.15, DEFAULT 0.4, MEDIUM 0.5, HEAVY 2, VERY_HEAVY 6 tonnes), `ShipMass` (blocks plus cargo slots), `Hydrostatics` (draft from the hull's columns, overload, easing), `Handling` (speed, acceleration and turn scales by mass), `Heave` (amplitude, period, phase of the swell), `Waterline` (median water surface around the keel), `Flooding` (the water grid, breach, inflow, flood level, swamping, sinking and each cell's water class) |
| `ship.pose` | Pure: `ShipPose` (position + yaw, clockwise degrees from the launch heading), `ShipTransform` (world to ship space and back for points, vectors and boxes; yaw only), `GridRotation` (cells through the four headings), `Point3`, `Box3` |
| `ship.storage` | `PlotLayout` (pure: v1 3x3-chunk plots on a 4-chunk stride; v2 10x10-chunk plots on an 11-chunk stride, 96 tall, from 4096 chunks south; 64 per row; `hullChunks`), `PlotChunks` (forces every hull chunk, waits for them to load, clears a plot), `ShipStore` (`SavedData`, `neroships:ships`, schema 2, via Core's `SavedDataRecovery`: records, the open journal entry, the gallery site; `mentions`/`erase`/`shipsOf` for player data), `FreightStore` (`SavedData`, `neroships:freight`: colony freight in care, no player) |
| `ship.transfer` | `JournalMachine` (pure: PREPARED, COPIED, CLEARED; rollback before CLEARED, completion after), `ShipJournal` (the entry: every block's from/to cell, states, prior state, block-entity tag), `BlockMoves` (flags `UPDATE_CLIENTS` + `UPDATE_SKIP_ALL_SIDEEFFECTS`, containers emptied first, neighbours settled once at the end), `LevelHullProbe`, `TransferSlices` (pure: the next slice of a sliced transfer and its tick count), `ShipTransfer` (launch, moor, setPose, recover; one sliced job at a time, `busy`) |
| `command` | `ShipCommands` (`/neroships privacy export` for every player; `moor`, `pilot [ship]`, `pilot release`, `debug pose`, `danger <kind>`, `gallery`, `gallery clear` at game master level), `GalleryLayout` (pure: the gallery harbour's floor plan, boat slots, labels), `GalleryCommands` (creative only: build replaces the footprint, launches and turns the second workboat; clear moors it back and wipes the footprint and every tagged entity), `GalleryContentLayout` (pure: the content wall, eight columns west of the basin; the footprint's west edge) + `GalleryContent` (builds it: walls, blocks, item frames, group labels), `Workboat` (the 11x5 fixture, also used by the GameTests), `GalleryFleetLayout` (pure: the fleet basin east and north of the harbour, three ship slots, labels), `GalleryFleet` (builds the basin and launches the fleet one after another; clear discards the fleet's ships and wipes the basin) |
| `command.fixture` | Pure: `ShipPlan` (a fixture as cells and parts, with its style; estimates weight and draft), `FixtureStyle` (each part's block by id and its mass class, per ship), `Coaster` (two decks, 21x7, brass), `TallShip` (three decks, masts, figurehead, pennant, 41x11), `Steamer` (four decks, plated topsides, funnel, 57x13), `Launch` (an open 13x7 boat with a cobblestone bottom, whole or holed below the waterline), `Airship` (15x7 under a wool envelope, two charged Lift Drives and a Star Drive); and `FixturePalette` (turns a style's ids into block states and builds a plan) |
| `ship.deck` | Pure: `DeckShapes` (the seam: collision boxes of a ship cell), `DeckGeometry` (a ship's block boxes in world space near a query box, as the box enclosing each turned box; the carry transform about the helm; yaw wrap), `DeckRule` (supported: a thin slab under the feet touches the ship; aboard: supported, or airborne within 3 blocks above the deck), `SeatRules` (seat heights, the rider's point on a seat block, the block under a seat point and the cells a client searches for it), `SleepRules` (where a sleeper lies, when a bed is of no known ship, the look on waking, how near monsters may be) |
| `deck` | `PilotHold` (the client's own player does not walk or jump while it steers), `ShipBodies` (per level, the afloat ships' transforms and bounds, refreshed each server tick and each client tick; `withShips` answers `EntityMixin`; each body carries its cells' water classes, and `dryAt` answers `LevelMixin`), `HullWater` (a block's flooding code: empty, open or tight), `LevelDeckShapes` (a plot chunk's collision shapes, never loads a chunk), `PlotCollisionContext` (the entity's context with its feet in plot space), `DeckCarry` (moves and turns one entity by a pose step), `SleepAboard` (both sides: puts a sleeper aboard at the ship, keeps them there each tick, wakes them onto the deck; answers `LivingEntityMixin`), `SeatCarry` (places another mod's seat at the ship; where its rider gets off) |
| `ship.use` | Pure: `PlotSpace` (world and plot space for points and yaw; in-hull and near-hull tests on the recorded size box), `ReachRule` (vanilla's block reach, from the eyes carried into plot space), `PickRule` (the look ray carried into plot space; the nearer of the ship and world hits wins), `PlaceRule` (a placement touching a ship must lie wholly within its size) |
| `use` | `ShipUse` (both sides: the reach rule for `PlayerMixin`, the plot-space yaw around `ItemStack.useOn`, the role refusals for use, containers, break and place, the placement and afloat-helm refusals, drops moved from the plot to the ship, the container-opener search box) |
| `ship.berth` | Pure: `Lie` (bow left, right, in or stern in), `BerthPlan` (lie, length, beam, gap, limits), `Berth` (a plan in the world: its rectangle, and where a ship of a given size and helm lies in it), `Docking` (offsets from a place, the capture limits, the next pose easing in), `BerthState` |
| `ship.cargo` | Pure: `HoistRules` (a hoist's reach of a berth, how often it lifts, when a handoff is over) |
| `compat.nerologistics` | `NeroLogisticsCompat` (the guarded façade: is there a network beside a hoist, insert into it) and `NeroLogisticsBridge` (the only class that names NeroLogistics) |
| `compat.nerospace` | `NerospaceCompat` (the guarded façade: a pilot's destinations, whether a world is the station void) and `NerospaceBridge` (the only class that names Nerospace; its public `api` package only) |
| `ship.star` | Pure: `StarRules`, `StarWorld` (key, dimension, name, airless, a station's middle) |
| `ship.freight` | Pure: `FreightRules` (which berths are in a place, which ship serves two places, the carrier note, limits), `FreightLedger` (loading, delivering and sending back over Core's `FreightHold`) |
| `ship.voyage` | Pure: `CargoOrder`, `Stop` (a saved berth: dimension, marker cell, name, cargo order), `Voyage` (home, stops, course, calls; `arrived` moves the course on), `Ferry` (open, fare, company account, what a ship lacks to run), with codecs; `TicketBook` (offers and tickets, memory only) |
| `ship.motion` | Pure: `Flight` (an airship's phases, orders, burn and landing rules), `Steering` (input flags, gentle acceleration/coast/brake, `stepToward` a telegraph speed, `advance` along the bow), `Throttle` (the six telegraph steps), `Conn` (one ship's bridge: telegraph by taps, held turn keys, the anchor), `Compass` (bearing and point), `MoveRule` (a pose is CLEAR, BLOCKED, SHALLOW or UNLOADED: turned unit boxes against collision boxes by separating axes, water depth under the lowest layer; `resolve` tries full, translate, rotate, slide X, slide Z), `MoveProbe` (the world seam), `TrackingRange` (view distance plus 8 blocks of hysteresis) |
| `server` | `ShipFreight` (colony freight: the Core provider, docking, the once-a-second sweep), `StarTravel` (journeys between worlds: the Star Chart, countdowns, room on the far side, bringing everyone over), `ShipFlight` (take-off, climb, descend, splash, landing, warnings, the panel's flight part), `LiftDrives` (fuel, lift and energy over a ship's drives), `CargoHoists` (the loaded hoists and each docked ship's handoff), `Voyages` (home berth and route: edits, the Route page's view, arrivals, the pilot's course), `Ferries` (the Ferry page, the Ticket Box, passengers aboard, fares on arrival), `Berths` (the loaded Berth Markers, the one a ship lies in, the berth a ship is near and its state, the guide), `ShipServer` (server started: journal recovery, then the afloat plots' chunk tickets; each tick: pilots, sailing, tracking; stopping: settle poses), `ShipPilots` (one pilot per ship, session only, input validated against the sender, 20/s, `mayPilot` re-checked every 20 ticks), `ShipSailing` (live poses and one `Conn` per ship, telegraph steering + `MoveRule` per tick, anchoring, pose written at rest and every 100 ticks, the pilot's `PilotHud` every 5 ticks), `ShipHelm` (the helm's actions: launch, wheel, anchor, weigh, moor, claim, rename, boarding), `ShipAccess` (the server face of `CrewRules`), `Fittings` (the binnacle, depth sounder, chart table and capstan; the sounder reads depth under the keel, water depth minus draft), `ShipNotices` (one-shot notices, overlay fallback), `ShipTracking` (who is sent which ship; the plot chunk is sent after the client's `ShipReady`; `receives` answers `ChunkMapMixin`), `LevelMoveProbe` (`getChunkNow` only), `ShipCarry` (non-player entities aboard, carried by each pose step and on mooring), `ServerShipBodies` (refreshes `ShipBodies` from the store and the live poses), `ShipBuoyancy` (each afloat ship's mass, draft, handling and heave from its plot, recounted at most once a second after a change; its flooding grid, breach, flood water and sinking, saved to the record; `restY`, `presented`, `sink`), `SeatsAboard` (seats of other mods ridden aboard, session memory), `BedSleep` (sleeping in any bed aboard: vanilla's bed rules asked at the ship, no respawn point; keeps sleepers with their ship; wakes them before a mooring or launch) |
| `fleet` | `BerthView` (a loaded berth marker for the map), `FleetView` (one afloat ship as the integrations see it: no position history, crew as `ShipCrew`), `FleetState`, `ShipHandles` (pure: 12-hex handle from the ship number and a per-server-start salt; the only ship reference any map, link or event payload carries), `FleetRules` (pure: role, visibility = owner, captains and crew only, course point), `ServerFleet` (views from `ShipStore`, `ShipSailing`, `ShipBuoyancy`, `ShipPilots`), `FleetWatch` (pure session watcher: milestones, link events, the anchor alert, the launch threshold; erasure-aware), `FleetIntegrations` (init step 7b: map layers, quest hooks, the eraser; server started/tick/stopping) |
| `map` | Core map API: `NeroShipsMapLayers` (`neroships:ships` MEMBERS markers with a `MapCard` on link section `ships`; `neroships:course` OWNER line for the player at the wheel; `neroships:route` MEMBERS markers and lines; `neroships:berths` PROXIMITY markers within 128 blocks), the `NeroShipsMapSource` seam and `ServerMapSource`; the anchor `MapAlert` is raised by `FleetIntegrations` to the owner only |
| `link` | NeroLink module (`USING-NEROLINK.md`, schema 1, registered last in a try/catch): `ShipLinkModule`, `ShipLinkSnapshots` (`ships`, `fleet_summary`; no position, dimension, UUID or name), `ShipLinkActions` (`anchor`: online, owner or captain, request-id dedup, 6/min), `ShipLinkEvents` (anchored, weighed, moored to the owner: handle + crew count), the `ShipLinkSource` seam and `ServerShipLinkSource` |
| `progression` | `ShipMilestones` (seventeen player record gates, written and never read for access), `LaunchThresholds` (pure; channel `neroships:ships_launched`, scope a dimension id), `QuestHooks` (the `hook/starter_rigging` gate: rigging to the player, then close) |
| `client` | Client only, reached from the loader client entries and the client mixins: `ShipClient` (the `ClientSink`, pilot keys → `PilotInput` on change, sneak = leave the wheel), `PilotPanel` (the pilot HUD layer, reserved in Core's notification corner), `ClientNotices`, `ClientHelm` + `HelmScreen` (the helm screen and its crew page; drawn flat by `HelmStyle` (flat `Button` subclass, switch row, chips, fitted text) on the grid and rules of the pure `HelmLayout`), `ClientShips` (tracked ships, expected plot chunks, pose interpolation plus heave, the client's `ShipBodies`, carrying the local player, the wake), `ClientSeats` (seats of other mods kept at their ship), `ShipRenderer` (blocks through `submitMovingBlock`, block entities through their renderers with a plot-space camera, the block outline at the ship's pose), `ShipMeshCache` (each ship's blocks tessellated once into a recorded mesh, replayed each frame through the ship's pose; rebuilt when the drawable blocks change, at most one ship a frame) over the pure `VertexStore` (the recorded vertices in flat arrays), `ShipWater` (the water mask over a ship's dry columns at the waterline and the flood water in its breached cells), `ShipPick` (the crosshair pick against nearby ships' plots; the hit carries the plot position), `ShipFunnels` (smoke from funnels on ships under way), `GalleryCaptureHarness` (client command `/nshipsgallery capture`: fixed screenshot pass over the gallery), `ShipSleepers` (keeps players asleep aboard in their hammocks each client tick; the ship yaw added to their body and view) |
| `client` (berths) | `ClientBerths` (the outlines and guide held, memory only), `BerthScreen`, `BerthLines` (pure: a berth's lines and colours, drawn by `PreviewRenderer`) |
| `client` (preview) | `ClientPreview` (the one open preview), `PreviewScreen` (the panel), `PreviewLines` (pure: outline, bow, waterline and mark patterns), `PreviewRenderer` (draws them through the level's line type) |
| `client.render` | `NameplateRenderer` (the nameboard and plaque text; culls at 16 blocks, blank plates and the back face), `compat` (render-state shims for lines below 1.21.9, as in NeroStorage) |
| `mixin` | `BedBlockMixin`, `BlockEntityMixin`, `BlockItemMixin`, `ChunkMapMixin`, `ContainerOpenersCounterMixin`, `EntityMixin`, `ItemStackMixin`, `LevelMixin`, `LivingEntityMixin`, `PlayerMixin`, `ServerGamePacketListenerImplMixin`, `ServerLevelMixin`, `ServerPlayerGameModeMixin`; `mixin.client`: `CameraMixin`, `ClientChunkCacheMixin`, `LevelRendererMixin`, `LivingEntityRenderStateMixin`, `LivingEntityRendererMixin`, `LocalPlayerMixin`, `LocalPlayerSleepMixin` (see "Mixins and access") |

## Build

NeroShips builds the same matrix as Neroland Core: `mc_versions` lists every line from 1.20 to 26.4.1; Fabric builds
all of them, NeoForge the lines with a `neo_version_<mc>` pin (1.20.2 on) and Forge the lines with a
`forge_version_<mc>` pin (all but 1.20.5): 60 cells. **NeoForge 26.4.1 is the development cell.** The Stonecutter
vcsVersion is 26.4.1 (`neroland.vcsVersion` in `gradle.properties`): the source stays in the 26.4.1 state, and older lines
use `//? if <26.x {` blocks, the `rename(...)` list in `stonecutter.gradle.kts` and `common/src/main/resources-<mc>/`
overlays (`resources-26.3/` holds the 26.3+ loot table format; the base copy is the older one, both written by
`tools/gen_resources.py`). Every line is ported: 1.20 to 1.20.6, the 1.21.x lines (1.21.1, 1.21.3, 1.21.4, 1.21.5,
1.21.8, 1.21.10, 1.21.11) and 26.1 to 26.4. Below 1.20.5 there is no block interaction range, so reach to a ship block
goes through redirects and the container and menu `stillValid` mixins instead (see "Mixins and access"); the
`compat.Legacy*` classes stand in for missing vanilla helpers and are compiled only on the lines that need them. On every line `ShipRenderer`
tessellates each ship's blocks once through the block renderer into a recorded ship-space mesh (`ShipMeshCache`, one
`VertexStore` per render type) and replays it each frame through the frame's pose: as submitted custom geometry on
1.21.9 and newer, into the level's buffers on 1.21.8 and older (no submission stage there). The mesh is rebuilt when the ship's drawable blocks are (a change aboard, a chunk, every 100 ticks for light), at most one ship a frame.
Block entities and propellers are still drawn every frame. Java 25 for
26.x, Java 21 for 1.20.5 to 1.21.x, Java 17 for 1.20 to 1.20.4. Mappings are the official Mojang names (26.x ships
de-obfuscated; the older Fabric lines are remapped and read `fabric/src/main/accesswidener/<mc>.accesswidener`).

Every build script is Kotlin DSL: `settings.gradle.kts`, `stonecutter.gradle.kts` (the real root script; there is no
root `build.gradle.kts`), `common/build.gradle.kts` and each loader's `build.gradle.kts`, which is the central script
for all of its nodes.

The scripts apply the `za.co.neroland.*` convention plugins from
[neroland-gradle](https://github.com/Neroland/neroland-gradle) (`settings`, `controller`, `neoforge`, `forge`, `fabric`)
and hold only what this mod does differently, through the `neroland { }` extension. Change shared build behaviour in
neroland-gradle, not here; plugin and loader-tool versions are pinned there.

Never run a plain `build`: the root `:fabric`, `:forge` and `:neoforge` projects are vestigial containers. Build
the cells explicitly:

```text
./gradlew :neoforge:26.4:build :fabric:26.4:build :forge:26.4:build \
          :neoforge:26.3:build :fabric:26.3:build :forge:26.3:build ...
./gradlew :fabric:26.4:ecjCheck
```

Every cell must build and `:fabric:26.4:ecjCheck` must pass at every gate. `ecjCheck` runs the Eclipse
analyzer with `tools/ecj.prefs` (the same settings VS Code uses) and fails only on errors. The unit tests in
`common/src/test/java` run as part of `:neoforge:26.4:build` (`:neoforge:26.4:test` alone). Server GameTests run with
`./gradlew :neoforge:26.4.1:runGameTestServer` (each test is a `test_function` registered in `NeroShipsGameTests` plus a
`test_instance` JSON); the client game test runs with `./gradlew :fabric:26.4.1:runClientGameTest` (opens a game
window). Neither is part of `build`.

Neroland Core is resolved from `mavenLocal()` or GitHub Packages; see [USING-CORE.md](USING-CORE.md).

## Mixins and access

The same twenty-two mixins on every loader, all in `neroships-common.mixins.json` (Mojang names, targets checked against
the 1.20 to 26.4.1 jars with full descriptors; `ContainerReachMixin` and `MenuReachMixin` carry hooks only below 1.20.5). There are no loader-specific mixins and no access transformer entries.
The Fabric access wideners open `BlockEntityType`'s constructor, which is private on 1.21.3 to 26.1.2 (1.21.1 uses its
builder; the per-line files are `fabric/src/main/accesswidener/<mc>.accesswidener`). Where a target
differs on an older line, the mixin carries a `//?` block: `EntityMixin` targets `collectColliders` below 26.2;
`ServerGamePacketListenerImplMixin` has no `forceSendPlayerSupportBlocks` hook below 26.3 (vanilla has no such resend
there); `ClientChunkCacheMixin` targets the older `replaceWithPacketData(int, int, FriendlyByteBuf, Map, Consumer)`
below 26.3, and the `replaceWithPacketData(int, int, FriendlyByteBuf, CompoundTag, Consumer)` heightmap tag form below
1.21.5; `LevelRendererMixin` targets `submitBlockEntities` and `renderBlockOutline` below 26.2, the heads of
`renderBlockEntities` and `renderBlockOutline(Camera, BufferSource, PoseStack, boolean)` below 1.21.9 (Forge adds a
`Frustum` and a partial tick there, so each has two injections in one `@Group` with `min = 1`), and on 1.21.1
the `popPush("blockentities")` call in `renderLevel` and `renderHitOutline`; `LocalPlayerMixin` targets
`GameRenderer.pick(Entity, double, double, float)` below 1.21.11; `ContainerOpenersCounterMixin` targets
`getPlayersWithContainerOpen(Level, BlockPos)` below 1.21.10; `PlayerMixin` targets `canFallAtLeast(double, double,
float)` below 1.21.5. Below 1.21 `EntityMixin` joins the ship shapes at the head of `collideBoundingBox(Entity, Vec3,
AABB, Level, List)`; `LevelRendererMixin` targets `renderLevel(float, long, boolean, Camera, ...)` on 1.20.5 and
1.20.6 and `renderLevel(PoseStack, float, long, boolean, Camera, ...)` below. Below 1.20.5 (no block interaction
range): `PlayerMixin` redirects `Level.noCollision` in `maybeBackOffFromEdge` (the sneak edge) instead of
`canFallAtLeast`, and has no reach hook; `ServerGamePacketListenerImplMixin` redirects the two distance tests in
`handleUseItemOn` and `ServerPlayerGameModeMixin` the one in `handleBlockBreakAction`, answering in range when
`ShipUse.reaches` (Forge and NeoForge call their own `Player.canReach(BlockPos, double)` there instead, so a `ModifyArg`
raises its padding for a ship block in reach; every one of these hooks has `require = 0`); `ContainerReachMixin` (`RandomizableContainerBlockEntity`, `AbstractFurnaceBlockEntity`,
`BrewingStandBlockEntity`) and `MenuReachMixin` (`AbstractContainerMenu.stillValid(ContainerLevelAccess, Player,
Block)`) turn a false `stillValid` true for a ship block in reach; `ContainerOpenersCounterMixin` targets
`getOpenCount(Level, BlockPos)`; `LocalPlayerMixin` targets the RETURN of `GameRenderer.pick(float)`. Below 1.20.2
`ChunkMapMixin` adds the delivered players to `getPlayers(ChunkPos, boolean)` (there is no `isChunkTracked`) and
`ClientChunkCacheMixin` targets `drop(int, int)`.

| Mixin | Side | Target | Why |
|-------|------|--------|-----|
| `mixin.ChunkMapMixin` | both (server logic) | `ChunkMap.isChunkTracked(ServerPlayer, int, int)` HEAD, cancellable | Answers true for a plot chunk `ShipTracking` has delivered to that player, so vanilla keeps sending its block, block-entity and light updates to them. |
| `mixin.EntityMixin` | both | `Entity.collectCollidersIgnoringWorldBorder(Entity, Level, List, AABB)` (static) RETURN, cancellable | Appends the turned block boxes of every ship near the query box (`ShipBodies.withShips`), so vanilla's own collide, step-up, ground and fall-damage logic treats a deck as ground. Skipped for a `ServerPlayer` on the server, whose movement the client simulates. `startRiding` takes a seat standing in a ship's plot to the ship first (`SeatsAboard.mount`), and `dismountTo` puts whoever gets off a seat aboard on the deck. |
| `mixin.BedBlockMixin` | both (server logic) | `AbstractBedBlock.useWithoutItem` HEAD, cancellable (`BedBlock` below 26.3, `use` below 1.20.5) | A bed aboard an afloat ship goes to `BedSleep.use`; vanilla would ask its rules in the plot. |
| `mixin.PlayerMixin` | both | `Player.canFallAtLeast(double, double, double)` HEAD, cancellable; `Player.isWithinBlockInteractionRange(BlockPos, double)` RETURN, cancellable; `Player.isImmobile()` RETURN, cancellable | Answers false over a ship block, so a sneaking player stops at a deck's edge. Answers immobile for the client's own player while it steers a ship (`deck.PilotHold`, installed by `ShipClient`), so the movement keys steer the ship and do not walk the player; the ship still carries them. When vanilla says a block is out of reach and it is an afloat ship's block, measures again from the eyes carried into plot space (`ShipUse.reaches`): the one reach rule behind use, break, pick-block and every menu's "still valid" test. |
| `mixin.ItemStackMixin` | both | `ItemStack.useOn(UseOnContext)` HEAD and RETURN | While an item is used on a ship block, the player's yaw is the plot-space yaw, so a placed block faces the way the player looks on board; restored on return. |
| `mixin.BlockItemMixin` | both | `BlockItem.place(BlockPlaceContext)` HEAD, cancellable | Refuses (FAIL, with an overlay message) a placement touching a ship whose cells (both halves of a door or tall plant, both of a bed) would not all lie within the ship's recorded size, or (on the server) on a ship where the player is not owner or captain. |
| `mixin.ServerPlayerGameModeMixin` | both (server logic) | `ServerPlayerGameMode.handleBlockBreakAction(BlockPos, ServerboundPlayerActionPacket.Action, Direction, int, int)` HEAD, cancellable; `ServerPlayerGameMode.useItemOn(ServerPlayer, Level, ItemStack, InteractionHand, BlockHitResult)` HEAD, cancellable | Refuses breaking the helm of an afloat ship, and breaking a ship block for a player who is not owner or captain (resends the block, notice). Refuses (FAIL) using a ship block the player's role does not allow: containers need a role, other blocks need a role or public boarding; the helm is exempt (it answers by itself). With a launch preview open, a sneak-use with an empty main hand cuts the block from the hull or puts it back. A use with a Tar Bucket or Core's Field Repair Kit on a marked hull mends it (`ShipCombat.mend`). |
| `mixin.ServerLevelMixin` | both (server logic) | `ServerLevel.addFreshEntity(Entity)` HEAD; `ServerLevel.tickFluid(BlockPos, Fluid)` HEAD and RETURN | Moves an item or experience orb spawned in a ship's plot to the matching place at the ship, its motion and yaw turned with it. Marks the server's own fluid ticks, during which `ShipBodies.dryAt` answers no, so world water spreads and settles under a ship as without it. |
| `mixin.ContainerOpenersCounterMixin` | both (server logic) | `ContainerOpenersCounter.getEntitiesWithContainerOpen(Level, BlockPos)` HEAD, cancellable | For a ship container, looks for its openers around the ship rather than around the plot, so an open chest aboard stays open. |
| `mixin.ServerGamePacketListenerImplMixin` | both (server logic) | `ServerGamePacketListenerImpl.noBlocksAround(Entity)` HEAD and `forceSendPlayerSupportBlocks()` HEAD, cancellable | A player standing on a ship is not flying (no floating kick), and is not treated as on ground with nothing below (vanilla logs the player's name and resends the blocks under them for that). |
| `mixin.ContainerReachMixin`, `mixin.MenuReachMixin` | both (server logic) | below 1.20.5 only: `stillValid(Player)` RETURN of three container block entities; `AbstractContainerMenu.stillValid(ContainerLevelAccess, Player, Block)` RETURN | Vanilla has no block interaction range there, so a menu aboard would close at once; a ship block within `ShipUse.reaches` stays valid. Empty mixins on 1.20.5 and newer. |
| `mixin.LevelMixin` | both | `Level.setBlock(BlockPos, BlockState, int, int)` RETURN; `Level.getFluidState(BlockPos)` RETURN, cancellable | Tells `ShipBodies.blockChanged` that a block changed, so a ship's weight is counted again (server) and its hull cache rebuilt (client) only when something aboard changed; returns at once for a position in no ship's plot. Tells `LaunchPreviews.blockChanged` too (server; returns at once with no preview open). Answers no fluid at a world block inside an afloat ship's dry hull cell (`ShipBodies.dryAt`), so nothing swims, drowns or sees water fog in a dry hold; one map read when no ship is afloat. |
| `mixin.LivingEntityMixin` | both | `LivingEntity.onClimbable()` RETURN, cancellable; `LivingEntity.setPosToBed(BlockPos)` and, from 26.3, `setPosToBed(double, BlockPos)` HEAD, cancellable; `LivingEntity.stopSleeping()` HEAD, cancellable | Where vanilla finds nothing to climb and the entity's feet are in an afloat ship's box, the ship cell there answers (`ShipBodies.plotCellAt`): a ladder or rope ladder aboard is climbed. Never loads a chunk. A sleeper whose bed is a ship's block is put at the ship instead of in the plot, and wakes on its deck (`SleepAboard`). |
| `mixin.BlockEntityMixin` | both | `BlockEntity.setChanged(Level, BlockPos, BlockState)` (static) HEAD | A container aboard changed: `ShipBuoyancy.blockEntityChanged` marks its ship's cargo to be counted again. |
| `mixin.client.ClientChunkCacheMixin` | client | `ClientChunkCache.replaceWithPacketData` (HEAD, and the out-of-range `Logger.warn` call, cancellable), `getChunk(int, int, ChunkStatus, boolean)` RETURN, `drop(ChunkPos)` HEAD | Keeps a plot chunk the client was told to expect (`ClientShips.expectsChunk`) in a side map when it is outside the view area, instead of dropping it; returns it from `getChunk`; unloads it on drop. Lights the unsent columns beside a plot as open sky, or hull sides on the plot's edge draw black. |
| `mixin.client.LevelRendererMixin` | client | `LevelRenderer.submitFeatures(LevelRenderState, SubmitNodeCollector, boolean)` HEAD; `LevelRenderer.submitBlockOutline(PoseStack, SubmitNodeCollector, LevelRenderState)` HEAD, cancellable | Submits every tracked ship's blocks and block entities at its interpolated pose (`ShipRenderer`); draws the outline of a targeted ship block at the ship's pose instead of in the plot. Also draws the launch preview (`PreviewRenderer`). |
| `mixin.client.LocalPlayerMixin` | client | `LocalPlayer.raycastHitResult(float, Entity)` RETURN, cancellable | Replaces the crosshair hit with a ship block's when it is nearer than the world's (`ShipPick`); the hit carries the plot position, so vanilla's use, break and place packets name the real block. |
| `mixin.client.LocalPlayerSleepMixin` | client | `LocalPlayer.sendPosition()` HEAD, cancellable | A player asleep aboard is moved with the ship on both sides, so the client reports no movement for them (the server refuses movement from a sleeper and would put them back). |
| `mixin.client.CameraMixin` | client | `Camera.alignWithEntity(float)` (26.1+; `setup(Level, Entity, boolean, boolean, float)` on 1.21.11, `setup(BlockGetter, ...)` below), redirect of `Direction.toYRot()` | A sleeper's view looks along the bed as its block faces in the plot; the ship's yaw is added. |
| `mixin.client.LivingEntityRendererMixin` | client | `LivingEntityRenderer.extractRenderState(LivingEntity, LivingEntityRenderState, float)` TAIL (1.21.2+); after the first `pushPose()` of `submit(LivingEntityRenderState, PoseStack, SubmitNodeCollector, CameraRenderState)` (`render(...)` below 1.21.9) | Draws a sleeper aboard turned by the ship's yaw. |
| `mixin.client.LivingEntityRenderStateMixin` | client | `LivingEntityRenderState` (adds a field) | Carries that yaw from the entity to its drawing; empty below 1.21.2. |

## Design rules

- **Ships are live blocks.** A ship is the blocks it was built from, drawn and collided at a moving position. It is
  never flattened into an entity model or an image, and its blocks keep their states and contents.
- **Yaw and heave only.** A ship turns about the vertical axis and rises and falls with its draft and a gentle bob.
  Never pitch or roll.
- **Steered, with weight and buoyancy rules, not a force simulation.** The server decides where a ship is each tick
  from its steering, scaled by its weight; its height comes from its draft, the bob and how far it has sunk. Water in
  a hull follows the `Flooding` rules (a whole hull is dry, a breach fills from outside), never a fluid simulation. There is no physical
  simulation of forces. Ships bump: a move that would push two hulls further into each other is refused, nothing more.
- **No native or physics library.** Plain Java, vanilla and Core only.
- **Transfers are journalled.** Write the journal entry (and save) before the first block moves, advance it only
  through `JournalMachine`, and keep the old copy until the new one is written. One transfer at a time.
- **A ship's position is location data.** In the world a ship is seen by players within range of it, like any
  build, and its pose is sent only to them. On a map, in the companion app or in any list it is shown only to the
  ship's owner and crew. It is never logged or put in telemetry, a push notification, a link payload or a
  threshold-event scope; the one located alert (anchored after the pilot left) goes to the owner's map alone.
- **Integrations are data or seams.** Map layers, the link module, record gates, the threshold channel, the
  NeroQuests chapter (`data/neroships/neroquests/`), trophies (`neroland_trophies/`) and the NeroColonies Harbour
  (`data/neroships/nerocolonies/`, generated by `tools/gen_colony_blueprints.py`, then checked with
  `python3 ../nerocolonies/tools/check_blueprints.py --mod neroships <that blueprints folder>`; edit the Python, never
  the JSON) need no sibling mod. Record gates are never read for access. The Harbour places no helm and no block
  with a block entity. A ship is referenced off-server only by its `ShipHandles` handle.

## Ground rules

- **POPIA/GDPR.** The ship store holds crew UUIDs and the owner's ship name for as long as a ship is afloat; it is
  erased through `data.ShipData` and exported by `/neroships privacy export` and Core's export. Any other store keeps the minimum, registers with
  Core's `PlayerDataErasure`, and lands with its export, retention and `PRIVACY.md` entry in the same change. Logs,
  telemetry, alerts and pushes carry no personal data: no UUIDs, names, coordinates or free text.
- **Neroland Core is the only hard dependency.** No sibling mod in any manifest and no reflection into a sibling.
  Sibling features are reached through Core's APIs and buses, optional tags (`"required": false`) and, only where
  nothing else works, `isModLoaded` plus a `compat/*` façade guarded against `LinkageError`.
- **Server-authoritative everything.** Steering, ownership, crew and every ship outcome resolve on the server.
  Never use nearest-player lookups for ownership or recipients. Every client-to-server payload is validated against
  the sender and rate-limited.
- **English only for new text**, and every string lives in the lang file. No datagen: JSON is hand-authored or
  produced by Python tools in `tools/`.

## Conventions

- **Block textures go through `tools/neroland_style.py`** (needs Pillow): `gen_textures.py` writes them with its `save_block`, and
  `--check` fails on an unfinished one. It keeps every pixel's colour and only changes shading, with one fixed
  tone curve for every texture. Left as painted: natural names (`caulked_planks`), see-through textures (portholes, bottle
  glass), `glow_*` and `steel_helm_screen`. Never run a hue change over a block. After a texture change, redraw the sheets with
  `tools/preview_models.py` (also `wiki/images/new-content-beta8.png`, with `--sheet`).
- **Core floor is derived, never hardcoded.** `nerolandcore_version_range: "[${nerolandcoreVersion},2.0)"` in the
  NeoForge and Forge builds, `">=${nerolandcore_version} <2.0.0"` in `fabric.mod.json`. Pin `nerolandcore_version`
  to a tagged Core release.
- **Every `SavedData` goes through Core's `SavedDataRecovery`.** A corrupt `.dat` must never become a repeating
  crash. Use Core's guard, never a local copy.
- **Player data routes through Core's `PlayerDataErasure`** (POPIA/GDPR): minimise it, set retention limits,
  support export, erasure and opt-out.
- **Own network channel `neroships:main`** (`network/ShipNetwork`); never add to Core's network registry. Each loader
  registers the declared payloads (`NeoForgeShipNetwork`, `ForgeShipNetwork`, `FabricShipNetwork`) and sends through
  `Services.NETWORK`. Every serverbound payload is validated against the sender and rate-limited.
- **Platform seam.** Loader facts come from `Services.PLATFORM`, resolved during init and never lazily on a tick
  path. Keep `common/` free of `net.neoforged.*`, `net.fabricmc.*` and `net.minecraftforge.*` imports.
- **Numbered init.** `NeroShipsCommon.init()` runs fixed, numbered steps; new work fills the reserved slot.
- **`MenuOpener` for every GUI** (`menu.MenuOpener`). Never call `Player#openMenu` directly.
- **On-screen notices go through Core's shared HUD notification stack** (`NeroNotifications.post`, `reserve` for a
  steady corner panel). Never add a toast or corner card of NeroShips' own.
- **Config through Core's `ConfigSchema`** (`config/neroships.properties`).
- **Opt-out Sentry telemetry** with no personal data. The DSN is a compile-time constant in `NeroShipsTelemetry` (the
  NeroShips EU project). Keep the placeholder guard so a fork that blanks the DSN stays silent.
- **Mixins and access.** `neroships-common.mixins.json` (common) and `neroships.mixins.json` (Fabric, empty) are
  wired in every manifest. A widened member goes in both `META-INF/accesstransformer.cfg` and
  `neroships.accesswidener`. Every mixin and widening is listed in "Mixins and access" below.
- **`publish.yml` rules.** Direct-curl CurseForge upload with `max-parallel: 1` and the 4-attempt 5xx retry loop, a
  narrow per-cell dependency cache and a per-cell timeout. The CurseForge project id is the `CURSEFORGE_PROJECT_ID`
  secret (project 1866415). Pushing a new `mod_version` to `main` publishes a release.
- **Own creative tab** (`registry/ModCreativeTab`, id `neroships`, title `itemGroup.neroships`). Never add items to
  Core's tab.
- **Gallery.** When the first block or item arrives, add an operator-only `/neroships gallery` (and `clear`) that
  shows it, and update the gallery in the same change as every later block, item or ship feature.
- **Never commit, tag or push.** Leave version control to the owner.
- **The wiki is public.** Everything under `wiki/` is published as is; keep private planning material out of it and
  out of the repository. `wiki.yml` runs a guard that fails on such references.
- **`CLAUDE.md` and `AGENTS.md` stay byte-identical.** Update `wiki/`, `CHANGELOG.md` and `PRIVACY.md` in the same
  change as the feature.

## Translation workflow

English is the source language for new and changed text. Community translations are intended to be contributed through Weblate; other-language translations are not required when implementing a feature. Preserve existing translations. This supersedes older instructions that require translating every change.
