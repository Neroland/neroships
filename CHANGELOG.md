# Changelog

All notable changes to NeroShips are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project uses
[Semantic Versioning](https://semver.org/).

## [0.0.1-alpha.1]

Project scaffold.

### Added

- One entry point per loader (Fabric, NeoForge, Forge) for Minecraft 26.4.
- Hard dependency on Neroland Core 1.31.1 (accepts any Core from 1.31.1 below 2.0).
- The NeroShips creative tab (empty for now).
- `config/neroships.properties` with the `telemetryEnabled` opt-out.
- Anonymous, opt-out crash reporting, inert in this build (no reporting project is configured yet).
- Empty mixin configuration, Fabric access widener and access transformer, ready for later use.
- A plain JUnit test, a NeoForge server GameTest and a Fabric client game test (development only, never shipped).
