import za.co.neroland.gradle.nerolandNode

// A MinecraftForge node (:forge:<mc>). Everything shared - ForgeGradle, JarJar, the legacy renamer and mixin refmap,
// common/ source, Maven publishing, Neroland Core, Sentry, mods.toml tokens, the wiki bundle, runs, ecjCheck - is
// za.co.neroland.forge; this file holds what NeroShips does differently.
plugins {
    id("za.co.neroland.forge")
}

// NeroShips' access transformer (common/src/main/resources/META-INF/accesstransformer.cfg) applies on Forge too.
// NeoForge picks the same file up through za.co.neroland.neoforge.
val minecraft = extensions.getByType<net.minecraftforge.gradle.MinecraftExtensionForProject>()
minecraft.accessTransformers.from(rootProject.file("common/src/main/resources/META-INF/accesstransformer.cfg"))

val node = nerolandNode

// NeroLogistics and Nerospace, compileOnly against their public APIs (compat/nerologistics, compat/nerospace); never
// shipped or required.
dependencies {
    node.siblingCompileOnly("nerologistics", rootProject.property("nerologistics_version").toString())
    node.siblingCompileOnly("nerospace", rootProject.property("nerospace_version").toString())
}
