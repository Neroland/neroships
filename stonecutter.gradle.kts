// Stonecutter controller: the root project's build script (Stonecutter repoints rootProject.buildFileName here).
// The shared node configuration (Java release per line, repositories, common/ processing and renames, resource
// overlays, legacy datapack rewrites, Eclipse projects) is za.co.neroland.controller; this file holds what
// NeroShips does differently.
plugins {
    id("za.co.neroland.controller")
}

// The version checked out in the IDE / used by a plain `build`. Switch with the generated
// `stonecutterSwitchTo<v>` tasks (or the IDE button). A string LITERAL: Stonecutter rewrites it in place on switch.
stonecutter active "26.4.1"

neroland {
    dependsOnCore = true
    // Optional siblings (compileOnly, never bundled or required): mavenLocal() or their GitHub Packages repositories.
    siblings("nerologistics", "nerospace")
    // No JEI/EMI integration.
    recipeViewers = false
    // Bundle wiki/*.md (plus index.json) under assets/neroships/wiki, as the template does.
    wikiResources = true
    forgeJarJarMetadataSplit = false
    // NeoForge mods.toml uses `mandatory` below 1.20.5.
    legacyDependencyBelow = "1.20.5"
    // 1.20.x Fabric cells share the 1.21.1 access widener (fabric/src/main/accesswidener/).
    fabricLegacyAccessWidener = { if (it == "1.20" || it.startsWith("1.20.")) "1.21.1.accesswidener" else "$it.accesswidener" }
    // Below 1.20.5 a stonecutting recipe names its result by id with a separate count ("result": "<id>", "count": n);
    // the shared rewrite gives every result the crafting object form, so turn the stonecutter's back.
    legacyRecipes {
        transform { json, _ ->
            val result = json["result"]
            if (json["type"] == "minecraft:stonecutting" && result is Map<*, *> && result["item"] is String) {
                json["count"] = result["count"] ?: 1
                json["result"] = result["item"]
            }
        }
    }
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
    // 26.3 split what all beds share out of BedBlock, for the straw bed.
    rename("26.3", """\bAbstractBedBlock\b""", "BedBlock")
    rename("26.3", """\bPushReaction\.POPPED\b""", "PushReaction.DESTROY")
    // 26.2 moved the advancement triggers into their own package.
    rename("26.2", """net\.minecraft\.advancements\.triggers\.CriteriaTriggers\b""", "net.minecraft.advancements.CriteriaTriggers")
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

    // --- 1.21.x (checked against the Mojang-named 1.21.x jars). ---
    // 26.1 moved the level render states into renderer.state.level.
    rename("26.1", """net\.minecraft\.client\.renderer\.state\.level\.""", "net.minecraft.client.renderer.state.")
    rename("26.1", """net/minecraft/client/renderer/state/level/""", "net/minecraft/client/renderer/state/")
    // 26.1 renamed ChunkPos.asLong(x, z) to pack and Entity.getTags() to entityTags().
    rename("26.1", """\bChunkPos\.pack\(""", "ChunkPos.asLong(")
    rename("26.1", """\.entityTags\(\)""", ".getTags()")
    // 26.1 split Player.displayClientMessage(Component, boolean) into sendOverlayMessage and (client) sendSystemMessage.
    rename("26.1", """\b([\w.]+)\.sendOverlayMessage\(""", "za.co.neroland.neroships.compat.PlayerMessages.overlay(\$1, ")
    rename("26.1", """\bmc\.player\.sendSystemMessage\(""", "za.co.neroland.neroships.compat.PlayerMessages.chat(mc.player, ")
    // 26.1 renamed GuiGraphics.drawWordWrap to textWithWordWrap, and gave AbstractContainerScreen its size in the
    // constructor and an extractBackground pass (compat.LegacyContainerScreen below it).
    rename("26.1", """\.textWithWordWrap\(""", ".drawWordWrap(")
    rename("26.1", """extends(\s+)AbstractContainerScreen<""", "extends\$1za.co.neroland.neroships.compat.LegacyContainerScreen<")
    // 1.21.11 renamed Player.canInteractWithBlock to isWithinBlockInteractionRange (also the PlayerMixin target), named
    // the block rotations of OctahedralGroup, and made RenderType's line and water mask factories RenderTypes'.
    rename("1.21.11", """\bisWithinBlockInteractionRange\b""", "canInteractWithBlock")
    rename("1.21.11", """\bOctahedralGroup\.BLOCK_ROT_X_90\b""", "OctahedralGroup.ROT_90_X_NEG")
    rename("1.21.11", """\bOctahedralGroup\.BLOCK_ROT_Y_90\b""", "OctahedralGroup.ROT_90_Y_NEG")
    rename("1.21.11", """\bRenderTypes\.(lines|secondaryBlockOutline|waterMask)\(""", "RenderType.\$1(")
    // 1.21.8 and older: a comparator reads a block without the side it reads from.
    rename("1.21.10", """(getAnalogOutputSignal\(BlockState \w+, Level \w+, BlockPos \w+), Direction \w+\)""", "\$1)")
    // 1.21.4 and older: a tooltip is a list (no TooltipDisplay), and click and hover events are built from an action.
    rename("1.21.5", """import net\.minecraft\.world\.item\.component\.TooltipDisplay;\r?\n""", "")
    rename("1.21.5", """TooltipDisplay display,(\s*)Consumer<Component> lines, TooltipFlag flag\) \{""", "java.util.List<Component> list,\$1TooltipFlag flag) {\n        Consumer<Component> lines = list::add;")
    rename("1.21.5", """new ClickEvent\.CopyToClipboard\(""", "new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, ")
    rename("1.21.5", """new HoverEvent\.ShowText\(""", "new HoverEvent(HoverEvent.Action.SHOW_TEXT, ")
    // 1.21.1 and older: updateShape has no tick access (the level schedules ticks) and takes the direction first,
    // neighborChanged gets the neighbour's position rather than an orientation, a server-side success is SUCCESS,
    // build height is minBuildHeight/maxBuildHeight (exclusive), a seat is hurt without a level, and a solid render
    // test asks the level.
    rename("1.21.2", """import net\.minecraft\.world\.level\.ScheduledTickAccess;\r?\n""", "")
    rename("1.21.2", """(updateShape\(BlockState \w+), LevelReader (\w+), ScheduledTickAccess \w+, (BlockPos \w+),(\s+)(Direction \w+), (BlockPos \w+), (BlockState \w+), RandomSource \w+\)""", "\$1, \$5, \$7,\$4net.minecraft.world.level.LevelAccessor \$2, \$3, \$6)")
    rename("1.21.2", """super\.updateShape\((\w+), (\w+), \w+, (\w+), (\w+), (\w+), (\w+), \w+\)""", "super.updateShape(\$1, \$4, \$6, \$2, \$3, \$5)")
    rename("1.21.2", """Waterlog\.tick\((\w+), (\w+), \w+, (\w+)\)""", "Waterlog.tick(\$1, \$2, \$3)")
    rename("1.21.2", """import net\.minecraft\.world\.level\.redstone\.Orientation;\r?\n""", "")
    rename("1.21.2", """Block (\w+), Orientation \w+,""", "Block \$1, BlockPos neighbourPos,")
    rename("1.21.2", """\bInteractionResult\.SUCCESS_SERVER\b""", "InteractionResult.SUCCESS")
    rename("1.21.2", """\blevel\.getMinY\(\)""", "level.getMinBuildHeight()")
    rename("1.21.2", """\blevel\.getMaxY\(\)""", "(level.getMaxBuildHeight() - 1)")
    rename("1.21.2", """\btarget\.getMinY\(\)""", "target.getMinBuildHeight()")
    rename("1.21.2", """\btarget\.getMaxY\(\)""", "(target.getMaxBuildHeight() - 1)")
    rename("1.21.2", """public boolean hurtServer\(ServerLevel \w+, """, "public boolean hurt(")
    rename("1.21.2", """\.isSolidRender\(\)""", ".isSolidRender(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO)")
    rename("1.21.2", """\.build\(key\)\);""", ".build(key.location().toString()));")
    // 1.21.1 and older: the frame timer is getTimer(), and there is no high-contrast block outline (always off; the
    // high-contrast pass then never runs, so its line type is the plain one).
    rename("1.21.2", """\.getDeltaTracker\(\)""", ".getTimer()")
    rename("1.21.2", """\bminecraft\.options\.highContrastBlockOutline\(\)\.get\(\)""", "false")
    rename("1.21.2", """\bRenderType\.secondaryBlockOutline\(\)""", "RenderType.lines()")

    // --- 1.20.x (checked against the Mojang-named 1.20 to 1.20.6 jars). ---
    // 1.21 added DeltaTracker; before it the frame's partial tick is Minecraft.getFrameTime() (pause-aware).
    rename("1.21", """\.getTimer\(\)\.getGameTimeDeltaPartialTick\(\w+\)""", ".getFrameTime()")
    // 1.21 added RenderType.sortOnUpload(); before it the translucent chunk layer is the one sorted on upload.
    rename("1.21", """((?:[\w.]+\.)?ItemBlockRenderTypes\.getChunkRenderType\(\w+\))\s*\.sortOnUpload\(\)""", "(\$1 == net.minecraft.client.renderer.RenderType.translucent())")
    // 1.20.4 and older (before 1.20.5's data components and block interaction split, checked against the 1.20.4 jar).
    // A block's BlockBehaviour overrides are public, and a use is one use(..) with the hand (no useItemOn/
    // useWithoutItem); isPathfindable also takes the level and position.
    rename("1.20.5", """\bprotected (\S+ (?:canSurvive|updateShape|getFluidState|getShape|getCollisionShape|onRemove|hasAnalogOutputSignal|getAnalogOutputSignal|neighborChanged|rotate|mirror|tick|randomTick|getRenderShape|onPlace|entityInside|getSignal|isSignalSource)\(BlockState )""", "public \$1")
    rename("1.20.5", """protected boolean isPathfindable\(BlockState (\w+), PathComputationType (\w+)\)""", "public boolean isPathfindable(BlockState \$1, net.minecraft.world.level.BlockGetter pathLevel, BlockPos pathPos, PathComputationType \$2)")
    rename("1.20.5", """protected InteractionResult useWithoutItem\(BlockState (\w+), Level (\w+), BlockPos (\w+), Player (\w+),(\s*)BlockHitResult (\w+)\)""", "public InteractionResult use(BlockState \$1, Level \$2, BlockPos \$3, Player \$4,\$5net.minecraft.world.InteractionHand hand, BlockHitResult \$6)")
    rename("1.20.5", """super\.useWithoutItem\((\w+), (\w+), (\w+), (\w+), (\w+)\)""", "super.use(\$1, \$2, \$3, \$4, hand, \$5)")
    // An item's tooltip gets the level (nullable), not a TooltipContext.
    rename("1.20.5", """appendHoverText\(ItemStack (\w+), TooltipContext (\w+),""", "appendHoverText(ItemStack \$1, net.minecraft.world.level.Level \$2,")
    // Block entities save to a tag without the registries: load(tag), saveAdditional(tag), saveWithFullMetadata().
    rename("1.20.5", """protected void loadAdditional\(((?:net\.minecraft\.nbt\.)?CompoundTag \w+), (?:net\.minecraft\.core\.)?HolderLookup\.Provider registries\)""", "public void load(\$1)")
    rename("1.20.5", """void saveAdditional\(((?:net\.minecraft\.nbt\.)?CompoundTag \w+), (?:net\.minecraft\.core\.)?HolderLookup\.Provider registries\)""", "void saveAdditional(\$1)")
    rename("1.20.5", """super\.loadAdditional\((\w+), registries\)""", "super.load(\$1)")
    rename("1.20.5", """super\.saveAdditional\((\w+), registries\)""", "super.saveAdditional(\$1)")
    rename("1.20.5", """ContainerHelper\.(loadAllItems|saveAllItems)\((\w+), (\w+), registries\)""", "ContainerHelper.\$1(\$2, \$3)")
    rename("1.20.5", """BlockEntity\.loadStatic\((\w+), (\w+), ([^;]+?), \w+\.registryAccess\(\)\)""", "BlockEntity.loadStatic(\$1, \$2, \$3)")
    rename("1.20.5", """\.saveWithFullMetadata\(\w+\.registryAccess\(\)\)""", ".saveWithFullMetadata()")
    // An entity defines its synched data without a builder.
    rename("1.20.5", """void defineSynchedData\(SynchedEntityData\.Builder \w+\)""", "void defineSynchedData()")
    // ChunkStatus moved into world.level.chunk.status at 1.20.5.
    rename("1.20.5", """net([./])minecraft\1world\1level\1chunk\1status\1ChunkStatus""", "net\$1minecraft\$1world\$1level\$1chunk\$1ChunkStatus")
    // No block interaction range attribute: survival reach is 4.5 blocks, creative 5 (the client's pick range).
    rename("1.20.5", """\b(\w+)\.blockInteractionRange\(\)""", "(\$1.isCreative() ? 5.0 : 4.5)")
    // No Player.canInteractWithBlock: compat.LegacyReach measures it the 1.20.5 way (and asks the ships).
    rename("1.20.5", """\b(\w+)\.canInteractWithBlock\(""", "za.co.neroland.neroships.compat.LegacyReach.canInteractWithBlock(\$1, ")
    // Components go on the wire through FriendlyByteBuf, and a legacy payload type names its class.
    rename("1.20.5", """ComponentSerialization\.TRUSTED_CONTEXT_FREE_STREAM_CODEC\.encode\((\w+), """, "\$1.writeComponent(")
    rename("1.20.5", """ComponentSerialization\.TRUSTED_CONTEXT_FREE_STREAM_CODEC\.decode\((\w+)\)""", "\$1.readComponent()")
    rename("1.20.5", """import net\.minecraft\.network\.chat\.ComponentSerialization;\r?\n""", "")
    rename("1.20.5", """(Type<(\w+)> TYPE\s*=\s*payloadType\([^;\r\n]+)\);""", "\$1, \$2.class);")
    rename("1.20.5", """\.getOrThrow\(\)""", ".getOrThrow(false, error -> { })")
    rename("1.20.5", """ItemStack\.isSameItemSameComponents\(""", "ItemStack.isSameItemSameTags(")
    // Creatures: the spawn reason, synced data and hurt calls of older lines.
    rename("1.21.5", """\.isDarkOutside\(\)""", ".isNight()")
    rename("1.21.2", """\.create\((\w+), EntitySpawnReason\.\w+\)""", ".create(\$1)")
    rename("1.21.2", """\.spawnAtLocation\(\w+, """, ".spawnAtLocation(")
    rename("1.21.2", """\.doHurtTarget\(\w+, """, ".doHurtTarget(")
    rename("1.21.2", """\.hurtServer\(\w+, """, ".hurt(")
    rename("1.21.2", """\bEntitySpawnReason\b""", "MobSpawnType")
    rename("1.20.5", """super\.defineSynchedData\(builder\)""", "super.defineSynchedData()")
    rename("1.20.5", """\bbuilder\.define\((DATA_[A-Z_]+),""", "entityData.define(\$1,")
    rename("1.20.5", """public SpawnGroupData finalizeSpawn\(([^)]*SpawnGroupData \w+)\)""", "public SpawnGroupData finalizeSpawn(\$1, net.minecraft.nbt.CompoundTag spawnData)")
    rename("1.20.5", """super\.finalizeSpawn\(([^)]*), groupData\);""", "super.finalizeSpawn(\$1, groupData, spawnData);")
    rename("1.20.5", """\bHolder<Attribute>""", "Attribute")
    rename("1.20.5", """AttributeModifier\.Operation\.ADD_VALUE\b""", "AttributeModifier.Operation.ADDITION")
    rename("1.20.5", """Value(Input|Output)\.of\((\w+), \w+\.registryAccess\(\)\)""", "Value\$1.of(\$2, null)")
    // 1.20.2 and older: TransparentBlock was AbstractGlassBlock, door and trapdoor constructors took the properties
    // first, and Containers had no dropContentsOnDestroy (compat.LegacyContainers stands in).
    rename("1.20.3", """\bTransparentBlock\b""", "AbstractGlassBlock")
    rename("1.20.3", """super\(BlockSetType\.(\w+), (\w+)\)""", "super(\$2, BlockSetType.\$1)")
    rename("1.20.3", """\bContainers\.dropContentsOnDestroy\(""", "za.co.neroland.neroships.compat.LegacyContainers.dropContentsOnDestroy(")
    // 1.20.1 and older: a player has no chunk tracking view (compat.LegacyChunkView answers the same question), and
    // the forget-chunk packet takes the chunk coordinates.
    rename("1.20.2", """([\w.]+)\.getChunkTrackingView\(\)\.contains\(""", "za.co.neroland.neroships.compat.LegacyChunkView.tracks(\$1, ")
    rename("1.20.2", """new ClientboundForgetLevelChunkPacket\(new ChunkPos\((\w+), (\w+)\)\)""", "new ClientboundForgetLevelChunkPacket(\$1, \$2)")
}
