# NeroShips

![NeroShips logo](art/logo/neroships_logo_400.png)

**NeroShips** is the ship mod of the Neroland mod family. You build a ship out of ordinary blocks, and it sails as
those same live blocks: drawn and collided where the ship is, steered by the server.

> **Status: 0.4.0.** The Ship Helm previews a hull and launches it into ship storage; its owner and captains take the wheel
> at the helm, sail it on water with a six-step engine telegraph, dock it in a berth, follow a saved route, carry paying passengers, cargo and colony freight along it, fly it with a Lift Drive aboard and dock it at a tower, take it to another world with a Star Drive, anchor it and moor it back, turned to any of the
> four headings, with every block and item kept. Each ship has an owner, captains and crew. Players, mobs and items
> stand on the deck and are carried with the ship. Far from harbour the seas are dangerous: she can be armed with Deck
> Cannons against sea monsters and pirate ships, or sail in peace. 121 ship blocks and 12 items (helms, planking and plating,
> railings, rigging and sails, seats, cargo, lamps, instruments, signals, name plates and harbour blocks) build and
> fit it out. See the [wiki](wiki/Home.md).

## Content

Every block and item is listed in `tools/content/design.py`, which generates the models, textures, loot tables,
recipes, tags and English names (`python3 tools/gen_textures.py`, then `python3 tools/gen_resources.py`; see
[tools/content/README.md](tools/content/README.md)). The Java registration reads the same table
(`registry/ContentTable`), and a unit test fails if the two disagree.

## Requirements

- Minecraft 1.20, 1.20.1, 1.20.2, 1.20.3, 1.20.4, 1.20.5, 1.20.6, 1.21.1, 1.21.3, 1.21.4, 1.21.5, 1.21.8, 1.21.10, 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4 or 26.4.1 (NeoForge from 1.20.2, Forge on every line but 1.20.5)
- Fabric (with Fabric API), NeoForge or Forge
- [Neroland Core](https://github.com/Neroland/neroland-core) 1.39.2 or newer (below 2.0)

NeroShips depends on Neroland Core and nothing else.

## Privacy

A ship afloat records its owner, captains and crew as UUIDs, its name and whether it runs as a ferry, until it is moored. See
[PRIVACY.md](PRIVACY.md) for what is stored, for how long, and how to export or erase it.

## Building

```text
./gradlew :neoforge:26.4:build :fabric:26.4:build :forge:26.4:build
./gradlew :fabric:26.4:ecjCheck
```

Build each cell explicitly (`:<loader>:<minecraft>:build`); a plain `build` is not supported. The matrix is the same
as Neroland Core's: Fabric on every line in `mc_versions` (1.20 to 26.4.1), NeoForge from 1.20.2 and Forge on every
line but 1.20.5. Every line from 1.20 to 26.4.1 is ported. Neroland Core is resolved from
`mavenLocal()` or GitHub Packages, see [USING-CORE.md](USING-CORE.md).

Tests:

```text
./gradlew :neoforge:26.4:test               # plain JUnit (also part of :neoforge:26.4:build)
./gradlew :neoforge:26.4.1:runGameTestServer  # server GameTests (development only)
./gradlew :fabric:26.4.1:runClientGameTest    # client game test (opens a game window)
```

## License

All Rights Reserved; modpacks allowed. See [LICENSE](LICENSE).
