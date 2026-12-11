# Using a Ship

A ship afloat is still made of ordinary blocks, and you use them the way you use blocks on land. Stand on the deck
(or on the quay beside the ship) and look at a block: the outline appears on it, at the ship's heading, and your
clicks act on it.

## What works

- **Using blocks.** Right-click a chest, barrel or furnace to open it, a door, trapdoor or gate to open it, a lever
  or button to press it. An open chest stays open for as long as you stand near it.
- **Breaking blocks.** Mine a block aboard as you would on land. Its drops and experience appear at the ship, where
  you broke it, and fall onto the deck.
- **Placing blocks.** Place a block against the ship and it becomes part of the ship. It faces the way you look on
  board: a furnace you place while facing the bow has its front towards you, whatever the ship's heading.
- **Picking a block** (middle click in creative) works on ship blocks too.

What you may do depends on your role on the ship: the owner and captains may do everything here, crew may use
blocks and open containers, and anyone else may use doors, levers and buttons only while the ship's **Visitors**
setting is on (see [Crew and Roles](Crew-and-Roles.md)). A refused click shows a short message.

The server decides all of this from where the ship really is. How far you can reach is the same as on land,
measured from your eyes to the block where the ship is now; once the ship has sailed out of reach, an open chest
closes.

## Limits

- **A ship does not grow.** A ship has the size it had when it was launched: the box that held its hull. A block
  placed against the ship must lie inside that box, and a door, tall plant or bed must lie wholly inside it.
  Anything else is refused with a message. To build a ship bigger, moor it, add the blocks and launch it again.
- **The helm stays while the ship is afloat.** The Ship Helm of an afloat ship cannot be broken, and right-clicking
  it does not launch the ship again. Moor the ship first.
- **Sounds and particles** of a block aboard (a door creaking, a block breaking, a furnace's smoke) are made where
  the ship's blocks are kept in [ship storage](Mooring-and-Ship-Storage.md), so you do not hear or see them at the
  ship. The cracks that grow on a block while you mine it and a chest lid lifting are not shown
  either; the blocks themselves change as they should.
- **Items that aim for themselves**, such as buckets and boats, act on the world behind the ship, not on the ship.
- Only dropped items and experience are moved out to the ship. Anything else a block aboard makes (a mob from a
  spawn egg used on the deck, sand or gravel that falls) appears in ship storage instead; avoid them aboard.
- A ship keeps sailing with the shape it had when it got under way; a block added or broken while it moves counts
  for what stops it once it has come to rest.

Nothing about who uses a ship's blocks is saved.
