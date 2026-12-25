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

An airship docks in a [berth](Sailing.md#docking-in-a-berth) from the water, like any other ship.

## Energy

Flying uses energy and sailing does not. A Lift Drive holds 400,000 NF. Fill it in either of two ways:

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
