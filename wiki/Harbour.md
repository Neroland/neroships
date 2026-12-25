# Harbour

Blocks for the shore side: piers, berths and channels.

### Bollard

The Bollard is a short iron post with a cross pin, for the edge of a pier.

- Crafting, shaped 3 by 2 (makes 2): top row Iron Ingot, empty, Iron Ingot; bottom row Steel Hull Plating, Steel Hull Plating, Steel Hull Plating.

### Mooring Post

The Mooring Post is a tarred wooden pile with an iron cap and a rope wrap, at home standing in water.

- Crafting, shaped 1 by 3 (makes 2): top row Rope Coil; middle row any log; bottom row any log.

### Red Channel Buoy

The Red Channel Buoy floats on water and marks the port side of a channel with a dim red light.

Place it on water, or on solid ground. It needs water or solid ground beneath it.

- Crafting, shaped 3 by 3 (makes 2): top row empty, Torch, empty; middle row Steel Hull Plating, Red Dye, Steel Hull Plating; bottom row empty, Steel Hull Plating, empty.

### Green Channel Buoy

The Green Channel Buoy floats on water and marks the starboard side of a channel with a dim green light.

Place it on water, or on solid ground. It needs water or solid ground beneath it.

- Crafting, shaped 3 by 3 (makes 2): top row empty, Torch, empty; middle row Steel Hull Plating, Green Dye, Steel Hull Plating; bottom row empty, Steel Hull Plating, empty.

### Harbour Light

The Harbour Light is a red and white striped beacon of light level 15 for a pier head or breakwater; use it, or power it, to switch it on and off.

It is placed lit. Use it to switch it on or off. A redstone signal lights it, and losing the signal puts it out.

- Crafting, shaped 3 by 3 (makes 1): top row empty, Ship's Lantern, empty; middle row Steel Hull Plating, Glass, Steel Hull Plating; bottom row Steel Hull Plating, Steel Hull Plating, Steel Hull Plating.

### Pier Nameboard

The Pier Nameboard is an azure enamel board on two posts; use it with a renamed item or a Name Tag to copy that name onto both sides, cleaned and at most 24 characters.

Use it with a renamed item or a Name Tag to letter it; the item is kept. Sneak and use it with an empty hand to clear it. Anyone who may use blocks where it stands may letter it; aboard a ship, its owner and captains may. The name is drawn on both faces from up to 16 blocks away.

- Crafting, shaped 3 by 3 (makes 2): top row any deck planking, any deck planking, any deck planking; middle row any deck planking, any deck planking, any deck planking; bottom row Stick, empty, Stick.

### Berth Marker

The Berth Marker is an azure and white striped post with a small azure lamp. It marks a berth: the place a ship lies
at a pier, and which way she points. A ship that stops near a free berth docks in it by herself.

![The screen of a Berth Marker, with the outline of its berth and an arrow for the bow drawn on the water](images/berth-marker.png)

**Setting up a berth.** Stand on the pier looking out over the water and place the marker at the edge. Use it to open
its screen:

| Setting | What it does |
|---------|--------------|
| A berth for | Ships afloat, or airships in the air: see [Docking at a tower](Airships.md#docking-at-a-tower). |
| Ships lie | Seen looking out from the marker: alongside with the bow to the left or right, or end on with the bow in or the stern in. |
| Length | How long a ship the berth takes, 3 to 128 blocks. |
| Beam | How wide a ship it takes, 3 to 64 blocks. |
| Gap | Blocks of water left between the pier or tower and the ship, 0 to 8. |

The outline follows every change, and stays for ten seconds after you close the screen. Use a renamed item or a Name
Tag on the marker to name the berth; the item is kept. Anyone who may use blocks where the marker stands may set it.
A marker aboard a ship does nothing.

**Docking.** See [Docking in a berth](Sailing.md#docking-in-a-berth).

**Home berth and routes.** A ship lying in a berth can keep it as her home or as a stop on her route: see
[Sailing a route](Sailing.md#sailing-a-route). With a map mod, berths within 128 blocks of you are marked by name
(see [Map Layers](Map-Layers.md#berths-nearby)).

A marker placed before 0.1.0-beta.16 faces north and becomes a berth when you first use it. If the water is on another
side, break it and place it again.


- Crafting, shaped 1 by 3 (makes 1): top row Torch; middle row Light Blue Dye; bottom row Mooring Post.

### Cargo Hoist

The Cargo Hoist is a small azure crane on a dark post. It moves goods between a ship lying in a berth and the pier.

![A Cargo Hoist on the quay between a barrel and a Berth Marker, with the notice Loading cargo, 160 items moved](images/cargo-hoist.png)

**Setting it up.** Stand it on the pier within 8 blocks of a [berth](#berth-marker), and put a chest, barrel or any
other container against it. Use the hoist to see which berth it serves and what it is joined to. Several hoists at one
berth work side by side.

**Putting it to work.** The hoist follows the ship's orders: her owner or a captain chooses Load or Unload for each
stop on the Route page. See [Carrying cargo](Sailing.md#carrying-cargo).

- A hoist moves 64 items a second. The server setting `cargoHoistRate` changes that.
- A redstone signal holds it until the signal goes.
- With NeroLogistics, a hoist touching an Item Duct or Universal Duct also unloads into that network. Containers beside the hoist fill
  first. To load from a network, let the network fill a container beside the hoist.
- On claimed land, the hoist works only for a ship brought in by someone who may use blocks there.
- A hoist aboard a ship does nothing.

- Crafting, shaped 3 by 3 (makes 1): top row Iron Ingot, Iron Ingot, Rope Coil; middle row any log, Brass Fittings, Iron Nugget; bottom row any log, empty, empty.

### Yellow Channel Buoy

The Yellow Channel Buoy floats on water and marks a hazard or an anchorage with a dim yellow light.

Place it on water, or on solid ground. It needs water or solid ground beneath it.

- Crafting, shaped 3 by 3 (makes 2): top row empty, Torch, empty; middle row Steel Hull Plating, Yellow Dye, Steel Hull Plating; bottom row empty, Steel Hull Plating, empty.

### Pier Lamp

The Pier Lamp is an iron post with a glass lamp head of light level 15, to light a pier or a quay.

- Crafting, shaped 1 by 3 (makes 1): top row Ship's Lantern; middle row Iron Ingot; bottom row Iron Ingot.

### Dock Cleat

The Dock Cleat is a low two-horned iron cleat with a figure-of-eight of rope, for a pier's edge or a deck.

- Crafting, shaped 3 by 2 (makes 2): top row Iron Ingot, empty, Iron Ingot; bottom row Iron Nugget, Rope Coil, Iron Nugget.

### Tyre Fender

The Tyre Fender is an old tyre hung flat against a pier wall on two chains, to take a hull's knocks.

It needs a block behind it: place it against a block's side. If that block goes, it drops.

- Crafting, shaped 3 by 3 (makes 2): top row Iron Nugget, empty, Iron Nugget; middle row coal or charcoal, coal or charcoal, coal or charcoal; bottom row coal or charcoal, coal or charcoal, coal or charcoal.

### Harbour Bell

The Harbour Bell is a brass bell hung from an iron bracket on a white post; it rings when used or powered.

Use it, or give it a redstone signal, to ring it. It then rests for half a second before it rings again.

- Crafting, shaped 3 by 3 (makes 1): top row Iron Ingot, Iron Ingot, empty; middle row Brass Fittings, Ship's Bell, empty; bottom row empty, any log, empty.

Back to [Home](Home.md).
