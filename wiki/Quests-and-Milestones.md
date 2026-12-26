# Quests and Milestones

## Milestones

NeroShips records twelve milestones as Neroland Core player gates. They are records only: nothing in NeroShips or
anywhere else checks them to allow or refuse anything.

| Gate | Opens when |
|------|------------|
| `neroships:first_launch` | You own a newly launched ship. |
| `neroships:weighed_anchor` | You weigh a ship's anchor (credited to the pilot, else the owner). |
| `neroships:first_voyage` | You sail 256 blocks at the wheel in one session. |
| `neroships:first_docking` | A ship you are steering docks in a berth. |
| `neroships:route_completed` | At the wheel, you dock at the last stop still to call at on a [route](Sailing.md#sailing-a-route) of two stops or more. |
| `neroships:first_flight` | At the wheel, you take off in an [airship](Airships.md). |
| `neroships:first_journey` | You are aboard a [starship](Starships.md) when she reaches another world. |
| `neroships:first_mooring` | You moor a ship from its helm. |
| `neroships:named_ship` | You name a ship you own. |
| `neroships:first_crew` | You add a captain or crew member to a ship you own. |
| `neroships:big_ship` | You own a launched ship of 2,048 blocks or more. |
| `neroships:heavy_hauler` | You sail a ship of 300 tonnes or more that is not overloaded. |

NeroShips also fires the threshold channel `neroships:ships_launched` each time the world's total of launched ships
passes 1, 10, 25, 50, 100, 250, 500 or 1,000. Its scope is a dimension id, never a player or a place.

## The Ship's Log chapter

With NeroQuests installed, chapter **Ship's Log** (`neroships:ships_log`) adds 17 quests. NeroShips does not depend
on NeroQuests; the chapter is plain data that NeroQuests reads.

| Quest | Goal | Reward |
|-------|------|--------|
| Take the Helm | Craft a Ship Helm. | 50 XP and the starter rigging: 6 Rope Coils and 3 Canvas Bolts. |
| Cast Off | Launch a ship. | 100 XP, 4 Rope Coils. |
| Weigh Anchor | Weigh an anchor. | 75 XP. |
| Safe Harbour | Moor a ship. | 75 XP, 2 Bollards. |
| Into the Berth | Dock in a berth. | 75 XP, 4 Fenders. |
| Regular Service | Dock at every stop of a route in turn. | 150 XP, 2 Berth Markers. |
| Off the Water | Take off in an [airship](Airships.md). | 100 XP, 16 Coal. |
| Another Sky | Reach another world aboard a [starship](Starships.md). | 200 XP, 2 Void Crystals. |
| Christening | Name a ship. | 50 XP. |
| Maiden Voyage | Sail 256 blocks at the wheel. | 150 XP, a Captain's Log. |
| Ship's Company | Add a captain or crew member. | 100 XP, 2 Hammocks. |
| Fly the Colours | Craft a Pennant. | 50 XP. |
| Instruments | Craft a Binnacle and a Depth Sounder. | 150 XP, 4 Brass Fittings. |
| Ship of the Line | Own a ship of 2,048 blocks or more. | 300 XP, 8 Canvas Bolts. |
| Heavy Hauler | Craft 2 Cargo Crates and sail 300 tonnes. | 250 XP, 2 Tar Buckets. |
| Light the Harbour | Craft a Harbour Light. | 100 XP, 2 Berth Markers. |
| A Busy Harbour | The world launches its tenth ship. | 200 XP. |

The starter rigging is given through the quest hook gate `neroships:hook/starter_rigging`: it goes into your
inventory (or at your feet if it is full) as soon as you are online.

## Trophies

With a trophy mod that reads Neroland Core's trophy data, six trophies follow the milestones (Cast Off, Maiden Voyage,
Safe Harbour, Ship's Company, Ship of the Line, Heavy Hauler). Together they make the **Shipwright** collection, whose
completion awards **Old Salt**.
