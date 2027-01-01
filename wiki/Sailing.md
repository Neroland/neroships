# Sailing

A launched ship sails as its own blocks: the hull stays in [ship storage](Mooring-and-Ship-Storage.md), and players
near the ship see those blocks where the ship is, turned to its heading. Anyone and anything standing on the deck is
carried along.

## Taking the wheel

Right-click the ship's [Ship Helm](Ship-Helm.md) to take the wheel; the ship's owner and captains may (see
[Crew and Roles](Crew-and-Roles.md)). A ship lies at anchor after it is launched: sneak and right-click the helm with
an empty hand and press **Weigh anchor** on the helm screen before you sail. Operators can also take the wheel from
anywhere in the ship's dimension with `/neroships pilot`.

To leave the wheel, **sneak**, right-click the helm again, or press **Leave the wheel** on the helm screen. When
nobody is at the wheel, the ship slows to a stop and drops anchor. Logging out, dying, changing dimension and mooring
the ship also take you off the wheel. A ship has one person at the wheel at a time.

## The engine telegraph

The ship's speed is set by a telegraph with six steps:

**Full astern, Slow astern, Stop, Slow ahead, Half ahead, Full ahead.**

| Key | What it does |
|-----|--------------|
| Forward (tap) | One step ahead. |
| Back (tap) | One step astern. |
| Left / Right (hold) | Turn anticlockwise / clockwise about the helm. |
| Jump (hold) | Telegraph to Stop, and brake hard: a halt in half a second from top speed. Aboard an [airship](Airships.md) it climbs instead, and sprint descends. |
| Sneak | Leave the wheel. |

A ship of up to 40 tonnes gathers way gently, reaching top speed in two seconds from rest, and eases off over four
seconds when you ring a slower step; turning about (ahead to astern) brakes first. Astern tops out at half speed. A
heavier ship is slower to gather way, to stop and to turn, and has a lower top speed: see
[Weight and Draft](Weight-and-Draft.md). While you have the wheel
your own character stays put: the movement keys only steer the ship, and you cannot walk or jump until you leave the
wheel. The ship still carries you with it.

## At anchor

A ship at anchor does not move: its position is locked and the telegraph does nothing. A ship drops anchor:

- right after it is launched;
- when the person at the wheel leaves it (the ship brakes to a stop first);
- when someone allowed to presses **Drop anchor** on the helm screen (again, it stops first).

**Weigh anchor** on the helm screen frees it. Whether a ship is at anchor is saved with it, so it stays at anchor
across a server restart.

## The pilot panel

While you have the wheel, a small panel in the corner of the screen shows the ship's heading (compass point and
degrees), its speed in blocks a second, the telegraph step, whether it is under way, anchoring or at anchor, and its
weight and draft (with a warning when it is overloaded). An [airship](Airships.md) adds its height, the room below it
and its lift energy. It
sits with Neroland Core's notifications, which also show NeroShips' short messages (anchor down, something in the
way, water too shallow, and so on).

The ship's top speed, its turn rate and the water it needs are server settings: `shipTopSpeed`, `shipTurnRate`,
`minWaterDepth` and `keelClearance` (see the configuration on the [home page](Home.md)).

## Docking in a berth

