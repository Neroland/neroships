# Airships

A ship with a Lift Drive aboard is an airship. She sails on water like any other ship, takes off from water or land,
and flies wherever she fits.

![An airship with a white and red wool envelope hovering beside a steamer in the gallery's basin](images/airship.png)

## Building one

1. Build a ship with a [Ship Helm](Ship-Helm.md). The helm is still the only block every ship needs. An airship may be
   built and launched on dry land.
2. Add enough [Lift Drives](Deck-Fittings.md#lift-drive). Each one holds up 100 tonnes, so a 150 tonne ship needs two.
   Balloons, wings and masts are for looks, and every block adds to her weight.
3. Fill the drives with energy (see [Energy](#energy)).
4. Right-click the helm. The [launch preview](Ship-Helm.md#the-launch-preview) warns you if she is too heavy to fly or
   her drives are empty.

![Two Lift Drives on the deck of an airship, their cores glowing between brass rings](images/lift-drive.png)

## Flying

Take the wheel and weigh anchor as on any ship. The telegraph and the steering keys work as they do on the water.

| Key | What it does aboard an airship |
|-----|--------------------------------|
| Jump (hold) | Take off, and climb. |
| Sprint (hold) | Descend. |
| Neither | Hover at this height. |
| Sneak | Leave the wheel. She stops, drops anchor and hovers. |

Jump does not brake an airship: tap back until the telegraph says Stop. An airship at anchor holds her place and her
height.

She climbs up to 2.4 blocks a second and descends up to 3. She stops at a ceiling, a cliff or any other block in her
way, and never climbs above height 300 (server setting `airshipCeiling`).

While she can fly, the [pilot panel](Sailing.md#the-pilot-panel) also shows the height of her keel, how many blocks are
clear below her, the energy left and the weight her drives can hold.

![The pilot panel of a hovering airship: height 204, 4 blocks clear below, lift 94 percent, holds 200 tonnes](images/airship-panel.png)

## Landing

Hold sprint over water or open ground.

- **On water** she settles at the depth her weight gives her and is a ship again.
- **On land** she comes down on her keel. At least half of her lowest layer needs solid ground under it. On a slope or
  a treetop she stays in the air and a notice says the ground is uneven.

A landed airship stands still and uses no energy. Hold jump to take off again. You can [moor](Mooring-and-Ship-Storage.md)
her on land or water, but not in the air.

Afloat, an airship docks in a [berth](Sailing.md#docking-in-a-berth) like any other ship. In the air, she docks at a
tower.

## Docking at a tower

A tower berth is a [Berth Marker](Harbour.md#berth-marker) set to **Airships**. She docks beside it in the air, with the
deck her helm stands on level with the floor the marker stands on, so you can step across.

![An airship lying in the air beside a stone tower in the gallery's basin](images/tower-berth.png)

1. Build a tower with room beside it for the ship: her hull hangs below the marker's floor, and her masts and envelope
   rise above it.
2. Place a Berth Marker at the tower's edge, facing out. Open its screen and choose **Airships**, then set how ships
   lie, the length and the beam.
3. Fly within 48 blocks. The pilot panel names the berth and tells you how far to go: ahead or astern, left or right,
   and up or down.
4. Within 8 blocks of her place, 4 blocks of its height and 30 degrees of its heading, set the telegraph to **Stop** and
   let go of jump and sprint. She comes level first, eases herself in and drops anchor.

![An airship above a tower berth: the panel says how far to go and her place is outlined in the air](images/tower-guide.png)

**An airship docked at a tower uses no energy** and never sinks, however long she stays. Weigh anchor, then climb, descend
or sail to leave.

A tower can be her home berth or a stop on her [route](Sailing.md#sailing-a-route), and
[Cargo Hoists](Harbour.md#cargo-hoist) and the ferry work there as at a pier. A ship in the air never docks at a berth
for ships afloat, and a ship on the water never docks at a tower.

## To other worlds

With a Star Drive aboard as well, she can leave from the top of the sky for another world: see [Starships](Starships.md).

## Energy

Flying uses energy. Sailing, standing on land and lying at a [tower](#docking-at-a-tower) do not. A Lift Drive holds 400,000 NF. Fill it in either of two ways:

- Right-click it with coal or charcoal, for 64,000 NF each.
- Connect power. It takes Neroland energy from any side, from cables on land or from a generator aboard.

Right-click a drive with an empty hand to read its charge.

The heavier the ship, the more she uses: half a unit per tonne every tick while she hovers, three times that while she
climbs and half of it on the way down. One piece of coal keeps a 40 tonne ship in the air for about two and a half
minutes.

A warning appears when a fifth of the energy is left. When it runs out, or when she is loaded with more than her drives
hold, she does not fall: **she sinks slowly, about a block a second, and you can still steer her** to a good place to
come down.

When no player is near and the area is not loaded, an airship waits where she is and uses nothing.

## Server settings

`liftPerDrive`, `liftEnergyRate` and `airshipCeiling`; see the configuration on the [home page](Home.md#configuration).
With `liftEnergyRate` at 0, airships need no energy.
