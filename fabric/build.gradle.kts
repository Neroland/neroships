import net.fabricmc.loom.api.LoomGradleExtensionAPI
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

// NeroLogistics and Nerospace, compileOnly against their public APIs (compat/nerologistics, compat/nerospace); never
// shipped or required.
dependencies {
    node.siblingCompileOnly("nerologistics", rootProject.property("nerologistics_version").toString())
    node.siblingCompileOnly("nerospace", rootProject.property("nerospace_version").toString())
}

// Client game test harness (Fabric API fabric-client-gametest-api-v1) - the 26.4 Fabric cell only.
// A separate `gametest` source set (fabric/src/gametest, its own fabric.mod.json) that Loom runs as a second mod in
// the `runClientGameTest` task. It is never part of sourceSets.main, so nothing here reaches the shipped jar.
// Server game tests are off so `check`/`build` never launch a game (NeoForge owns the server GameTests).
// Run: gradlew :fabric:26.4.1:runClientGameTest (opens a game window).
if (mc == "26.4.1") {
    (project.extensions.getByName("fabricApi") as FabricApiExtension).configureTests {
        createSourceSet.set(true)
        modId.set("neroships_clientgametest")
        enableGameTests.set(false)
        enableClientGameTests.set(true)
        clearRunDirectory.set(false) // the gallery capture prepares its run dir before the game starts
    }
}

// ------------------------------------------------------------------------------------------------------------
// Gallery capture (DEV ONLY, LOCAL ONLY, Fabric 26.4.1 cell only). A Fabric client game test in its own `gametest`
// source set (fabric/src/gametest) opens the game, builds the gallery scene and writes 1920x1080 PNGs to art/gallery/.
//   ./gradlew :fabric:26.4.1:captureGallery        (see art/gallery/README.md)
// It opens a game window, so it is opt-in: nothing here is a dependency of build/check/assemble/publish, and the
// gametest source set is never packed into `jar`.
// ------------------------------------------------------------------------------------------------------------
if (nerolandNode.mc == "26.4.1") {
    val galleryBranchDir = project.parent!!.projectDir
    val galleryRunDir = "runs/gallery"
    extensions.getByType<LoomGradleExtensionAPI>().runs.matching { it.name == "clientGameTest" }.configureEach {
        runDir(galleryRunDir)
        property("neroland.gallery.outDir", rootProject.file("art/gallery").absolutePath)
    }
    // Capture runs must not report to Sentry: seed the run dir's mod configs with telemetry off.
    val prepareGalleryRun = tasks.register("prepareGalleryRun") {
        doLast {
            val cfgDir = file("$galleryRunDir/config")
            cfgDir.mkdirs()
            listOf("neroships", "nerolandcore").forEach { id ->
                val f = File(cfgDir, "$id.properties")
                var text = if (f.exists()) f.readText(Charsets.UTF_8) else ""
                text = if (text.contains("telemetryEnabled="))
                    text.replace(Regex("""(?m)^telemetryEnabled=.*$"""), "telemetryEnabled=false")
                else
                    text + "telemetryEnabled=false\n"
                f.writeText(text, Charsets.UTF_8)
            }
            // OpenGL for the capture: the Vulkan backend loses the device on some drivers when a screen opens.
            val options = file("$galleryRunDir/options.txt")
            val backend = "preferredGraphicsBackend:\"opengl\""
            val lines = if (options.exists()) options.readLines(Charsets.UTF_8) else emptyList()
            options.writeText((lines.filterNot { it.startsWith("preferredGraphicsBackend:") } + backend)
                .joinToString("\n", postfix = "\n"), Charsets.UTF_8)
        }
    }
    tasks.matching { it.name == "runClientGameTest" }.configureEach { dependsOn(prepareGalleryRun) }
    tasks.register("captureGallery") {
        group = "gallery"
        description = "Opens the game (Fabric 26.4.1) and captures the gallery images into art/gallery/. Local only."
        dependsOn(prepareGalleryRun, "runClientGameTest")
    }
    val captureGalleryPath = "${project.path}:captureGallery"
    gradle.taskGraph.whenReady {
        if (hasTask(captureGalleryPath)) {
            tasks.named<JavaExec>("runClientGameTest").configure {
                systemProperty("neroland.gallery.capture", "true")
            }
        }
    }

    // Dangerous seas on an open ocean: every monster and a pirate ship against a coaster, with pictures.
    //   ./gradlew :fabric:26.4.1:captureSeas          (shots go to build/seas-capture/)
    //   -Pseas=pirates: only the pirate ship
    val seasOutDir = layout.buildDirectory.dir("seas-capture")
    tasks.register("captureSeas") {
        group = "gallery"
        description = "Opens the game (Fabric 26.4.1) and meets every danger of the sea. Local only."
        dependsOn(prepareGalleryRun, "runClientGameTest")
    }
    val captureSeasPath = "${project.path}:captureSeas"
    gradle.taskGraph.whenReady {
        if (hasTask(captureSeasPath)) {
            tasks.named<JavaExec>("runClientGameTest").configure {
                systemProperty("neroland.seas.capture", "true")
                systemProperty("neroland.seas.pirates", findProperty("seas") == "pirates")
                systemProperty("neroland.seas.outDir", seasOutDir.get().asFile.absolutePath)
            }
        }
    }

    // The Nero Mods Demo exhibit, through the real world list, picker and demo world; same rules as captureGallery.
    //   ./gradlew :fabric:26.4.1:captureDemo          (shots go to build/demo-capture/, listed in demo_shots.json)
    val demoOutDir = layout.buildDirectory.dir("demo-capture")
    tasks.register("captureDemo") {
        group = "gallery"
        description = "Opens the game (Fabric 26.4.1), builds the Nero Mods Demo world and screenshots it. Local only."
        dependsOn(prepareGalleryRun, "runClientGameTest")
    }
    val captureDemoPath = "${project.path}:captureDemo"
    gradle.taskGraph.whenReady {
        if (hasTask(captureDemoPath)) {
            tasks.named<JavaExec>("runClientGameTest").configure {
                systemProperty("neroland.demo.capture", "true")
                systemProperty("neroland.demo.outDir", demoOutDir.get().asFile.absolutePath)
            }
        }
    }
}
