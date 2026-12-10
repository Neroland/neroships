import net.fabricmc.loom.api.fabricapi.FabricApiExtension
import za.co.neroland.gradle.nerolandNode

// A Fabric node (:fabric:<mc>). Everything shared - Loom, common/ source, Maven publishing, Neroland Core, Sentry,
// fabric.mod.json tokens, the wiki bundle, the access widener, runs, ecjCheck - is za.co.neroland.fabric; this file
// holds what NeroShips does differently.
plugins {
    id("za.co.neroland.fabric")
}

val node = nerolandNode
val mc = node.mc

// Client game test harness (Fabric API fabric-client-gametest-api-v1) - the 26.3 Fabric cell only.
// A separate `gametest` source set (fabric/src/gametest, its own fabric.mod.json) that Loom runs as a second mod in
// the `runClientGameTest` task. It is never part of sourceSets.main, so nothing here reaches the shipped jar.
// Server game tests are off so `check`/`build` never launch a game (NeoForge owns the server GameTests).
// Run: gradlew :fabric:26.3:runClientGameTest (opens a game window).
if (mc == "26.3") {
    (project.extensions.getByName("fabricApi") as FabricApiExtension).configureTests {
        createSourceSet.set(true)
        modId.set("neroships_clientgametest")
        enableGameTests.set(false)
        enableClientGameTests.set(true)
    }
}
