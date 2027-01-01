# Ship Helm

The Ship Helm is the block a ship is launched from and steered at. It is in the NeroShips creative tab. It faces the
way you look when you place it, and that is the ship's bow. Mine it with an axe; it drops itself.

## Using the helm

| On a moored helm | On the helm of a ship afloat |
|------------------|------------------------------|
| **Right-click**: open the [launch preview](#the-launch-preview). | **Right-click**: take the wheel, or leave it if you have it (owner and captains). |
| **Sneak + right-click**: launch straight away, without the preview. You own the new ship. | **Sneak + right-click with an empty hand**: open the helm screen. |

A ship has one person at the wheel. While someone else has it, the helm tells you so.

## The launch preview

Right-click a moored helm to see what would sail before anything moves. The hull is outlined in the world and a panel
opens beside it.

![The launch preview of a workboat that is still joined to a pier: the panel says Not ready and names the fix](images/launch-preview-pier.png)

In the world:

| Drawn | Means |
|-------|-------|
| Light blue outline | The blocks that will sail. |
| White arrow from the helm | The bow. |
| Blue dashes around the hull | Where the water will stand once she floats. |
| Pink crossed box | A block you cut off. |
| Red double crossed box | A block that stops the launch. |
| Yellow corners | A block to check, such as a second helm. |
| Grey hatched box | A block beside the hull that stays behind. |

The panel shows the number of blocks, the size (length, beam and height), the weight, the draft and the water left
below the keel. On the right it lists what stops the launch (red) and what is worth knowing (yellow), each with its
fix. A hull that is too large, reaches into land you may not build on or splits a door or bed cannot launch. A second
helm, an overloaded hull, openings below the waterline and shallow or missing water are warnings only, and so are an
[airship](Airships.md) that is too heavy to fly and empty Lift Drives.

You can change what sails without moving a block:

- **Trim a side.** The buttons beside Fore, Aft, Port, Starboard, Top and Keel take that side in by 1 or 5 blocks, or
  let it out again. Whatever is beyond the edge stays behind.
- **Cut a block.** Press **Look around**, then sneak and right-click a block with an empty hand to leave it behind. Do
  it again to put it back. Everything that was joined to the ship only through that block stays behind too, so one cut
  frees a ship from a pier. Both halves of a door or bed are cut together. A preview holds up to 64 cut blocks.
  Right-click the helm to bring the panel back.
- **Turn the bow** a quarter turn at a time, if you placed the helm facing the wrong way.
- **Whole hull** undoes all of it.

**Launch** sets the ship afloat as outlined. If the hull changed in the meantime, the preview is brought up to date
first and you press Launch again. **Cancel**, Esc, walking more than 32 blocks away or leaving the preview alone for
ten minutes ends it. Nobody else sees your preview.

![The same workboat with the pier cut off and the bow turned: ready to launch](images/launch-preview-ready.png)

## Launching

Press Launch in the preview, or sneak and right-click the helm to skip it. Every block joined to the helm face to face (not just at an edge or a corner) is the hull,
and the whole hull is lifted out of the world into [ship storage](Mooring-and-Ship-Storage.md). Block states and
block contents go with it unchanged: a chest keeps its items, a furnace its fuel and input, a lever stays pulled.
Nothing drops, and the place the hull stood in is left empty (water stays where the hull was waterlogged or
standing in water).

The player who launches a ship owns it (see [Crew and Roles](Crew-and-Roles.md)). A new ship lies **at anchor**:
weigh anchor on the helm screen before you sail.

Air, water, lava and unbreakable blocks such as bedrock never count as hull. Anything else does, including the
ground: **a hull that touches the ground takes the ground with it** until it reaches the limits below, and is then
refused. Build a ship on water or raised clear of other blocks, or cut it free in the
[launch preview](#the-launch-preview).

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

Sneak and right-click the helm of a ship afloat with an empty hand. The panel is only as tall as what you may do,
and reads from top to bottom:

- **Header**: the ship's name, with its state on the right: *At anchor*, *Dropping anchor* (slowing to drop
  anchor), *Under way*, *Taking on water* (amber) or *Sinking* (red), and an amber *Overloaded* beside it when the
  ship is too heavy for its hull. Below it, the owner on the left and your role on the right.
- **Figures**: its number of blocks, its size (length, beam and height), its weight in tonnes and its draft (see
  [Weight and Draft](Weight-and-Draft.md)). **Route** beside them opens the Route page (for the owner, captains and
  crew).
- **Bridge**: **Take the wheel / Leave the wheel**; **Weigh anchor / Drop anchor** (weighing anchor with nobody at
  the wheel puts you at the wheel, because a ship nobody steers drops anchor again); and **Moor**, which sets the
  ship back into the world where it lies (see [Mooring and Ship Storage](Mooring-and-Ship-Storage.md)). If something
  is in the way, the screen says what and where. These are greyed out for a player who may not use them.
- **Ship**, for the owner: a **Name** field with **Rename** (pressing Enter in the field renames too; Rename works
  once the name is new), the **Sail in peace** switch (see [Dangerous Seas](Dangerous-Seas.md#sailing-in-peace)), the **Visitors may use blocks** switch (whether players who are not crew may use the ship's
  blocks) and **Crew (n)**, which opens the crew page. On a ship with no owner, **Claim**.
- **Footer**: the outcome of your last action, and **Done**. Esc closes the screen too.

The crew page shows how many captains and crew the ship has, a field for an online player's name with **Add
captain** and **Add crew**, the list with a **Remove** button on each row, six to a page, and **Back**.

The Route page keeps the ship's home berth and the stops of her route; see
[Sailing a route](Sailing.md#sailing-a-route). The **Cargo** button beside each berth says whether she loads or unloads
there; see [Carrying cargo](Sailing.md#carrying-cargo).

![The Route page of the helm screen](images/helm-route.png)

**Ferry** on the Route page opens the Ferry page, for the owner: a switch to carry passengers, the fare, and who the fares go to if you belong to a company; see
[Running a ferry](Sailing.md#running-a-ferry).

On a ship with a Star Drive, **Star Chart** on the Route page shows the worlds she can leave for; see
[Starships](Starships.md#setting-off).

Owner, captains and operators may use the wheel, the anchor and Moor, and change the route. Only the owner (or an operator) changes the
name, the visitors setting, the crew and the ferry settings. Every button is checked by the server, which also refuses it once you are
out of reach of the helm. The screen closes when the ship moors or sails out of your reach.

## What does not come along yet

Launching moves blocks only: entities (players, mobs, item frames, armour stands and dropped items) stay where
they are, and item frames and paintings do not come along. Once a ship is afloat, anything standing on its deck is
carried as it is [sailed](Sailing.md).

## While the ship is afloat

The helm of an afloat ship cannot be broken, and it never launches the ship a second time. The ship's other blocks
can be used, broken and added to, by whoever its [roles](Crew-and-Roles.md) allow; see
[Using a Ship](Using-a-Ship.md).
