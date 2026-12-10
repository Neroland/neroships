// Stonecutter controller: the root project's build script (Stonecutter repoints rootProject.buildFileName here).
// The shared node configuration (Java release per line, repositories, common/ processing and renames, resource
// overlays, legacy datapack rewrites, Eclipse projects) is za.co.neroland.controller; this file holds what
// NeroShips does differently.
plugins {
    id("za.co.neroland.controller")
}

// The version checked out in the IDE / used by a plain `build`. Switch with the generated
// `stonecutterSwitchTo<v>` tasks (or the IDE button). A string LITERAL: Stonecutter rewrites it in place on switch.
stonecutter active "26.3"

neroland {
    dependsOnCore = true
    // No JEI/EMI integration.
    recipeViewers = false
    // Bundle wiki/*.md (plus index.json) under assets/neroships/wiki, as the template does.
    wikiResources = true
    forgeJarJarMetadataSplit = false
    // No 1.20.x / 1.21.x lines (26.3 only for now), so no legacy item models.
    legacyItemModels = false
    // No syncModels / genAssets helpers.
    syncModels = false
    genAssetsScripts = emptyList()
    // Mod-specific renames for older Minecraft lines go here, after Neroland Core's baseline, when a line older
    // than 26.3 is added: rename("<below>", """<regex>""", "<replacement>")
}
