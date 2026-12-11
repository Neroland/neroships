# Ship Helm

The Ship Helm is the block a ship is launched from and steered at. It is in the NeroShips creative tab. It faces the
way you look when you place it, and that is the ship's bow. Mine it with an axe; it drops itself.

## Using the helm

| On a moored helm | On the helm of a ship afloat |
|------------------|------------------------------|
| **Right-click**: launch the hull it stands in. You own the new ship. | **Right-click**: take the wheel, or leave it if you have it (owner and captains). |
| **Sneak + right-click**: a reminder that the ship is moored. | **Sneak + right-click with an empty hand**: open the helm screen. |

A ship has one person at the wheel. While someone else has it, the helm tells you so.

## Launching

Right-click the helm. Every block joined to the helm face to face (not just at an edge or a corner) is the hull,
and the whole hull is lifted out of the world into [ship storage](Mooring-and-Ship-Storage.md). Block states and
block contents go with it unchanged: a chest keeps its items, a furnace its fuel and input, a lever stays pulled.
Nothing drops, and the place the hull stood in is left empty (water stays where the hull was waterlogged or
standing in water).

The player who launches a ship owns it (see [Crew and Roles](Crew-and-Roles.md)). A new ship lies **at anchor**:
weigh anchor on the helm screen before you sail.

Air, water, lava and unbreakable blocks such as bedrock never count as hull. Anything else does, including the
ground: **a hull that touches the ground takes the ground with it** until it reaches the limits below, and is then
refused. Build a ship on water or raised clear of other blocks.

On a server with a land-claim mod, you may launch a hull only if you may build on every block of it.

## Limits

By default:

- At most **16,384 blocks** (server setting `maxShipBlocks`, up to 65,536).
- It must fit in **64 by 64 blocks** across (`maxShipSpan`, up to 128) and **48 blocks** tall (`maxShipHeight`, up to
  96), so a ship may have several decks.
- Every block next to the hull must be loaded, so the edge of the hull is certain.
- Only one launch or mooring runs at a time on a server.

A hull over a limit is refused with a message, and nothing moves.

A large hull is moved a slice at a time, `transferBlocksPerTick` blocks a tick (2,048 by default), so a ship of 16,384
blocks launches in under half a second. While it moves its blocks cannot be used, broken or built on. A launch first
waits for the storage plot's chunks to load (up to 30 seconds).

## The helm screen

Sneak and right-click the helm of a ship afloat with an empty hand. The screen shows the ship's name, its owner,
your role, its number of blocks and size, its weight in tonnes and its draft (see
[Weight and Draft](Weight-and-Draft.md)), with a warning when it is overloaded, and whether it is at anchor, anchoring (slowing to drop anchor) or under
way. Its buttons:

- **Take the wheel / Leave the wheel.**
- **Weigh anchor / Drop anchor.** Weighing anchor with nobody at the wheel puts you at the wheel, because a ship
  nobody steers drops anchor again.
- **Moor**: sets the ship back into the world where it lies (see
  [Mooring and Ship Storage](Mooring-and-Ship-Storage.md)). If something is in the way, the screen says what and
  where.
- **Claim**, on a ship with no owner.
- For the owner: **Visitors** (whether players who are not crew may use the ship's blocks), a **Name** box with
  **Rename**, and the **Crew** page.

Owner, captains and operators may use the wheel, the anchor and Moor. Only the owner (or an operator) changes the
name, the visitors setting and the crew. Every button is checked by the server, which also refuses it once you are
out of reach of the helm. The screen closes when the ship moors or sails out of your reach.

## What does not come along yet

Launching moves blocks only: entities (players, mobs, item frames, armour stands and dropped items) stay where
they are, and item frames and paintings do not come along. Once a ship is afloat, anything standing on its deck is
carried as it is [sailed](Sailing.md).

## While the ship is afloat

The helm of an afloat ship cannot be broken, and it never launches the ship a second time. The ship's other blocks
can be used, broken and added to, by whoever its [roles](Crew-and-Roles.md) allow; see
[Using a Ship](Using-a-Ship.md).
