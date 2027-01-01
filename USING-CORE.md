# Using Neroland Core

NeroShips hard-depends on **Neroland Core** and on nothing else. The other Nero mods reach NeroShips, and NeroShips
reaches them, only through Core's APIs and event buses.

## Version pin and floor

`nerolandcore_version` in `gradle.properties` (currently **1.42.0**) is the Core version NeroShips compiles
against. Every manifest derives its floor from it, so the loader refuses a Core older than the one NeroShips was
built against:

- NeoForge / Forge: `versionRange = "[${nerolandcoreVersion},2.0)"`
- Fabric: `"nerolandcore": ">=${nerolandcore_version} <2.0.0"`

Pin a **tagged** Core release, never a working-tree version.

## Resolving Core

Core is consumed per cell as `za.co.neroland.nerolandcore:nerolandcore-<loader>-<mc>:<version>`, resolved from:

1. `mavenLocal()` — run Core's `publishToMavenLocal` for local development, or
2. GitHub Packages (the `za.co.neroland.*` loader plugins add the repository) — needs `gpr.user` / `gpr.key`
   Gradle properties, or `GITHUB_ACTOR` / `GITHUB_TOKEN` in the environment (CI has both).

## Core APIs NeroShips uses

| Core API | Used for |
|----------|----------|
| `config.ConfigSchema` / `ConfigManager` / `ConfigValue` | `config/neroships.properties` |
| `energy.EnergyBuffer` / `NeroEnergyStorage`, `nerolandcore:energy` lookup | The Lift Drive's and Star Drive's buffers (insert only) and their registration on each loader |
| `economy.CurrencyApi` / `CoreCurrencies` | Ferry fares: `hasRealProvider`, `getBalance` and one `transfer` from passenger to owner, or to the company the owner chose (source `neroships`, reason `ferry_fare`). With no provider, trips are free |
| `economy.Businesses` | The companies a ship's owner may collect fares for (`server/Ferries`). Only the account number is stored; `payee` falls back to the owner |
| `map.MapLayerRegistry.system`, `MapBody` | The Star Chart draws the system chart Nerospace offers through Core's map API, asked as the player at the helm |
| `freight.Freight` / `FreightProvider` / `FreightHold` | Colony freight: the carrier `neroships:ship` (`server/ShipFreight`). Goods in care are kept in a `FreightHold` in `data/neroships/freight.dat`; the GameTest runs Core's `FreightConformance` |
| `deed.Deeds` | Tells Core each time a player docks on a route, beats pirates or a sea monster, collects salvage or makes a star journey (`progression/ShipDeeds`). Nothing is stored |
| `registry.RegistrationProvider` | Cross-loader registration (the creative tab so far) |

A Cargo Hoist also reads NeroLogistics' public API (`insertIntoNetwork`) when that mod is installed; see
`compat/nerologistics`. The Star Chart reads Nerospace's public API (its planets, the ones the player at the helm has
visited, and the stations they own) when that mod is installed; see `compat/nerospace`. Neither is a dependency.

NeroShips adds nothing to Core's creative tab and nothing to Core's network channel. `data.SavedDataRecovery`,
`data.PlayerDataErasure` and the HUD notification stack (`client.notify.NeroNotifications`) come into use with the
first store and the first on-screen notice.
