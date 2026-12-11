# Gallery

The gallery is a creative-mode showcase of what NeroShips can do, for operators. It is meant for a test world or a
creative build area: it replaces everything in its footprint.

## Building it

Stand where you want the harbour's south quay and run `/neroships gallery`. North of you it builds:

- a stone harbour 31 blocks wide and 26 deep, with a basin of water three blocks deep and sea lanterns along the
  basin's edge;
- a **moored workboat** on the west side of the basin: an 11 by 5 plank deck with a Ship Helm, a chest with known
  items, a furnace with fuel and ore, and a lever, redstone dust and a redstone lamp. Right-click its helm to launch
  it: the ship is then yours;
- a **ship afloat** on the east side: the same workboat, launched by the gallery and turned to face north, drawn
  from ship storage like any ship that has sailed. It has **no owner**, so anyone may sail it. Walk onto its deck
  from the quay, right-click its helm to take the wheel, and sneak and right-click the helm with an empty hand to
  open the helm screen and weigh anchor (see [Sailing](Sailing.md)). Its chest, furnace and lever work as on land,
  and you can break and place blocks on it (see [Using a Ship](Using-a-Ship.md));
- floating labels over each, with how to take the wheel and open the helm screen over the ship afloat;
- a **fleet basin** east of the harbour and reaching north of it: a deep basin inside a stone quay with sea
  lanterns, and three larger ships with several decks, bows east, built from ordinary blocks:
  - a **two-deck coaster** (21 blocks long), about 290 tonnes;
  - a **three-deck tall ship** (41 blocks long) with masts and sails of wool, about 1,330 tonnes;
  - a **four-deck steamer** (57 blocks long) with funnels, about 3,540 tonnes.

  The gallery launches them one after another, which takes a few seconds; until then they stand in the basin as
  blocks. Afloat they have no owner, so anyone may sail them, and each floats as deep as its weight makes it, the
  steamer deepest (see [Weight and Draft](Weight-and-Draft.md)). A label over each gives its name, its weight and its
  draft.

The harbour's footprint runs 15 blocks east and west of you, 24 blocks north and 1 block south, from 4 blocks below
your feet to 7 above. The fleet basin's runs from 16 to 84 blocks east of you and from 49 blocks north to 1 block
south, from 10 blocks below your feet to 26 above. Running `/neroships gallery` again somewhere else clears the earlier gallery first.

## Clearing it

`/neroships gallery clear` removes the fleet's three ships, moors the gallery's workboat back into its place, then
empties the whole footprint, fleet basin included, and removes the labels. It is refused while a ship is still being
launched or moored; try again a moment later. Nothing drops. If the ship cannot be moored back because something is in the way, the clear is refused
and the message names the ship; move what is in the way and try again. A ship you launched yourself from the moored
workboat is yours: moor it with `/neroships moor` before clearing, or it stays afloat.

## Screenshots

`/nshipsgallery capture [time]` is a client command for taking the same screenshots every time. It rebuilds the
gallery where you stand, stops the time and weather (it leaves the `advance_time` and `advance_weather` game rules
off), removes the labels, hides the HUD and saves a fixed set of views to `screenshots/neroships/`. `time` is `day`,
`noon` (the default), `night`, `midnight` or a tick count. `/nshipsgallery capture shot <name>` saves the current view
once.
