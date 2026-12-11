# NeroShips privacy notice

NeroShips follows the Neroland family's privacy rules (POPIA and GDPR): store as little as possible, keep it no
longer than needed, and let every player export, erase and opt out.

## What NeroShips stores

### Ship records (world data with player ids)

NeroShips writes one file, `data/neroships/ships.dat`, inside the world save and guarded by Neroland Core's
saved-data recovery (which keeps one backup copy). For each ship afloat it holds:

- the ship's number, dimension, where its blocks are kept in ship storage, its size, its position and heading, and
  whether it is at anchor;
- **its owner, captains and crew, as game account ids (UUIDs)**: never names, skins or anything else about the
  player. A ship lists at most 16 captains and 32 crew;
- whether visitors may use its blocks, and the **name its owner gave it** (up to 32 characters).

It also holds the journal of a launch or mooring in progress (the blocks being moved and their contents, and a copy
of the ship's record, cleared as soon as the transfer ends), and where the operator's gallery was built.

**Why**: to decide who may steer, anchor, moor, build on and use a ship (legitimate interest in running the game the
server's players chose to play; GDPR Art. 6(1)(f), POPIA s11(1)(f)).

**How long**: a ship's record, with its owner, lists and name, is deleted when the ship is moored. While a ship stays
afloat its record stays. If the server turns on Neroland Core's retention (`dataRetentionDays`), a player who has not
played for that long is erased as below.

**Names**: player names are looked up only to show the lists on the owner's helm screen, and the owner's name to the
players listed on the ship. They are never stored, logged or sent to anyone else.

### Export

- `/neroships privacy export` (any player) shows you, as JSON you can copy, every ship afloat that lists you: its
  number, your role, its dimension and position, its state and whether it is at anchor. If you own it, also its name,
  the visitors setting and how many captains and crew it lists. Never another player's id or name.
- Neroland Core's data export includes the same section.

### Erasure

Neroland Core's data erasure (`/neroland data eraseme`, or an operator's erase) reaches NeroShips: you are taken off
every ship's lists, and every ship you owned loses its owner, its lists and its name and becomes ownerless (anyone may
claim it). The ships themselves, being blocks other players may stand on, stay afloat. The backup copy is refreshed
straight after, so the erasure reaches it too.

### Kept in memory only

- **Who is at the wheel of a ship**, and the movement keys they hold: kept while they have the wheel, forgotten when
  they leave it, log out, die, change dimension or the server stops. Never saved, exported or logged.
- **Who is on board**: whether an entity or player stands on a ship is worked out each tick from where they are
  and forgotten straight away. Never saved or logged.
- **Which ships each online player is being sent**: kept while the player is near the ship and online, forgotten
  when they move away, change dimension, log out or the server stops. Never saved or logged.
- **Rate limits** for the helm screen, the wheel and the export command, and short-lived message cooldowns: kept
  per online player for a few seconds and never saved.

A ship's position and blocks are sent only to players in its dimension within their view distance of it, the same
players who would see any build there.

### Logs, alerts and notifications

The server log records only a ship's number and its block count when it is launched or moored. It never records a
position, a ship's name, a player's name or a UUID, and neither do crash reports, alerts or on-screen notifications.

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
