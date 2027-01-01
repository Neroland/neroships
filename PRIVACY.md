# NeroShips privacy notice

NeroShips follows the Neroland family's privacy rules (POPIA and GDPR): store as little as possible, keep it no
longer than needed, and let every player export, erase and opt out.

## What NeroShips stores

### Ship records (world data with player ids)

NeroShips keeps its ships in one file, `data/neroships/ships.dat`, inside the world save and guarded by Neroland Core's
saved-data recovery (which keeps one backup copy). For each ship afloat it holds:

- the ship's number, dimension, where its blocks are kept in ship storage, its size, its position and heading, and
  whether it is at anchor;
- **its owner, captains and crew, as game account ids (UUIDs)**: never names, skins or anything else about the
  player. A ship lists at most 16 captains and 32 crew;
- whether visitors may use its blocks, and the **name its owner gave it** (up to 32 characters);
- its **home berth and route**, if its owner or a captain saved them: the dimension, position and name of at most nine
  berth markers, whether she loads or unloads cargo at each, which one it is heading for and which it has called at this round. No player id, and not who saved
  them. They are shown only to the ship's owner, captains and crew (on the helm screen as distances, on a map as
  places), never logged, and never sent to the companion app;
- whether its owner **runs it as a ferry, and the fare**: a switch and a number. Visitors aboard are shown the next
  stop's name and the fare. No passenger is ever stored. If the owner lets a company collect the fares, the company's
  account number is kept too, never its name. Only the owner is shown the choice, and passengers are not told.

For each ship it may also hold whether she **sails in peace**, the damage to her hull, and for a pirate ship her kind, how
many of her crew are left and how the fight stands, and in all how many pirate ships came and were beaten in the world.
None of that names a player. **Who fought** a monster or a pirate ship, who fired a shot and whom a pirate is after are
kept in memory only while the fight lasts, to credit the milestone, and are never saved, logged, sent or shown; erasing a
player's data takes them out of every fight.

It also holds the journal of a launch, mooring or journey between worlds in progress (the blocks being moved and their contents, and a copy
of the ship's record, cleared as soon as the transfer ends), and where the operator's gallery was built.

**Why**: to decide who may steer, anchor, moor, build on and use a ship (legitimate interest in running the game the
server's players chose to play; GDPR Art. 6(1)(f), POPIA s11(1)(f)).

**How long**: a ship's record, with its owner, lists, name, home berth, route and ferry settings, is deleted when the ship is moored. While a ship stays
afloat its record stays. If the server turns on Neroland Core's retention (`dataRetentionDays`), a player who has not
played for that long is erased as below.

**Names**: player names are looked up only to show the lists on the owner's helm screen, and the owner's name to the
players listed on the ship. They are never stored, logged or sent to anyone else.

### Colony freight (world data, no player id)

Goods a colony sends by ship are kept in a second file, `data/neroships/freight.dat`, guarded by Neroland Core's
saved-data recovery in the same way. For each shipment it holds the goods, the two places (dimension, position and
radius), when it left, its state and the number of the ship that carries it. It names no player and not who sent it. A
shipment is deleted when its goods are collected. When a ship is moored, or her route is erased with her owner's data,
the goods aboard go back to the colony that sent them. The one at the wheel is told only how many shipments were moved.
Nothing about freight is logged.

### Name plates (block data, no player id)

A Pier Nameboard or Ship Plaque keeps the one line of text a player lettered it with (from a renamed item, at most 24
characters, cleaned of formatting) with the block itself, in the world's chunk data, like a sign's text. It stores no
player id and no name of who lettered it. The text is sent to players who can see the block, like any block, and is
never logged or put in telemetry. It stays until someone clears it (sneak-use with an empty hand) or breaks the block;
because it is free text that is not tied to anyone, Neroland Core's erasure does not reach it, so do not letter a
plate with personal details.

A Berth Marker keeps its berth's name in the same way: one cleaned line, no player id, never logged. It is sent to the
person at the wheel of a ship near the berth, to a player using the marker and, with a map mod, to players within 128
blocks. A ship that saves the berth on its route keeps a copy of the name (see above). Break the marker to remove it.

A Ship Plaque on a ship afloat shows that ship's name, which is sent to the players who can see the ship (the same
players who are sent its blocks) and is not stored on the plaque.

### Export

- `/neroships privacy export` (any player) shows you, as JSON you can copy, every ship afloat that lists you: its
  number, your role, its dimension and position, its state and whether it is at anchor. If you own it, also its name,
  the visitors setting, its home berth and route with the cargo order for each berth, whether it runs as a ferry, its fare and the account of the company that collects it, and how many captains and crew it lists. Never another player's id or name.
- Neroland Core's data export includes the same section.

### Erasure

Neroland Core's data erasure (`/neroland data eraseme`, or an operator's erase) reaches NeroShips: you are taken off
every ship's lists, and every ship you owned loses its owner, its lists, its name, its home berth, its route and its ferry settings and becomes ownerless (anyone may
claim it). The ships themselves, being blocks other players may stand on, stay afloat. The backup copy is refreshed
straight after, so the erasure reaches it too.

### Kept in memory only

