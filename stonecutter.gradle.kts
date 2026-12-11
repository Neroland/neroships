// Stonecutter controller: the root project's build script (Stonecutter repoints rootProject.buildFileName here).
// The shared node configuration (Java release per line, repositories, common/ processing and renames, resource
// overlays, legacy datapack rewrites, Eclipse projects) is za.co.neroland.controller; this file holds what
// NeroShips does differently.
plugins {
    id("za.co.neroland.controller")
}

// The version checked out in the IDE / used by a plain `build`. Switch with the generated
// `stonecutterSwitchTo<v>` tasks (or the IDE button). A string LITERAL: Stonecutter rewrites it in place on switch.
stonecutter active "26.4"

neroland {
    dependsOnCore = true
    // No JEI/EMI integration.
    recipeViewers = false
    // Bundle wiki/*.md (plus index.json) under assets/neroships/wiki, as the template does.
    wikiResources = true
    forgeJarJarMetadataSplit = false
    // NeoForge mods.toml uses `mandatory` below 1.20.5.
    legacyDependencyBelow = "1.20.5"
    // 1.20.x Fabric cells share the 1.21.1 access widener (fabric/src/main/accesswidener/).
    fabricLegacyAccessWidener = { if (it == "1.20" || it.startsWith("1.20.")) "1.21.1.accesswidener" else "$it.accesswidener" }
    // Item models are generated per line by tools/gen_resources.py, not derived by the build.
    legacyItemModels = false
    legacyLootMatchTool = false
    // No syncModels / genAssets helpers.
    syncModels = false
    genAssetsScripts = emptyList()

    // Mechanical renames for older Minecraft lines, applied after Neroland Core's baseline to the shared common/
    // source (and Stonecutter's generated loader source) of every node below `below`. Structural differences are
    // //? blocks in the source instead.
    // 26.4 renamed PlaceOnWaterBlockItem to PlaceOnFluidBlockItem (same constructor; 26.4 also falls back to a plain
    // use when the look misses).
    rename("26.4", """\bPlaceOnFluidBlockItem\b""", "PlaceOnWaterBlockItem")
    // 26.4 renamed BlockSetType.OAK to DEFAULT_WOOD.
    rename("26.4", """\bBlockSetType\.DEFAULT_WOOD\b""", "BlockSetType.OAK")
    // 26.3 renamed the piston push reactions (NORMAL/DESTROY/BLOCK/IGNORE/PUSH_ONLY ->
    // PUSH_PULL/POPPED/IMMOVEABLE/IGNORE_ENTITY/PUSH).
    rename("26.3", """\bPushReaction\.POPPED\b""", "PushReaction.DESTROY")
    // 26.3 added PoseStack.rotateDegrees(axis, degrees); before it, multiply by the axis rotation.
    rename("26.3", """\.rotateDegrees\(Axis\.(\w+), (.+)\);""", ".mulPose(Axis.\$1.rotationDegrees(\$2));")
    // 26.2 moved the open screen and the HUD toggle onto Gui (gui.screen(), gui.hud), gave the renderers plain
    // accessors (gameRenderState(), mainRenderTarget(), blockEntityRenderDispatcher()) and ordered moving-block submits.
    rename("26.2", """\.gui\.screen\(\)""", ".screen")
    rename("26.2", """(\w+)\.gui\.hud\.isHidden\(\)""", "\$1.options.hideGui")
    rename("26.2", """(\w+)\.gui\.hud\.toggle\(\);""", "\$1.options.hideGui = !\$1.options.hideGui;")
    rename("26.2", """\.gameRenderState\(\)""", ".getGameRenderState()")
    rename("26.2", """\.gameRenderer\.mainRenderTarget\(\)""", ".getMainRenderTarget()")
    rename("26.2", """\b\w+\.blockEntityRenderDispatcher\(\)""", "Minecraft.getInstance().getBlockEntityRenderDispatcher()")
    rename("26.2", """\.submitMovingBlock\((\w+), (\w+), 0\)""", ".submitMovingBlock(\$1, \$2)")

    // --- Generic renames for the 1.21.x and 1.20.x lines, carried over from the sibling mods (no class of this mod
    // referenced). Not yet verified against NeroShips' source on those lines. ---
    // 1.21.2 made blocks/items carry their registry key in their Properties (mandatory .setId(key)); before it the
    // method does not exist and the id comes from registration alone.
    rename("1.21.2", """\.setId\(key\)""", "")
    // 1.21.11 moved RenderType into renderer.rendertype and its factories into RenderTypes.
    rename("1.21.11", """import net\.minecraft\.client\.renderer\.rendertype\.RenderTypes;\r?\n""", "")
    rename("1.21.11", """net\.minecraft\.client\.renderer\.rendertype\.RenderType\b""", "net.minecraft.client.renderer.RenderType")
    rename("1.21.11", """\bRenderTypes\.(entity\w*)\(""", "RenderType.\$1(")
    // 26.1 moved CameraRenderState into renderer.state.level, and renamed GuiGraphics' centred text and outline.
    rename("26.1", """net\.minecraft\.client\.renderer\.state\.level\.CameraRenderState""", "net.minecraft.client.renderer.state.CameraRenderState")
    rename("26.1", """\bg\.centeredText\(""", "g.drawCenteredString(")
    // GuiGraphics' outline was renderOutline, except on 1.21.9-1.21.10 (submitOutline).
    rename("1.21.11", """\bg\.outline\(""", "g.submitOutline(")
    rename("1.21.9", """\bg\.submitOutline\(""", "g.renderOutline(")
    rename("26.1", """\bg\.outline\(""", "g.renderOutline(")
    // 1.21.9's authlib made GameProfile a record (name()); before it the accessor is getName().
    rename("1.21.9", """getGameProfile\(\)\.name\(\)""", "getGameProfile().getName()")
    // 1.21.11 replaced the integer permission levels with PermissionCheck; before it, ask for level 2 directly.
    rename("1.21.11", """Commands\.hasPermission\(Commands\.LEVEL_GAMEMASTERS\)\.test\((\w+)\.createCommandSourceStack\(\)\)""", "\$1.hasPermissions(Commands.LEVEL_GAMEMASTERS)")
    rename("1.21.11", """\.requires\(Commands\.hasPermission\(Commands\.LEVEL_GAMEMASTERS\)\)""", ".requires(s -> s.hasPermission(Commands.LEVEL_GAMEMASTERS))")
    rename("1.21.11", """Commands\.hasPermission\(Commands\.LEVEL_GAMEMASTERS\)\.test\((\w+)\.getSource\(\)\)""", "\$1.getSource().hasPermission(Commands.LEVEL_GAMEMASTERS)")
    rename("1.21.11", """Commands\.hasPermission\(Commands\.LEVEL_GAMEMASTERS\)\.test\((\w+)\)""", "\$1.hasPermission(Commands.LEVEL_GAMEMASTERS)")
    // 1.21.5 renamed Entity.moveTo(x, y, z, yaw, pitch) to snapTo.
    rename("1.21.5", """\.snapTo\(""", ".moveTo(")
    // ServerPlayer.level() returns the ServerLevel from 1.21.6; before it that is serverLevel().
    rename("1.21.6", """\bServerLevel (\w+) = (\w+)\.level\(\);""", "ServerLevel \$1 = \$2.serverLevel();")
    // 1.21.2 added Item.Properties.useBlockDescriptionPrefix(); before it a BlockItem already uses the block's name.
    rename("1.21.2", """\.useBlockDescriptionPrefix\(\)""", "")
    // 1.21.6 GUI pipelines: before it, blit took a RenderType factory; RenderPipelines arrived at 1.21.5.
    rename("1.21.6", """\bRenderPipelines\.GUI_TEXTURED\b""", "net.minecraft.client.renderer.RenderType::guiTextured")
    rename("1.21.5", """import net\.minecraft\.client\.renderer\.RenderPipelines;\r?\n""", "")
    // 26.1 renamed the GUI render passes to extract*.
    rename("26.1", """\bextractLabels\(""", "renderLabels(")
}
