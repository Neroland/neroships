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
- floating labels over each, with how to take the wheel and open the helm screen over the ship afloat.

The footprint runs 15 blocks east and west of you, 24 blocks north and 1 block south, from 4 blocks below your feet
to 7 above. Running `/neroships gallery` again somewhere else clears the earlier gallery first.

## Clearing it

`/neroships gallery clear` moors the gallery's ship back into its place, then empties the whole footprint and removes
the labels. Nothing drops. If the ship cannot be moored back because something is in the way, the clear is refused
and the message names the ship; move what is in the way and try again. A ship you launched yourself from the moored
workboat is yours: moor it with `/neroships moor` before clearing, or it stays afloat.

## Screenshots

`/nshipsgallery capture [time]` is a client command for taking the same screenshots every time. It rebuilds the
gallery where you stand, stops the time and weather (it leaves the `advance_time` and `advance_weather` game rules
off), removes the labels, hides the HUD and saves a fixed set of views to `screenshots/neroships/`. `time` is `day`,
`noon` (the default), `night`, `midnight` or a tick count. `/nshipsgallery capture shot <name>` saves the current view
once.
