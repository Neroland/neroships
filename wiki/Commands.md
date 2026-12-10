# Commands

All `/neroships` commands need operator permission (game master level).

| Command | What it does |
|---------|--------------|
| `/neroships moor [ship]` | Moors a ship at its current position, also after it has sailed (see [Mooring and Ship Storage](Mooring-and-Ship-Storage.md)). Without a number it moors the afloat ship with the lowest number. |
| `/neroships pilot [ship]` | Takes the helm of a ship in your dimension (see [Sailing](Sailing.md)). Without a number it takes the afloat ship with the lowest number. A ship has one pilot: taking a piloted ship's helm replaces its pilot, and taking a second ship lets go of the first. |
| `/neroships pilot release` | Lets go of the ship you pilot. Logging out, dying, changing dimension and mooring the ship also let go. |
| `/neroships debug pose <x> <y> <z> <quarterTurns> [ship]` | Sets where a ship will moor: its helm on block `x y z`, turned `quarterTurns` (0 to 3) quarter turns clockwise from the heading it was launched at. Nothing moves until it is moored; a moving ship stops where it is first. |
| `/neroships gallery` | Creative mode only. Builds the gallery north of you: a lit stone harbour with a moored workboat to launch with its Ship Helm and a second workboat already afloat, turned to face north (see [Gallery](Gallery.md)). Everything in its footprint is replaced. Running it again elsewhere clears the previous gallery first. |
| `/neroships gallery clear` | Creative mode only. Moors the gallery's ship back into its place, then empties the whole gallery footprint and removes its labels; nothing drops. Refused, naming the ship, when the ship cannot be moored back. A ship you launched from the moored workboat is yours and is left alone. |

A ship's number is shown in the chat message when it is launched.
