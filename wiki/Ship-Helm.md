# Ship Helm

The Ship Helm is the block a ship is launched from. In this version it is in the NeroShips creative tab and in the
gallery workboat only: **it has no recipe yet.** It faces the way you look when you place it, and that is the
ship's bow. Mine it with an axe; it drops itself.

## Launching

Right-click the helm. Every block joined to the helm face to face (not just at an edge or a corner) is the hull,
and the whole hull is lifted out of the world into [ship storage](Mooring-and-Ship-Storage.md). Block states and
block contents go with it unchanged: a chest keeps its items, a furnace its fuel and input, a lever stays pulled.
Nothing drops, and the place the hull stood in is left empty (water stays where the hull was waterlogged or
standing in water).

Air, water, lava and unbreakable blocks such as bedrock never count as hull. Anything else does, including the
ground: **a hull that touches the ground takes the ground with it** until it reaches the limits below, and is then
refused. Build a ship on water or raised clear of other blocks.

## Limits

- At most **512 blocks**.
- It must fit in **16 by 16 by 16 blocks**.
- Every block next to the hull must be loaded, so the edge of the hull is certain.
- Only one launch or mooring runs at a time on a server.

A hull over a limit is refused with a chat message, and nothing moves.

## What does not come along yet

Launching moves blocks only: entities (players, mobs, item frames, armour stands and dropped items) stay where
they are, and item frames and paintings do not come along. Once a ship is afloat, anything standing on its deck is
carried as it is [sailed](Sailing.md).

## While the ship is afloat

The helm of an afloat ship cannot be broken, and right-clicking it does not launch the ship again: the chat names
the ship and points to `/neroships pilot` and `/neroships moor`. The ship's other blocks can be used, broken and
added to; see [Using a Ship](Using-a-Ship.md).
