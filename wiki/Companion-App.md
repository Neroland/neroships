# Companion App

NeroShips registers a module with Neroland Core's link API, which the NeroLink bridge serves to the NeroLink
companion app. Without the bridge the module is registered and unused. The full contract for developers is in
[USING-NEROLINK.md](https://github.com/Neroland/neroships/blob/main/USING-NEROLINK.md).

## What the app can show

- **Ships**: every ship afloat on which you are the owner, a captain or crew: its name, state (sailing, at rest,
  at anchor, in transfer), compass heading, size, block count, weight, draft and whether it is overloaded, how many
  captains and crew it lists, how many holes are in its hull, whether it is taking on water, sinking or under attack,
  whether it sails in peace, whether someone is at the wheel, your role, and whether you may drop its anchor.
- **Fleet summary**: how many of those ships there are, how many you own, captain or crew, and how many are sailing
  or at anchor.

It never says who or what attacked a ship, and never shows a ship's position, another player's name or id, or anybody else's ships.

## What the app can do

- **Drop anchor**: the owner or a captain of a ship can drop its anchor from the app while they are online in the
  game. It goes through the same rule as the helm: a ship under way stops first, then anchors. At most six requests a
  minute.

## Notifications

The owner of a ship is told when it drops anchor, weighs anchor, or is moored. The message names the ship's
handle and how many crew it lists, nothing else.
