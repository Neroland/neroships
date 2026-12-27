# Flooding and Sinking

A ship's hull keeps the water out. As long as it is whole, everything inside it stays dry, however deep it floats;
knock a hole in it below the waterline and the sea comes in, the ship settles as it fills, and in the end it goes
down.

## A dry hull

The water outside never stands inside a whole hull. A hold below the waterline is dry: you walk in it rather than
swim, you do not run out of air, there is no underwater fog, and the sea is not drawn through the floor or across the
hold. Mobs and items inside behave as on land.

What counts as the hull: each column of the ship (each place its blocks stand on, seen from above) from its lowest
watertight block upwards. Anything below that, a rope ladder hung over the side for instance, is outside the hull and
stays in the water.

These blocks are **watertight**:

- every full block (planks, hull plating, stone, glass, and so on);
- closed doors, closed wooden and iron trapdoors, stairs, slabs, glass panes, and anything else in the block tag
  `neroships:watertight`.

A block [holed by a shot or a monster](Dangerous-Seas.md#damage-and-repairs) lets water through until it is mended.

Everything else lets water through: fences and railings, ladders and rope ladders, open trapdoors and hatches, the
deck hatch grating, carpets, torches, and air. A data pack can add blocks to `neroships:watertight`.

## A breach

Water reaches the inside of a hull only from outside, through cells below the waterline that are not watertight. A
hole above the waterline lets in nothing; open the same hole below it, or let the ship settle until the hole goes
under, and water comes in.

- Water comes in a block a second through each open face of the hole (the server setting `floodRate`, in blocks a
  tick, 0.05 by default; at most 16 faces count). A big hole floods a ship much faster than a small one.
- It fills the breached part of the hull from the bottom up. Parts of the ship it cannot reach (a hold sealed off by
  a watertight deck or bulkhead) stay dry.
- The water aboard weighs a tonne a block, so the ship floats deeper as it fills (see
  [Weight and Draft](Weight-and-Draft.md)). Floating deeper can put more of the hull under water, and more water
  comes in.

Everyone aboard is told once when a ship starts taking on water. The helm screen warns *Taking on water*, and the
pilot panel shows how many blocks of water are aboard.

## Sinking

A breached ship founders once the water inside stands as high as the sea outside and weighs at least a sixteenth of the ship, or once its hull can no longer carry
its weight with the water aboard. It then sinks slowly, a fifth of a block a second, taking in more water as it goes,
until its keel rests on the bottom. While it waits for more water to come in through a small hole it stays where it
is, so a ship with a small hole goes down more slowly than one with a big hole.

A sinking ship cannot be steered: its telegraph is set to Stop and it ignores the wheel. Everyone aboard is told once
that it is sinking, the helm screen warns *Sinking*, and the pilot panel says so. Players and everything else on deck
go down with it.

A hole that opens on nothing but a small pocket, such as one in the side of a solid bottom, fills up and does no more harm.

A ship that is only overloaded with cargo never sinks: only water aboard takes a ship down.

## Saving a ship

Close the hole (place a watertight block in it, or mend a holed block with a Tar Bucket) and the ship stops taking on water. With no breach left, the water
aboard is pumped out, a fifth of a block a second, and a ship that had sunk rises as it empties, back to its usual
draft. A sunk ship can also be moored where it lies: mooring sets its blocks back into the world, and the water there
is the world's own again.

The water aboard and how far a ship has sunk are saved with the ship, so a ship that was sinking when the server
stopped carries on where it left off.

## Settings

| Key | Default | What it does |
|-----|---------|--------------|
| `shipFlooding` | `true` | Whether a breached hull takes on water and can sink. Off, water never comes in through a hole, water already aboard is pumped out, and a whole hull is dry inside either way. Server setting. |
| `floodRate` | `0.05` | Water, in blocks a tick, that comes in through each open face of a breach below the waterline (0 to 1). Server setting. |

## In the gallery

The gallery's fleet basin has a holed launch beside the coaster: a small open boat with a heavy stone bottom and a
hole in its side. A few seconds after it is launched it starts to fill, and within a minute it has gone down to the
bottom of the basin. See [Gallery](Gallery.md).