A [Berth Marker](Harbour.md#berth-marker) on a pier marks where a ship should lie. Within 48 blocks of one, the pilot
panel adds the berth's name, whether you can use it, and the way to go: blocks ahead or astern, blocks to the left or
right, and how far to turn. The place your ship will lie is drawn on the water, green when it is free.

![A ship at the wheel beside a berth: the panel says Stop here to dock and the ship's place is outlined in green](images/berth-guide.png)

1. Steer towards the outline and slow down.
2. Within 8 blocks of the place and 30 degrees of its heading, the panel says **Stop here to dock**. Set the telegraph
   to **Stop**.
3. The ship eases herself in, turns to line up, and drops anchor when she is exactly in place.

![The ship docked at the pier, at anchor](images/berth-docked.png)

Press any steering key while she is docking to take her back. Every step passes the same tests as steering, so a
docking ship never pushes through a block; if something is in the way for two seconds she stops and tells you. The
panel says why a berth cannot be used: another ship is in it, something is in the way, the water is too shallow, or it
is too small. A docked ship lies square to the grid, so she moors exactly where she is.

Berths on towers are for airships in the air: see [Docking at a tower](Airships.md#docking-at-a-tower).

To leave, weigh anchor and sail. She docks again only once she has been under way.

## Sailing a route

A ship can remember one home berth and a route of up to eight stops. You teach her by sailing there: dock in a berth,
open the [helm screen](Ship-Helm.md#the-helm-screen), press **Route**, then **Set home berth** or **Add this berth**.

![The Route page of the helm screen: the home berth and three stops with their distances, and the buttons for her cargo, to sail to and to remove each](images/helm-route.png)

Press **Sail to** beside a berth to set a course for it. You still steer; the pilot panel names the berth and shows how
far it is, its compass direction and how far to turn.

![The pilot panel on a course: To Northport, 772 m north-east, 52 degrees to the right](images/route-panel.png)

- Dock at the stop you are heading for and the course moves on to the next one. After the last stop it starts again at
  the first, so a ferry keeps going round.
- A course for the home berth ends when you dock there.
- Near the berth itself, the docking guide takes over from the course.
- **Clear course** stops the guidance and keeps the route. **X** takes a berth off the list.
- *Marker gone* means the berth marker is no longer there; a world's name means the berth is there, and a
  [starship](Starships.md#routes-across-worlds) can take the route to it.

The ship's owner and captains may change the route, and her crew can see it. Nobody else can. The home berth and
route last as long as the ship is afloat: [mooring](Mooring-and-Ship-Storage.md) forgets them.

## Carrying cargo

A ship can load at one berth and unload at the next. Each berth needs a [Cargo Hoist](Harbour.md#cargo-hoist) with a
container beside it.

1. Put a [Cargo Crate](Deck-Fittings.md#cargo-crate), a Cargo Barrel Rack or a barrel aboard. These are her holds.
   NeroStorage's freight crates count too. Chests are never touched, so keep your own things in one.
2. Open the [helm screen](Ship-Helm.md#the-helm-screen) and press **Route**. Press the **Cargo** button beside a berth
   until it says what you want: **Load** brings goods from the pier aboard, **Unload** puts everything in her holds
   ashore, and **Cargo** leaves them alone.
3. Dock there. The hoists start by themselves, and a notice tells you how much they moved.

If you change the order while she lies in that berth, the hoists start on it at once.

The hoists stop when there is nothing left to move or no room for it, and when she sails. They stop loading when she is
too heavy for her hull: see [Weight and Draft](Weight-and-Draft.md). To choose what goes aboard, put only that in the
container beside the hoist. A home berth that is also a stop on the route follows the stop's order.

## Carrying colony freight

With NeroColonies, a trade lane between two colonies can send its goods by ship.

1. Put a [Berth Marker](Harbour.md#berth-marker) inside each colony's claim.
2. Save both berths on one ship's route, or one of them as her home berth.
3. Leave **Visitors may use blocks** switched on. A ship closed to visitors takes no freight.
4. Dock at the sending colony, then at the other one.

Goods sent by ship wait at the pier until such a ship docks, and come aboard by themselves. They arrive when she docks at
the other colony. If goods turn up while she already lies in the berth, they come aboard while someone is at the wheel. A
notice tells you how many shipments she took or brought, and the Route page shows how many are aboard.

Freight needs no hoist, takes no room in the ship's holds and adds no weight. One ship carries up to four shipments, each
of up to 27 stacks. A [starship](Starships.md) can carry freight between worlds in the same way.

Freight is never lost. It goes back to the colony that sent it when:

- the ship is moored, or the berth is taken off her route;
- she has had it aboard for seven Minecraft days;
- it has waited five minutes with no ship that could take it.

## Running a ferry

The owner of a ship can carry passengers along her route for a fare. She needs a route of two stops or more, and
**Visitors may use blocks** switched on.

1. Fit a [Ticket Box](Deck-Fittings.md#ticket-box) aboard, where passengers can reach it.
2. Open the [helm screen](Ship-Helm.md#the-helm-screen), press **Route**, then **Ferry**.
3. Switch on **Carry passengers along the route** and set the fare for a trip to the next stop.
4. Set a course and sail. The page counts the passengers aboard and the tickets taken; it never says who they are.

![The Ferry page of the helm screen: carrying passengers switched on, a fare of 25, and the next stop, passengers and tickets](images/helm-ferry.png)

As a passenger:

- When you step aboard, a notice shows the next stop and the fare.
- Use the Ticket Box to see the price, and use it again to take a ticket. Nothing is paid yet, but you need enough
  credits to take one.
- You pay when she docks at that stop with you still aboard. The owner is told how much came in and from how many.
- Step off early, log out, or sail with a captain who never gets there, and you pay nothing.
- A ticket is for one trip at the price you were shown, even if the fare changes on the way.

![A passenger takes a ticket to Northport for 25 credits at the Ticket Box](images/ticket-taken.png)

The ship's own captains and crew ride free. Fares are in credits, so they need a mod that provides them, such as
NeroEconomy; on a server without one every trip is free. The server setting `maxFerryFare` (1,000 by default) caps
the fare. The ferry settings last as long as the ship is afloat.

### Letting a company collect the fares

If you belong to a company, for example one from NeroEconomy, and may manage its shops, the Ferry page has one more
row: **Fares go to**. Press the button to choose yourself or one of your companies. Passengers pay the same and are not
told who collects. Only the owner of the ship sees the row. If the company closes or you leave it, the fares come to you
again.

![The Ferry page with "Fares go to" and a company chosen](images/helm-ferry-company.png)

## What stops a ship

Every tick the server tests where the ship would be next. Each hull block, turned to the ship's heading, must not
overlap a block in the world (water and lava do not count, and a block only touching the hull is fine), and under
every block of the hull's lowest layer there must be water from the ship's waterline down to its draft plus
`keelClearance` blocks, and at least `minWaterDepth` blocks of it (see [Weight and Draft](Weight-and-Draft.md)). A
ship many decks tall is tested deck by deck, so a bridge or ledge stops it only where it meets its blocks. A move that fails is
not made. The ship then tries the move without the turn, the turn without the move, and the move along each
direction alone, so a ship meeting a wall at an angle slides along it, and one turning beside a quay keeps moving.

A ship never sails into an area that is not loaded: the move is refused, and no chunk is ever loaded for it. A ship
launched on dry land stays put unless `minWaterDepth` is `0` or it can fly. In the air only blocks stop a ship: it needs
no water under it. See [Airships](Airships.md).

A sailing ship's position is saved when it stops and every five seconds while it moves, and before it moors or the
server stops. `/neroships moor` moors the ship where it has sailed to.

## Rising and falling

A ship afloat floats as deep as its weight makes it, and rises and falls gently on the water: a light ship about an
eighth of a block, a heavy one less and more slowly. Everything on the deck rises and falls with it. The server
setting `shipBobbing` scales the bob, and 0 holds ships still. A ship sailing at speed throws up spray at its bow and
stern. See [Weight and Draft](Weight-and-Draft.md).

## On board

A ship's blocks are solid wherever the ship is: players, mobs, armour stands and dropped items stand, walk, jump and
land on its deck, climb its steps, slabs and stairs as they would on land, and take fall damage only as far as they
fell onto it. Sneaking stops you at the deck's edge.

Whatever stands on the deck, or is in the air no more than 3 blocks above it (in the middle of a jump, say), moves
and turns with the ship about its helm, so it keeps its place on board. Standing on a roof or bridge above the
deck does not carry you; standing on the ship's own roof does. Entities never stop a ship: it sails through them.

At a heading between the four quarter turns, each block collides as the box that encloses it, up to about a fifth
of a block wider at each side than the block you see. The height of the deck is always exact.

When the ship moors, mobs, armour stands and items on board are set down at the same place on the moored deck.

The ship's blocks work while it is afloat: open its chests, pull its levers, break and place blocks. See
[Using a Ship](Using-a-Ship.md).

## Who sees a ship

A player in the ship's dimension within their view distance of it is sent the ship's blocks (every chunk of a ship
that spans several), its position, heading and weight, and sees it move smoothly. A player further away, or in another dimension, is sent nothing about it. The
ship is lit by its own light (a lamp on deck lights the deck), and its colours follow the biome under it.

Who is at the wheel, and who is on board, is kept in memory only while it lasts. A ship's owner and crew are saved
with the ship; see [Crew and Roles](Crew-and-Roles.md).
