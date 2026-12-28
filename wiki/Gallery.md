# Gallery

The gallery is a creative-mode showcase of what NeroShips can do, for operators. It is meant for a test world or a
creative build area: it replaces everything in its footprint.

## Building it

Stand where you want the harbour's south quay and run `/neroships gallery`. North of you it builds:

- a stone harbour 31 blocks wide and 38 deep, with a basin of water three blocks deep and sea lanterns along the
  basin's edge;
- a **moored workboat** on the west side of the basin: an 11 by 5 plank deck with a Ship Helm, a chest with known
  items, a furnace with fuel and ore, and a lever, redstone dust and a redstone lamp. Right-click its helm
  for the [launch preview](Ship-Helm.md#the-launch-preview) and launch it: the ship is then yours;
- a second **moored workboat** north of it, joined to the quay by a pier. Its launch preview shows the whole quay as
  part of the hull; cut the pier where it meets the boat and she is ready to launch;
- a **ship afloat** on the east side: the same workboat, launched by the gallery and turned to face north, drawn
  from ship storage like any ship that has sailed. It has **no owner**, so anyone may sail it. Walk onto its deck
  from the quay, right-click its helm to take the wheel, and sneak and right-click the helm with an empty hand to
  open the helm screen and weigh anchor (see [Sailing](Sailing.md)). Its chest, furnace and lever work as on land,
  and you can break and place blocks on it (see [Using a Ship](Using-a-Ship.md));
- a **berth** on the east quay beside it: a [Berth Marker](Harbour.md#berth-marker) set to take the ship afloat. Take
  the wheel, tap ahead, then stop: she docks there by herself. The berth is already her home and the first stop of
  her route, on the helm screen's Route page. A [Cargo Hoist](Harbour.md#cargo-hoist) beside the marker loads the
  goods in its barrel into the crate on her deck when she docks;
- floating labels over each, with how to take the wheel and open the helm screen over the ship afloat;
- a **content wall** on the quay west of the basin: every NeroShips block once, and every item in an item frame, in
  eight north-south columns. Each column has a walkway on its east side, the exhibits one every two blocks facing the
  walkway, and a two-high spruce wall behind them that the wall fittings and frames hang on. A label floats over the
  first exhibit of each group, in the same groups as the wiki pages (Helms, Deck planking, Hull plating, Rigging,
  Railings, windows and ways through, Deck fittings, Decoration, Harbour, Items). The blocks are set as placed, not
  fixed: you can use them (sit on the chair, open the crate, ring the bell, furl the sail);
- a **fleet basin** east of the harbour and reaching north of it: a deep basin inside a stone quay with sea
  lanterns, three larger ships with several decks, a holed launch, an airship and a pirate brig, bows east, built from NeroShips blocks:
  - a **two-deck coaster**, 21 blocks long: caulked planks and a teak deck, a hold of cargo crates, a wheelhouse
    aft with brass portholes and the Brass Helm, a stern lantern, brass railings and one mast with a sail (about
    210 t);
  - a **three-deck tall ship**, 41 blocks long: dark planking, stone ballast in the bilge, a hold of barrel racks and
    crates, a gun deck with portholes, shrouds from the gun deck up, a stern cabin with the wooden Ship Helm before
    it, three wooden masts with spars and sails, a crow's nest on the fore mast, a pennant on the main mast and a
    lion figurehead on the bow (about 1,040 t);
  - a **four-deck steamer**, 57 blocks long: green hull plating above the waterline, an engine hold of furnaces
    and iron boilers, a cargo deck, a passenger deck lined with steel portholes, and a white bridge with the Steel
    Helm, steel railings and a yellow plated stack capped by a funnel (about 3,540 t);
  - a **holed launch** east of the coaster, 13 blocks long: a small open boat with a cobblestone bottom, caulked plank
    sides and the Brass Helm, with a hole two blocks tall in its port side below the waterline (about 90 t);
  - an **airship** docked in the air at a stone tower on the south quay, 15 blocks long: a planked hull hung by four
    masts under a wool envelope, with the Brass Helm and two charged Lift Drives and a charged [Star Drive](Starships.md) (about 82 t). A ladder leads up to
    the tower's Berth Marker, and the airship lies there without using energy (see [Docking at a
    tower](Airships.md#docking-at-a-tower)).
  - a **pirate brig** north of the steamer, 31 blocks long: a dark hull, two masts with black sails and four
    [Deck Cannons](Dangerous-Seas.md#deck-cannons) a side, with four corsairs posed on her deck;
  - north of her the **sea monsters**, posed in the water: a Grasper, two Razorfins and the Tidewyrm. They and the
    corsairs do nothing and can't be hurt. On Peaceful difficulty Minecraft removes them.

![The pirate brig and the sea monsters](https://raw.githubusercontent.com/Neroland/neroships/main/art/gallery/neroships_gallery_16_sea_monsters.png)

  The gallery launches them one after another, which takes a few seconds; until then they stand in the basin as
  blocks. Afloat they have no owner, so anyone may sail them, and each floats as deep as its weight makes it, the
  steamer deepest (see [Weight and Draft](Weight-and-Draft.md)). A label over each gives its name, its weight and its
  draft. The holed launch starts to fill as soon as it is afloat and within a minute has gone down to the bottom of
  the basin (see [Flooding and Sinking](Flooding-and-Sinking.md)).

The harbour and content wall's footprint runs 39 blocks west and 15 blocks east of you, 36 blocks north and 1 block
south, from 4 blocks below your feet to 7 above. The fleet basin's runs from 16 to 84 blocks east of you and from 70
blocks north to 1 block south, from 10 blocks below your feet to 26 above. Running `/neroships gallery` again
somewhere else clears the earlier gallery first.

## Clearing it

`/neroships gallery clear` removes the fleet's ships, moors the gallery's workboat back into its place, then
empties the whole footprint, fleet basin included, and removes the labels and item frames. It is refused while a ship
is still being launched or moored; try again a moment later. Nothing drops. If the ship cannot be moored back because
something is in the way, the clear is refused
and the message names the ship; move what is in the way and try again. A ship you launched yourself from a moored
workboat is yours: moor it with `/neroships moor` before clearing, or it stays afloat.

## Screenshots

`/nshipsgallery capture [time]` is a client command for taking the same screenshots every time. It rebuilds the
gallery where you stand, stops the time and weather (it leaves the `advance_time` and `advance_weather` game rules
off), removes the labels, hides the HUD and saves a fixed set of views (the harbour, the workboats, the ship afloat, the content wall and its deck fittings, the fleet and the
steamer's bow) to `screenshots/neroships/`. `time` is `day`,
`noon` (the default), `night`, `midnight` or a tick count. `/nshipsgallery capture shot <name>` saves the current view
once.
