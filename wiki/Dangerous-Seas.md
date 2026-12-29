# Dangerous Seas

Far from harbour the open ocean is not empty. Packs of Razorfins hunt swimmers, a Grasper takes hold of ships, the
Tidewyrm rams them, and pirates come alongside with guns and grapples. Arm your ship, fight them off, take a pirate ship
as a prize and haul up what went down with her.

![A pirate galleon attacks a coaster](images/seas-pirates.png)

Nobody has to take part: see [Sailing in peace](#sailing-in-peace).

## When danger comes

Danger builds up only while a ship **makes way with somebody at the wheel**, over an ocean at least nine blocks deep. By
day over deep ocean it takes about 1,100 blocks; other ocean counts for less, and night and thunderstorms count for more.
Ten seconds before something comes, everybody aboard is warned.

You are safe

- within 192 blocks of a [Berth Marker](Harbour.md#berth-marker), of a berth saved on your ship's route, or of the world
  spawn (server setting `harbourSafeRadius`);
- close to claimed land, and in shallow water;
- at anchor, moored, in the air, and on lakes and rivers.

What comes fits your ship. A rowing boat only meets Razorfins and a pirate cutter. A Grasper wants a ship of 150 blocks
or more, the Tidewyrm one of 400, and it loves a thunderstorm.

## Razorfins

![Razorfins beside a ship](images/seas-razorfins.png)

Three to five of them circle the ship. They leave the hull alone: stay on deck and they can't reach you. In the water
each bite costs 2½ hearts. They have 9 hearts.

## The Grasper

![A Grasper's arms on a ship](images/seas-grasper.png)

It lies under the ship and sends up four to eight arms, more for a longer ship. Two arms that hold on **stop the ship**,
and they crush the hull where they hold. Others slam the deck. Cut an arm away (20 hearts), or shoot it. Once all its arms
are gone the Grasper turns red and comes up itself, with 90 hearts.

## The Tidewyrm

![The Tidewyrm](images/seas-tidewyrm.png)

A serpent 35 blocks long, only one at a time. It circles the ship, spits brine over the deck, rams the side, dives and
leaps over you. It has 200 hearts, and a hit anywhere along its body counts, so use your guns. It drops four to seven
**Wyrmscales**. One goes into the Tidewyrm Figurehead.

## Pirates

| Ship | Guns a side | Crew |
|------|-------------|------|
| Cutter, one mast | 2 | 5 |
| Brig, two masts | 4 | 8 |
| Galleon, three masts and two decks | 6 | 13 |

They come under black sails, circle you with their guns on you and fire round and chain shot. Close by they throw a
grapple, haul the ships together, and their corsairs leap across. A **captain** leads them; bosuns are stronger than deckhands. There are never more
than two pirate ships in a world.

They want your ship, not her wreck: once she takes on water they only slow her down and board her. A corsair who falls into
the sea climbs back up their own ship's side.

![A pirate captain on the coaster's deck](images/seas-boarded.png)

To beat them, kill the whole crew, or sink the ship. Then her helm, holds and blocks are open to everybody:

- **Take her as a prize.** Use her helm with an empty hand while sneaking and press **Claim ship**. She is yours, guns and all.
- **Empty her holds.** The chest in the cabin is the captain's own.
- **Haul her up.** If she sank, a Salvage Winch brings up what lay in her holds.

A beaten ship nobody claims is gone ten minutes after everybody has left her. Pirates give up after a minute without a
player near.

## Deck Cannons

Load a [Deck Cannon](Deck-Fittings.md#deck-cannon) by using it with a shot in your hand, and use it again to fire where you
look: up to 35 degrees to either side of the way it faces, and 35 degrees up. Shots drop as they fly, so aim above a far
target.

At the wheel, press the **Fire broadside** key (`R`, can be changed) to fire every loaded gun on the side you look at. The pilot's panel shows how many are ready. After four seconds a gun
aboard loads itself again with the same shot from the ship's Cargo Crates and Cargo Barrel Racks. A redstone signal fires a
gun straight ahead.

| Shot | What it does |
|------|--------------|
| Round Shot | Cracks and holes a hull. 8 hearts to a creature. |
| Chain Shot | Slows a ship to less than half her speed for 15 seconds. |
| Grapple Shot | Ties the two ships together and draws them close for 40 seconds, or until they are pulled 40 blocks apart. |

A shot never breaks a block of the world.

## Damage and repairs

A hit marks the hull instead of removing blocks. Wood takes one good hit, stone and metal two, hull plating three; then
the block is **holed** and [lets water in](Flooding-and-Sinking.md). Cracks show on the block.

- Use a **Tar Bucket** on the hull to mend everything within one block. You get the bucket back.
- Neroland Core's **Field Repair Kit** mends everything within two blocks.

- **Living wood** mends itself. Planks of living trees in the hull (blocks in the tag `neroland:living_wood`, which other mods
  fill) recover one step every 30 seconds, one plank at a time and holes first, so a single shot hole closes in
  about a minute. It waits until half a minute after the last hit, and it still leaks until it is closed. A hole of more
  than four blocks side by side is too wide and needs one of the repairs above.

Mooring a ship mends her. For half a minute after a hit a ship can't be moored.

## Boarding

- A **Boarding Line** swings you to a deck you look at within 20 blocks.
- Grapple Shot pulls the ships together, so you can jump across.
- Ships no longer pass through each other: they bump and stop.

## Salvage

Set a [Salvage Winch](Deck-Fittings.md#salvage-winch) on a ship or a pier. Every two seconds it hauls up one stack from a
beaten or sunken pirate ship within 8 blocks, or from a shipwreck or ocean ruin chest that nobody has opened yet, up to 48
blocks down. It never touches a chest a player has used, or anything on claimed land.

## Sailing in peace

Any of these keeps danger away:

- **Your ship.** The owner switches on **Sail in peace** on the [helm screen](Ship-Helm.md). Nothing comes for her, nothing
  harms her, and her guns stay silent. Not in the middle of a fight.
- **The world.** On Peaceful difficulty there is no danger.
- **The server.** Settings in `config/neroships.properties`:

| Key | Default | What it does |
|-----|---------|--------------|
| `dangerousSeas` | `true` | Whether the seas hold any danger at all. |
| `seaMonsters` | `true` | Razorfins, Graspers and the Tidewyrm. |
| `pirateShips` | `true` | Pirate ships. |
| `dangerRate` | `1.0` | How soon danger finds a ship (0 to 10); `2` is twice as soon, `0` never. |
| `harbourSafeRadius` | `192` | How far round a harbour the sea is safe, in blocks. |
| `prizeCapture` | `true` | Whether a beaten pirate ship can be sailed off, claimed and moored. |
| `shipCombat` | `false` | Whether players' ships can damage each other. Shots hurt players only when this and PvP are on. |

## For operators

`/neroships danger <razorfins|pirates|grasper|tidewyrm>` sends one after the ship you stand on.

Data packs can change what pirates carry: the loot tables are `neroships:chests/pirate_hold` and
`neroships:chests/pirate_captain`. Corsairs are in Neroland Core's `neroland:raiders` entity tag.

Back to [Home](Home.md).
