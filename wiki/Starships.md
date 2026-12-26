# Starships

An [airship](Airships.md) with a Star Drive aboard is a starship. From the top of the sky she leaves for another world,
with her whole hull, her cargo and everyone standing on her deck.

![A small starship over Greenxertz: the captain stands at the helm beside a Star Drive and a Lift Drive](images/starship-greenxertz.png)

## What you need

- A ship that flies: enough [Lift Drives](Airships.md#building-one) for her weight.
- A [Star Drive](Deck-Fittings.md#star-drive), charged. One is enough for a light ship; several share the cost.
- Somewhere to go. The Overworld is always on the list. The other worlds come from
  [Nerospace](https://www.curseforge.com/minecraft/mc-mods/nerospace): each planet and moon you have already reached by
  rocket, and each orbital station you own.

## Setting off

1. Take off and climb to within 24 blocks of the airship ceiling: height 276 with the server's usual settings. In the
   void where the stations float, any height will do.
2. Open the Star Chart: use a [Chart Table](Deck-Fittings.md#chart-table) aboard, or open the helm screen and choose
   **Route**, then **Star Chart**. Its top row says how far she still has to climb, how much charge her Star Drives hold
   and what a trip takes.
3. Pick a world on the chart and press **Set off**. A notice warns everyone aboard, and ten seconds later she leaves.

![The Star Chart: suns, planets and moons on their orbits, with Mars picked as the next stop](images/helm-stars.png)

## Reading the Star Chart

- A blue ring marks where the ship is.
- A gold ring marks the world of the next stop on her [route](Sailing.md#sailing-a-route), and a small gold flag every
  world with a stop. The next stop is picked for you when the chart opens.
- A dim world is one you have not visited yet. Go there by rocket first.
- Your own stations are on it. Nobody else's are.

Click a world, or step through them with Tab and press Enter. Below the chart is its name, whether it has air, and how
many stops of the route are there.

**Stay here** calls it off while the seconds run. So does sinking too low or running short of energy.

The ship's owner, her captains and operators may set off. The chart shows the worlds the one at the helm may visit, so a
captain who has been further can take the crew further.

## The journey

Everyone and everything standing aboard comes along: players, animals, dropped items. Sleepers wake and people in
seats stand up first. Whoever is not on deck stays behind.

She comes out at the top of the other world's sky, above the same place she left, or beside the station you chose. If the
next stop of her route is in that world she comes out over its berth instead, or on the side of the station it is on. There
she hovers at anchor until someone takes the wheel. If something is in the way she looks for room close by, and with no
room at all the journey is called off and costs nothing.

**A world marked "No air" needs a sealed suit and oxygen.** A ship's deck is open to the sky. The notice before she
leaves says so too.

She needs her Lift Drives over there as well, so keep some charge in them. The way home is the same: climb, **Star Chart**,
the Overworld.

## Routes across worlds

Save berths in as many worlds as you like on one [route](Sailing.md#sailing-a-route). When she docks at one stop the course
moves on to the next, and if that is in another world the panel at the wheel says how far to climb and which world to set
off for. Open the Star Chart, press **Set off**, and fly down to the berth on the other side.

![The panel at the wheel with a course for a berth on Mars](images/pilot-course-world.png)

## Energy

A Star Drive holds 1,000,000 NF. Fill it as you would a Lift Drive: coal or charcoal for 64,000 NF each, or
Neroland energy on any side. Right-click it with an empty hand to read its charge and what a trip takes.

A trip takes 1,000 NF for every tonne the ship weighs, and never less than 50,000. A 40 tonne boat goes twenty times on
one full drive; a 1,500 tonne ship needs two drives for a single trip.

## If the server stops part way

The ship is written down before she moves. After a crash the server finishes the journey or puts her back where she
was, so there is always exactly one of her, with everything aboard.

## Server settings

| Key | Default | What it does |
|-----|---------|--------------|
| `starEnergyPerTonne` | `1000` | Energy a journey takes for every tonne (0 to 100,000). `0` makes journeys free. |
| `starVisitedWorldsOnly` | `true` | Only worlds the one at the helm has already reached by rocket. `false` opens every Nerospace world. |

`airshipCeiling` sets how high the top of the sky is.
