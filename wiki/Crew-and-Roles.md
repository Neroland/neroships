# Crew and Roles

Every ship afloat has an owner, up to 16 captains and up to 32 crew. What a player may do aboard depends on their
role. The server decides every one of these checks; the game never takes your client's word for it.

## Roles

| | Owner | Captain | Crew | Anyone else |
|---|:-:|:-:|:-:|:-:|
| Take the wheel, weigh and drop anchor, moor | yes | yes | no | no |
| Set the home berth, change the route, set a course | yes | yes | no | no |
| See the ship's route | yes | yes | yes | no |
| Run the ship as a [ferry](Sailing.md#running-a-ferry) and set the fare | yes | no | no | no |
| Take a ferry ticket | rides free | rides free | rides free | yes |
| Break and place blocks on the ship | yes | yes | no | no |
| Open the ship's chests, barrels, furnaces and other containers | yes | yes | yes | no |
| Use the ship's other blocks (doors, levers, buttons) | yes | yes | yes | while **Visitors** is on |
| Open the helm screen and see the ship's state | yes | yes | yes | yes |
| Rename the ship, change Visitors, add and remove captains and crew | yes | no | no | no |

Anyone may walk on a ship's deck and is carried with it, whatever their role.

**Visitors** is on for a new ship: players who are not crew may use doors, levers and buttons aboard, but never its
containers. The owner turns it off on the helm screen to let only the crew touch anything.

Server operators may do everything on every ship. They do not appear on a ship's lists.

## Owning a ship

- The player who launches a ship owns it.
- A ship without an owner (one launched before owners existed, the gallery's ship, or one whose owner's data was
  erased) is open to everyone: anyone may sail it, use it and moor it. Anyone may **Claim** it on the helm screen and
  becomes its owner, with empty lists. On a server with a land-claim mod you may claim a ship only where you may
  build.
- Ownership lasts while the ship is afloat. When a ship is moored it becomes blocks again, and its owner, name,
  lists, route and ferry settings are gone; whoever launches it next owns it.

## Adding captains and crew

On the helm screen, the owner opens **Crew**, types the name of a player who is online, and presses **Add captain**
or **Add crew**. A player is on one list at most: adding a crew member as captain moves them. **Remove** takes a
player off. The screen shows the names on the lists to the owner only.

If someone loses the right to steer while at the wheel (they are removed as captain, say), they are taken off the
wheel within a second.

## What is stored

A ship's record keeps its owner, captains and crew as game account ids (UUIDs), never names; names are looked up
only to show them on the owner's screen. The name given to a ship is kept with it, and so are its home berth, route and ferry settings. All of this goes when the ship
moors. `/neroships privacy export` shows you what NeroShips keeps about you; Neroland Core's data erasure takes you off
every ship, and a ship you owned loses its owner, lists, name, route and ferry settings. See `PRIVACY.md` in the repository for the full
notice.
