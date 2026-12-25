import za.co.neroland.gradle.nerolandNode

// A NeoForge node (:neoforge:<mc>). Everything shared - ModDevGradle, common/ source, Maven publishing, Neroland
// Core, Sentry JarJar, unit tests, neoforge.mods.toml tokens, the wiki bundle, the access transformer, runs,
// ecjCheck - is za.co.neroland.neoforge; this file holds what NeroShips does differently.
plugins {
    id("za.co.neroland.neoforge")
}

val node = nerolandNode
val mc = node.mc

// NeroLogistics and Nerospace, compileOnly against their public APIs (compat/nerologistics, compat/nerospace); never
// shipped or required.
dependencies {
    node.siblingCompileOnly("nerologistics", rootProject.property("nerologistics_version").toString())
    node.siblingCompileOnly("nerospace", rootProject.property("nerospace_version").toString())
}

// Server GameTest harness - the 26.4 NeoForge cell only. A separate `gametest` source set (neoforge/src/gametest,
// its own neoforge.mods.toml, mod id neroships_gametest) loaded only by the gameTestServer run, so nothing in it
// reaches the shipped jar. Run: gradlew :neoforge:26.4.1:runGameTestServer (exits non-zero on a failed test).
if (mc == "26.4.1") {
    val gametest = sourceSets.maybeCreate("gametest").apply {
        compileClasspath += sourceSets.main.get().output + sourceSets.main.get().compileClasspath
        runtimeClasspath += sourceSets.main.get().output
    }
    neoForge {
        addModdingDependenciesTo(gametest)
        runs {
            register("gameTestServer") {
                type.set("gameTestServer")
                gameDirectory.set(file("runs/gametest"))
                systemProperty("neoforge.enabledGameTestNamespaces", "neroships_gametest")
            }
        }
        mods {
            register("neroships_gametest") {
                sourceSet(gametest)
            }
        }
    }
    // The GameTest mod loads only in the gameTestServer run; client/server dev runs load NeroShips alone.
    neoForge.runs.configureEach {
        val run = this
        run.loadedMods.set(if (run.name == "gameTestServer")
            listOf(neoForge.mods.getByName("neroships"), neoForge.mods.getByName("neroships_gametest"))
        else
            listOf(neoForge.mods.getByName("neroships")))
    }
}
