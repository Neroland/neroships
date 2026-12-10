# NeroShips privacy notice

NeroShips follows the Neroland family's privacy rules (POPIA and GDPR): store as little as possible, keep it no
longer than needed, and let every player export, erase and opt out.

## What 0.0.1-alpha.1 stores

**Nothing.** This version keeps no data about any player and writes no world data at all.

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
