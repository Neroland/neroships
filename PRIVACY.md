# NeroShips privacy notice

NeroShips follows the Neroland family's privacy rules (POPIA and GDPR): store as little as possible, keep it no
longer than needed, and let every player export, erase and opt out.

## What 0.1.0-alpha.1 stores

**No player data.** This version keeps no data about any player.

It writes one piece of world data, `data/neroships/ships.dat` (inside the world save, guarded by Neroland Core's
saved-data recovery): for each launched ship, its number, its dimension, where its blocks are kept in ship storage,
its size, where it will moor and which way it faces; the journal of a launch or mooring in progress (the blocks
being moved and their contents, cleared as soon as the transfer ends); and where the operator's gallery workboat
was built. None of it names, identifies or is linked to a player, so there is nothing to export or erase for a
player. It is removed with the world.

The server log records only a ship's number and its block count when it is launched or moored, never a position,
a name or a UUID.

## What later versions will store

This section is a placeholder. It will be completed, with retention periods and the exact export and erasure
steps, in the same release that adds a store.

A ship's position is location data. When ships arrive, a ship's position is shown only to its owner and crew, and
it is never written to a log, a crash report, an alert or a notification. Any store that links a ship to a player
will register with Neroland Core's data-erasure hook, so one request (`/neroland data eraseme` or an operator's
erase) removes the player from NeroShips along with every other Nero mod.

Logs, crash reports, alerts and companion-app notifications never carry personal data: no UUIDs, names,
coordinates or free text.

## Crash reports (telemetry)

NeroShips can send anonymous crash reports about its own errors to Sentry (EU servers). In this build no reporting
project is configured, so **nothing is sent**. When reporting is switched on in a later build:

- It is on by default and you can turn it off: set `telemetryEnabled=false` in `config/neroships.properties`
  (takes effect on restart). This setting is yours; a server cannot change it.
- A report holds the stack trace, the NeroShips, Minecraft, loader, operating system and Java versions, and the
  ids and versions of your other installed mods.
- It never holds your IP address, username, UUID, position, world data or chat. File paths are scrubbed of your
  account name. Only errors from NeroShips code are sent, at most ten per session.

## Contact

Questions or requests: <info@neroland.co.za>, or open an issue at <https://github.com/Neroland/neroships/issues>.
