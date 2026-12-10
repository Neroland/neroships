# Commands

All `/neroships` commands need operator permission (game master level).

| Command | What it does |
|---------|--------------|
| `/neroships moor [ship]` | Moors a ship at its current position, also after it has sailed (see [Mooring and Ship Storage](Mooring-and-Ship-Storage.md)). Without a number it moors the afloat ship with the lowest number. |
| `/neroships pilot [ship]` | Takes the helm of a ship in your dimension (see [Sailing](Sailing.md)). Without a number it takes the afloat ship with the lowest number. A ship has one pilot: taking a piloted ship's helm replaces its pilot, and taking a second ship lets go of the first. |
| `/neroships pilot release` | Lets go of the ship you pilot. Logging out, dying, changing dimension and mooring the ship also let go. |
| `/neroships debug pose <x> <y> <z> <quarterTurns> [ship]` | Sets where a ship will moor: its helm on block `x y z`, turned `quarterTurns` (0 to 3) quarter turns clockwise from the heading it was launched at. Nothing moves until it is moored; a moving ship stops where it is first. |
| `/neroships gallery` | Builds the gallery workboat beside you: an 11 by 5 plank deck with a Ship Helm, a chest with known items, a furnace with fuel and ore, and a lever, redstone dust and a redstone lamp. It is raised two blocks so the hull touches nothing else; launch it with its helm. Refused, naming the cell, when the space is not empty. Running it again elsewhere removes the previous workboat. |
| `/neroships gallery clear` | Removes what is left of the gallery workboat where it was built. Only blocks the workboat placed are removed, nothing drops; a moored workboat somewhere else is left alone. |

A ship's number is shown in the chat message when it is launched.
