# Using NeroLink

NeroShips registers a link module with Neroland Core's `NeroLinkRegistry`. The **NeroLink** bridge mod serves it to
the NeroLink app; without the bridge the module is registered but nobody reads it. NeroShips needs no NeroLink
classes: it depends only on Core's `link` API. The module is registered last in `NeroShipsCommon.init()` (step 8),
inside a try/catch, so a link problem never stops the mod loading or reaches gameplay.

- **Module id:** `neroships`, schema **2** (2 added the damage fields below to `ships`).
- **Scope:** every section and action covers only the ships afloat on which the requesting player is the owner, a
  captain or crew. Never another player's ship, id or name, never a server-wide list, and **no coordinates or
  dimension**, not even for the requester's own ships.
- **Ship handles:** a ship is addressed by `ship`, a 12-character hex handle made from the ship's number and a
  random salt chosen when the server starts. A handle means nothing after a restart and cannot be turned back into a
  ship number.
- **Stores:** none. The module reads the ships afloat (`ShipStore` and the live poses) each time it is asked. The
  only memory it keeps is the action rate-limit windows and recent request ids (a few minutes), cleared by Core's
  `PlayerDataErasure` through NeroShips' eraser and when the server stops.
- **Requires:** the Core version pinned in `gradle.properties`.

## Snapshot sections

| Section | Contents |
|---|---|
| `ships` | `ships`: one row per visible ship (`ship` handle, `name`, `state` = `sailing`, `at_rest`, `anchored` or `in_transfer`, `heading` = eight-point compass, `size` {`x`,`y`,`z`}, and once weighed `blocks`, `mass_tonnes`, `draft`, `overloaded`; `holes` = holed blocks in the hull, `flooding`, `sinking`, `fighting` (hit in the last half minute) and `peaceful` (her owner chose to sail in peace) booleans; `crew` {`captains`,`crew`} counts, `piloted` boolean, `role` = `owner`, `captain` or `crew`, `may_anchor`), and `count`. Optional param `ship` = a handle limits the rows to that ship. |
| `fleet_summary` | `ships`, `owned`, `captain`, `crew`, `sailing`, `anchored` counts. |

Unknown sections, and a request with no player, answer `{}`.

## Actions

| Action | Params | Result |
|---|---|---|
| `anchor` | `ship` (handle), optional `requestId` (1 to 64 characters) | `{ship, anchor: "anchoring" \| "anchored"}` |

- The player must be **online** (`PLAYER_OFFLINE_REQUIRED` otherwise) and the owner or a captain of the ship (the
  helm's own rule, without the operator bypass). A ship that is not theirs, or not afloat, answers `NOT_OWNER`
  exactly like one that does not exist.
- The anchor goes through the helm's path: a ship under way stops, then anchors.
- A repeated `requestId` within five minutes returns the first answer without acting again. The older name
  `request_id` still works.
- At most six requests a minute per player (`ACTION_DISABLED` beyond that). A malformed handle is `VALIDATION`.

## Events

Published only to the ship's **owner**:

| Topic | When | Payload |
|---|---|---|
| `ship_anchored` | The ship drops anchor. | `{ship, crew}` |
| `ship_weighed` | The ship weighs anchor. | `{ship, crew}` |
| `ship_moored` | The ship leaves the water (moored back into the world). | `{ship, crew}` |

`crew` is the count of captains and crew. No name, id, position or ship name.

## Changing the module

- Bump `ShipLinkModule.SCHEMA_VERSION` whenever a section's shape changes, and update this page and
  `wiki/Companion-App.md`.
- `link/ShipLinkTest` checks that a stranger gets nothing, that crew cannot anchor, and that no section, result or
  event contains a UUID, a coordinate or another player's text.
