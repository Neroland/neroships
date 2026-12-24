[![NeroLink App](https://img.shields.io/badge/NeroLink_App-Available_Now-60d4e8?style=for-the-badge)](https://nerolandmc.net/nerolink/) [![Explore the Neroland ecosystem](https://img.shields.io/badge/Explore-The_Neroland_Ecosystem-1a5a6c?style=for-the-badge)](https://nerolandmc.net/ecosystem/)

> 📱 **The NeroLink App — your Neroland world on your phone.** Check energy, alerts and machines live, claim quest rewards and search your storage without logging in. **[Get the app at nerolandmc.net →](https://nerolandmc.net/nerolink/)**
>
> 🌌 **Explore the Neroland ecosystem.** See how NeroShips fits together with the rest of the Nero mods — every mod, wiki and changelog in one place. **[View the ecosystem at nerolandmc.net →](https://nerolandmc.net/ecosystem/)** · [NeroShips on the website](https://nerolandmc.net/mods/neroships/)

---

# NeroShips

**Build a ship out of ordinary blocks, place a Ship Helm, and sail it away — as the same live blocks you built it from.**

NeroShips is the **ship mod** of the Neroland ecosystem. A ship here is not a model of your build and not a picture of it: it is the build itself. The chest on deck keeps its items, the furnace keeps its fuel, the lever stays pulled and the lamp it powers stays lit. The **Ship Helm** lifts the whole hull out of the world, the server steers it across the water, and mooring sets every block back down where the ship has sailed to.

Built on **Neroland Core**, the only mod it requires.

*(Alpha — 0.1.0-alpha.1, the first steps. This release is for trying the idea out: sailing is an operator tool for now, and ships carry whoever stands on deck, but only an operator can steer. See "Where it is going" below.)*

---

## What it does today

1. **The Ship Helm.** Place it on your build, facing the way the bow should point, and right-click it. A **launch preview** outlines what will sail, with the bow and the waterline, tells you what is in the way, and lets you cut off a pier or trim a side first. Every block joined to the helm face to face becomes the hull — by default up to **16,384 blocks** within **64 by 64** and **48 tall**, so a ship can have several decks. Nothing drops at launch, and a hull that is too big is refused with a message before anything moves.
2. **Ships that stay live blocks.** Block states and block contents go with the ship unchanged: containers keep their items, machines keep their state. A lamp on deck lights the deck, and the ship's colours follow the biome it sails through.
3. **Sailing.** Take the helm with `/neroships pilot` and steer with your movement keys: ahead, astern, turn, and jump to stop. The ship speeds up and slows down gently and turns about its helm. Its deck is solid: you, your animals and your dropped items stand and walk on it and are carried along as it sails and turns.
4. **Honest collisions.** The server tests every move. A ship stops at a quay, slides along a wall it meets at an angle, and needs water under its hull — it will not sail up a beach.
5. **Mooring.** `/neroships moor` sets the hull back into the world where the ship is, snapped to the block grid and turned to the nearest of the four headings, with every block turned to match. If something is in the way, mooring is refused and the message names the block.
6. **Never two ships, never none.** Every launch and mooring is written down before the first block moves. If the server stops part way, the next start finishes or undoes the move, so exactly one copy of your ship exists, with all its blocks and items.
7. **The harbour gallery.** `/neroships gallery` (creative, operators) builds a lit stone harbour with three workboats: two moored and ready to launch (one tied to a pier), one already afloat. `/neroships gallery clear` moors the ship back and removes the harbour.
8. **Ship content: 114 blocks and 7 items, all craftable.** Three Ship Helms (wood, brass and steel); caulked planks, deck planking in five finishes, hull plating in seven colours and copper sheathing, with stairs and slabs; masts and spars of wood and steel, sails you can furl and dye, pennants, signal flag lines, shrouds, a crow's nest, rope and ladders; wooden and steel doors and hatches, railings and chain railings, portholes and a gangway; cargo crates, barrel racks and sea chests that hold 27 stacks each; a ship's bell, a fog horn, a signal cannon that fires a blank, a signal lamp, a searchlight and lanterns; seats, benches, deck chairs, a mess table and a hammock; a binnacle, depth sounder and chart table that read the ship (a heading, a depth, a size — never coordinates); a capstan that drops and weighs the anchor for those allowed to steer; a funnel that smokes while the ship is under way; four figureheads, a propeller, a winch, a ventilator cowl, rope piles, cargo nets, a ship in a bottle and fenders; and for the quay, mooring posts, bollards, buoys that float, a harbour light, a harbour bell, pier lamps, cleats, tyre fenders, a pier nameboard and berth markers. Items include a sextant (your bearing, never your position), the captain's log (your own ships: name, role and state, never a place), the boatswain's whistle and the tar bucket. Every block is shown on a content wall in the harbour gallery. Seats work on a ship afloat too and travel with it (the hammock still waits for the ship to moor); an Anchor set aboard drops and weighs the anchor like the capstan; propellers turn while the ship is under way; and a renamed item letters a Pier Nameboard or Ship Plaque, while a plaque aboard shows the ship's own name.

## Where it is going

NeroShips is at the start of its voyage. Planned, in order:

- ⛵ **Ships for everyone** — a craftable Ship Helm, steering from the helm itself, and ships that carry their crew, passengers and animals.
- 👥 **Owners and crew** — who may pilot, moor and board a ship.
- 🎈 **Airships**, and later 🚀 **starships** that reach the worlds of Nerospace.

Plans change as the mod grows; the [changelog](https://github.com/Neroland/neroships/blob/main/CHANGELOG.md) always says what a release really contains.

## Server-friendly by design

- 🧭 **Steered, not simulated.** The server decides where a ship is each tick from its steering. There is no physics engine and no native library: plain Java on vanilla and Neroland Core.
- 🗺️ **Never loads a chunk to sail.** A ship does not sail into an area that is not loaded.
- 👀 **Sent only to players who can see it.** A ship's blocks and position go to players within view distance of it, and to nobody else.
- ⚙️ **Tunable.** Top speed, turn rate and the water depth a ship needs are server settings in `config/neroships.properties`.

## Privacy (POPIA / GDPR)

This version stores **no player data at all**. Ship storage records a ship's number, where its blocks are kept and where it is; nothing in it names or identifies a player. Who pilots a ship is kept in memory only while they pilot it. When ownership and crews arrive, they will be exportable and erasable through Neroland Core's `/neroland data eraseme`, and a ship's position will be shown only to its owner and crew.

> **Telemetry notice:** NeroShips includes opt-out, anonymous crash reporting via Sentry, with no personal data — never IPs, usernames, UUIDs, positions, world data or chat. Opt out by setting `telemetryEnabled=false` in `config/neroships.properties`. Full details: [PRIVACY.md](https://github.com/Neroland/neroships/blob/main/PRIVACY.md).

## Why it fits the ecosystem

- 🧩 **Built on Neroland Core** — shared config, safe world-data recovery, and its own creative tab.
- 🤝 **Works with what you build** — a hull is made of blocks, so blocks from other mods come aboard as they are, with their contents.
- 🧱 **Cross-loader** — NeoForge, Forge and Fabric on Minecraft **1.20 to 26.4.1**.

## Requirements & compatibility

- **Requires [Neroland Core](https://nerolandmc.net/mods/neroland-core/) 1.37.1 or newer** — install it alongside NeroShips (it loads first).
- **Minecraft** 1.20 to 26.4.1, on **NeoForge, Forge and Fabric** (Fabric also needs Fabric API).
- **Modpacks are allowed and encouraged** — any platform, no need to ask. Use the official files and credit *NeroShips by Neroland* with links to this page and the [GitHub repository](https://github.com/Neroland/neroships). Full terms: [LICENSE](https://github.com/Neroland/neroships/blob/main/LICENSE).

## Links

- 📖 **[Wiki](https://github.com/Neroland/neroships/wiki)** — the Ship Helm, sailing, mooring and ship storage, commands and the gallery.
- 💬 **[Discord](https://discord.gg/ArPXvYUzJG)** — chat, help, and sneak peeks.
- 🐞 **[Issues](https://github.com/Neroland/neroships/issues)** — bug reports and feature requests.
- 🔥 **[Also on CurseForge](https://www.curseforge.com/minecraft/mc-mods/neroships)**
- 🗒️ **[Changelog](https://github.com/Neroland/neroships/blob/main/CHANGELOG.md)**

---

*Created by Neroland. The project logo is generated by the project's own tooling.*
