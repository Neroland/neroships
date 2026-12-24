# Map Layers

NeroShips offers four layers to any map mod that reads Neroland Core's map layer API (NeroMaps, for example). NeroShips
draws nothing itself and needs no map mod: without one, these layers simply have no reader.

## Your ships

Layer `neroships:ships`. A marker for every ship afloat on which **you** are the owner, a captain or crew, in the
dimension the map shows. Nobody else's ships appear, and an ownerless ship appears to nobody.

Each marker shows:

- the ship's name (or "Unnamed ship");
- whether it is sailing, at rest, at anchor or launching/mooring;
- the way it is heading (one of eight compass points) and your role aboard;
- a card that a map mod can open, filled from the companion link module's `ships` section.

## Course

Layer `neroships:course`. While **you** are at the wheel of a ship, a short arrow from the ship 48 blocks along its
heading. It is blue while the ship sails, amber at anchor and grey at rest. Nobody else sees your course, not even
the rest of the crew, and it disappears when you leave the wheel or log out.

## Ship routes

Layer `neroships:route`. For every ship afloat on which **you** are the owner, a captain or crew: her home berth and
the stops of her [route](Sailing.md#sailing-a-route), numbered, with a thin line through the stops in order and an arrow
from the ship to the berth she is heading for. Nobody else sees any of it.

## Berths nearby

Layer `neroships:berths`. The [berth markers](Harbour.md#berth-marker) within 128 blocks of you, by name, whoever set
them: the same ones you could walk up to and read. Only loaded ones show, and nothing is loaded for the map.

## Anchor alert

If a ship drops anchor after its pilot has left the wheel, its **owner** gets a short located alert ("Your ship
dropped anchor after its pilot left the wheel") on their map. It goes when the anchor is weighed, when the ship is
moored, or after five minutes. Nobody else gets it.

## Privacy

Ship markers are keyed by a short handle that changes every time the server starts, never by a player's id. No
layer names a player, and the map stores nothing: every answer is worked out from the ships afloat, their saved
routes and the berths nearby when the map asks.