- **Who is at the wheel of a ship**, and the movement keys they hold: kept while they have the wheel, forgotten when
  they leave it, log out, die, change dimension or the server stops. Never saved, exported or logged.
- **Who is on board**: whether an entity or player stands on a ship is worked out each tick from where they are
  and forgotten straight away. Never saved or logged.
- **Which ships each online player is being sent**: kept while the player is near the ship and online, forgotten
  when they move away, change dimension, log out or the server stops. Never saved or logged.
- **An open launch preview**: which moored helm a player is previewing and the blocks and sides they left out. Shown to
  that player alone, and forgotten when they launch, cancel, walk away, change dimension or log out, after ten minutes
  without use, on data erasure and when the server stops. Never saved, exported or logged.
- **Ferry passengers and tickets**: who is aboard a running ferry, and for each ticket its holder, the ship, the stop, the
  price and the owner to be paid. A ticket goes when the ship docks at its stop, when the trip can no longer be made,
  when its holder logs out, on data erasure and when the server stops. The owner sees only counts and a sum, never who
  travelled. Never saved, exported or logged.
- **Cargo being loaded or unloaded**: the ship, the berth, the hoists at work and a count of items. No player. It goes
  when the work ends, when the ship leaves and when the server stops. Never saved, exported or logged.
- **A journey about to begin**: the ship, the world or station she leaves for and the seconds left. No player. It goes when
  she leaves, when it is called off and when the server stops. Which worlds and stations a player may go to is read from
  Nerospace each time the Star Chart is shown, sent to that player alone and not kept. Where a ship has been is not kept.
  Never saved, exported or logged.
- **A player's place on a deck** they are being sent, so they do not fall through it on a slow connection: kept for a few
  seconds until their game has the ship. Never saved, exported or logged.
- **Rate limits** for the launch preview, the helm screen, the wheel and the export command, and short-lived message cooldowns: kept
  per online player for a few seconds and never saved.

A ship's position and blocks are sent only to players in its dimension within their view distance of it, the same
players who would see any build there.

### Maps, the companion app, milestones and quests

None of these stores anything new.

- **Map layers** (Neroland Core's map API, read by a map mod such as NeroMaps): a ship's marker, with its name, state,
  heading and position, is shown only to its owner, captains and crew; the course ahead only to the player at its
  wheel; its home berth, route and next leg to its owner, captains and crew. An ownerless ship is shown to nobody.
  Berth markers in loaded chunks within 128 blocks of a player are shown to that player by name, without saying who set
  them. Markers carry a short handle that changes every server start, never a
  player id or name.
- **Anchor alert**: when a ship anchors after its pilot left the wheel, its owner alone gets a located alert on their
  map (for five minutes at most). The alert text is fixed; it names no player and no ship.
- **Companion app** (NeroLink): the same ships, to the same people, without any position or dimension; counts of
  captains and crew, never their ids or names. It shows the ship's hull damage and that she is under attack, never by
  whom. The owner is notified when their ship anchors, weighs anchor or is
  moored, with the ship's handle and a crew count only. To stop abuse, NeroShips keeps per player, in memory only and
  for at most five minutes, the times of their recent app requests and the request ids it has answered.
- **Milestones**: NeroShips opens Neroland Core player gates (for example "first launch") for the player concerned.
  Core stores, exports and erases them. The world's launch total is announced to other mods as a count, scoped to a
  dimension, never to a player or place.
- **Quests**: the Ship's Log quest chapter is data read by NeroQuests, which keeps its own progress; NeroShips'
  only part is giving the starter rigging when its hook gate opens, and closing the gate again.
- **Session memory for milestones**: how far each pilot has sailed this session, and which milestones were already
  credited this session, kept until the server stops.

All of this session memory is dropped for a player by Neroland Core's data erasure, together with the ship records
above.

### Fares

A fare is paid through Neroland Core's currency API, straight from the passenger's balance to the owner's, or to the
company the owner chose, when the ferry arrives. NeroShips keeps no record of it. The mod that provides the credits (NeroEconomy, for example) may list the
payment in both sides' transaction history under its own privacy rules.

### Logs, alerts and notifications

The server log records only a ship's number and its block count when it is launched or moored. It never records a
position, a ship's name, a player's name or a UUID, and neither do crash reports, app notifications or on-screen
notifications. The one located alert, the anchor alert above, carries its ship's position to that ship's owner's map
and nothing else.

## Crash reports (telemetry)

NeroShips can send anonymous crash reports about its own errors to Sentry (EU servers):

- It is on by default and you can turn it off: set `telemetryEnabled=false` in `config/neroships.properties`
  (takes effect on restart). This setting is yours; a server cannot change it.
- A report holds the stack trace, the NeroShips, Minecraft, loader, operating system and Java versions, and the
  ids and versions of your other installed mods.
- It never holds your IP address, username, UUID, position, world data or chat. File paths are scrubbed of your
  account name. Only errors from NeroShips code are sent, at most ten per session.
- NeroShips reports through its own Sentry client, never a shared one, so another mod's crash reporter cannot receive
  or silence NeroShips' reports.

## Contact

Questions or requests: <info@neroland.co.za>, or open an issue at <https://github.com/Neroland/neroships/issues>.
