# Commands

`/neroships privacy export` is for every player. All other `/neroships` commands need operator permission (game
master level). Day-to-day sailing needs no command: use the [Ship Helm](Ship-Helm.md).

| Command | What it does |
|---------|--------------|
| `/neroships privacy export` | Any player. Shows what NeroShips keeps about you (your role on each ship afloat that lists you) as JSON, with a button to copy it. Once every 10 seconds. |
| `/neroships moor [ship]` | Moors a ship at its current position, also after it has sailed (see [Mooring and Ship Storage](Mooring-and-Ship-Storage.md)). Without a number it moors the afloat ship with the lowest number. |
| `/neroships pilot [ship]` | Takes the wheel of a ship in your dimension from anywhere, whoever owns it (see [Sailing](Sailing.md)). Without a number it takes the afloat ship with the lowest number. A ship has one pilot: taking a piloted ship's helm replaces its pilot, and taking a second ship lets go of the first. |
| `/neroships pilot release` | Lets go of the ship you pilot. Logging out, dying, changing dimension and mooring the ship also let go. |
| `/neroships debug pose <x> <y> <z> <quarterTurns> [ship]` | Sets where a ship will moor: its helm on block `x y z`, turned `quarterTurns` (0 to 3) quarter turns clockwise from the heading it was launched at. Nothing moves until it is moored; a moving ship stops where it is first. |
| `/neroships danger <kind>` | Sends `razorfins`, `pirates`, a `grasper` or the `tidewyrm` after the ship you are aboard, as if she had sailed far enough (see [Dangerous Seas](Dangerous-Seas.md)). The ship needs an owner and open water. |
| `/neroships gallery` | Creative mode only. Builds the gallery north of you: a lit stone harbour with two moored workboats to launch with their Ship Helms, one of them joined to a pier, and a third workboat already afloat, turned to face north (see [Gallery](Gallery.md)). Everything in its footprint is replaced. Running it again elsewhere clears the previous gallery first. |
| `/neroships gallery clear` | Creative mode only. Moors the gallery's ship back into its place, then empties the whole gallery footprint and removes its labels; nothing drops. Refused, naming the ship, when the ship cannot be moored back. A ship you launched from the moored workboat is yours and is left alone. |

A ship's number is shown in the chat message when it is launched. Operators may also use every button on every
ship's helm screen (see [Crew and Roles](Crew-and-Roles.md)).
