# Error log

## [2026-10-03 18:14] Capture camera registered under the wrong mod id
**Context:** Installing the scripted page camera into the `neoforge` subproject to record the CurseForge banners.
**Error:** The install tool reported `mod id neoforge` and wrote `MOD_ID = "neoforge"` into `CaptureStudio.java`, so its `@EventBusSubscriber(modid = ...)` pointed at a mod that does not exist.
**Root cause:** In this multiloader layout the loader subproject's `neoforge.mods.toml` uses `${mod_id}` placeholders, so the tool fell back to the folder name.
**Fix:** Set `MOD_ID = "rspolymorph"` in the temporary camera before the first run.
**Prevention:** After installing the camera in a multiloader repository, check `MOD_ID` against `mod_id` in `gradle.properties` before launching `runCapture`.

## [2026-11-06 12:44] Fabric Loom 1.18 needs Java 25 and Gradle 9.7 to even configure
**Context:** Enabling the fabric-26.1.2 target with net.fabricmc.fabric-loom 1.18.2.
**Error:** Could not resolve net.fabricmc:fabric-loom:1.18.2: Dependency requires at least JVM runtime version 25. This build uses a Java 21 JVM, then No matching variant found on the plugin API attribute.
**Root cause:** The plugin is built for a Java 25 Gradle daemon and a newer Gradle plugin API than the 9.5.1 wrapper.
**Fix:** Added gradle/gradle-daemon-jvm.properties (toolchainVersion=25) and moved this target's wrapper to Gradle 9.7.1, as in the other house Fabric 26.1.2 targets.
**Prevention:** Start a new Fabric 26.x target from a known-good one, copying its wrapper and daemon JVM file; the error is reported as a download failure but is a version requirement.

## [2026-11-06 12:44] Fabric development runs fail: cloth-config2 and team_reborn_energy missing
**Context:** Booting a dedicated server from fabric-1.21.1 and fabric-26.1.2.
**Error:** Mod Refined Storage requires any version of cloth-config2, which is missing; same for team_reborn_energy.
**Root cause:** Refined Storage nests both in its jar for players, but a Gradle dependency does not bring nested jars into the development classpath.
**Fix:** Added the same versions as development-only runtime dependencies (modLocalRuntime on 1.21.1, localRuntime on 26.1.2).
**Prevention:** Players are not affected. When bumping Refined Storage, check META-INF/jars of its jar and keep these versions in step.

## [2026-11-06 13:02] Deleted common source still compiled on the 26.1.2 targets
**Context:** Removing MixinAbstractGridContainerMenu from common/1.21.1 during the 1.3.0 refactor, then building neoforge-26.1.2 and fabric-26.1.2.
**Error:** cannot find symbol: method unregisterMatrix(RecipeMatrixContainer) in build/remapped-common/java/.../MixinAbstractGridContainerMenu.java
**Root cause:** remapCommonSources and mergeResources were Copy tasks: they never delete from build/remapped-common or build/merged-resources, so a source removed from common stayed in the generated tree.
**Fix:** Made both tasks Sync in neoforge-26.1.2/build.gradle and fabric-26.1.2/build.gradle.
**Prevention:** Generated source folders must be produced by a Sync task, never Copy.

## [2026-11-06 13:23] Gradle project property named description breaks generateModMetadata
**Context:** Adding forge-1.20.1 with a mods.toml template expanded from gradle.properties
**Error:** Type ProcessResources property 'description' doesn't have a configured value
**Root cause:** Inside the task closure the names description and license resolve to fields of the task or project first, so the task's null description was passed to inputs.properties
**Fix:** Renamed the properties to mod_description, mod_license and mod_credits
**Prevention:** Prefix every metadata property with mod_ in target gradle.properties

## [2026-11-06 13:23] Polymorph+ jar does not run in a ModDevGradle legacy dev run
**Context:** Proving coexistence of forge-1.20.1 with Polymorph+ 1.4.2 through modRuntimeOnly
**Error:** polymorph.mixins.json:MixinSmithingMenu @Shadow field f_40242_ was not located in the target class, then NoSuchMethodError on Commands and MinecraftServer SRG methods
**Root cause:** The jar keeps SRG member names in its mixin classes and in its nested spectrelib jar, which the dev remap does not rewrite. Nothing to do with RS Polymorph
**Fix:** For the proof only, a scratch copy of the jar with its SRG constants renamed to dev names, including the nested jar; the original stays untouched
**Prevention:** Dev-run coexistence proofs with Polymorph+ need the renamed copy; mixin failures in polymorph.mixins.json in dev are not a bug of this mod

## [2026-11-06 13:48] Slot isActive of RS pattern slots throws on the server
**Context:** Selftest reading the Pattern Grid result slot from the server menu, with Slot isActive to skip the hidden smithing slot.
**Error:** ClassCastException: ServerProperty cannot be cast to ClientProperty, thrown from the anonymous slots of PatternGridContainerMenu.
**Root cause:** RS reads its pattern type through a client-only property cast in isActive, which only ever runs client side in RS itself.
**Fix:** The selftest locates the preview slot by position, right after the crafting matrix slots.
**Prevention:** Never call Slot isActive on an RS pattern grid menu from server code, including in mod logic.

## [2026-11-06 13:48] Exit 0 does not prove a Fabric dedicated server ran
**Context:** Using runServer on fabric-1.21.1 and fabric-26.1.2 as server proof.
**Error:** OK (exit 0) although the server stopped at You need to agree to the EULA, before Done.
**Root cause:** A server without an accepted EULA exits normally and eula.txt stays false in a development run.
**Fix:** Added runServerSelftest through the game test launch, which needs no EULA, and which reports RSP-SELFTEST lines.
**Prevention:** Trust the RSP-SELFTEST DONE line of the run, never the exit code. Never accept the EULA for the user.

## [2026-11-06 13:50] NeoForge 20.4 does not read neoforge.mods.toml
**Context:** Adding the neoforge-1.20.4 target, whose brief asked for neoforge.mods.toml
**Error:** Metadata name in the brief does not match the loader: FML 2.0.17 only looks for META-INF/mods.toml
**Root cause:** neoforge.mods.toml arrived after 1.20.4; FML 2.0.17 and the NeoForge 20.4.253 and RS 1.13 jars all use mods.toml
**Fix:** Target ships META-INF/mods.toml with type=required dependencies and a mixins entry
**Prevention:** Check the loader jar for the metadata file name on any NeoForge line older than 1.20.5

## [2026-11-06 14:39] Forge 39 dev runs die on UnionFileSystem
**Context:** Running runClient and runGametest of forge-1.18.1 through ModDevGradle legacy
**Error:** InaccessibleObjectException: module java.base does not opens java.lang.invoke to cpw.mods.securejarhandler
**Root cause:** The Forge 39 userdev run config omits that add-opens, later lines declare it
**Fix:** jvmArgument --add-opens=java.base/java.lang.invoke=cpw.mods.securejarhandler in forge-1.18.1/build.gradle
**Prevention:** When a Forge line below 40 exits at once in dev, compare its VM args with the next line

## [2026-11-06 14:52] Occultism on 26.1 breaks world exit without JEI
**Context:** Compat selftest on neoforge-26.1.2 with the Polymorph family
**Error:** NoClassDefFoundError mezz/jei/api/IModPlugin from Occultism JeiPlugin ClientRecipeSync.onLoggingOut, then 9 stopped FAIL lines; the pinned NeoForge build was also refused by Occultism and Modonomicon
**Root cause:** Occultism registers a logout listener in its JEI plugin class while declaring JEI optional; not related to this mod
**Fix:** Ran with a newer NeoForge through -P neoforge_version and with JEI in the mods folder
**Prevention:** Read a stopped FAIL stack trace first: it may come from another mod; add its optional dependency for the run

## [2026-11-06 14:55] Filter on a ProcessResources task is invisible to Gradle up-to-date checks
**Context:** Adding the selftest mixin config to the mods.toml of neoforge-1.20.4 with filesMatching and filter, as neoforge-1.21.1 does
**Error:** The run compiled the selftest but the game never loaded its mixin, so no report file and the client stayed on the title screen
**Root cause:** A filter closure is not a task input: the task stayed up to date or came from the build cache, and on this ProcessResources task the filter sees the template after expand
**Fix:** Appended the block in doLast and declared the config name with inputs.property
**Prevention:** Any conditional output of a metadata task needs a declared input; check the mods.toml in build/resources after the change

## [2026-11-06 14:55] Forge 1.20.1 builds GameTestServer without its create factory
**Context:** Porting MixinGameTestServerSelftest to forge-1.20.1 with the injector on create that the modern line uses
**Error:** All 0 required tests passed and no rspolymorph-selftest-server.txt, loop verdict OK
**Root cause:** Forge calls the GameTestServer constructor, so create never runs; NeoForge 1.20.4 calls create, which refuses an empty test list before initServer
**Fix:** The selftest mixin injects at the head of both create and initServer, ServerSelftest runs once
**Prevention:** Only the DONE line counts: an OK verdict with 0 tests proved nothing

## [2026-11-06 14:55] RS 1.x nodes placed with setblock never join the network
**Context:** Selftest placing a creative controller and grids with the setblock command
**Error:** timed out waiting for the grid to join the network; grids worked but with no network
**Root cause:** RS discovers nodes from the entity place event only, which setblock does not fire, so the first run tested the no-network path of RS
**Fix:** The selftest asks the controller's node graph to invalidate after each placed block and waits for the connected state before opening the grid
**Prevention:** A selftest on RS 1.x checks isGridActive before trusting a crafting result

## [2026-11-06 15:11] fg.deobf on a flat folder jar needs a version in the coordinate
**Context:** Adding a Polymorph+ jar to the forge-1.16.5 dev runs with -PpolymorphJar, through ForgeGradle 6
**Error:** Could not find local.polymorph:polymorph_plus-forge-1.4.2+1.16.5:null_mapped_official_1.16.5
**Root cause:** fg.deobf builds the mapped coordinate from group, name and version; a coordinate with no version turns into the literal null
**Fix:** Split the jar name at the first dash followed by a digit into name and version, a flat folder finds name-version.jar again
**Prevention:** On ForgeGradle always give fg.deobf a full group:name:version coordinate, also for local jars

## [2026-11-06 15:11] 1.16.5 selftest server has neither game test launch nor class load log
**Context:** Porting the dedicated server selftest to Forge 36 on Java 8
**Error:** No GameTestServer class in 1.16.5, -Xlog:class+load does not exist on Java 8, and four net.minecraft.client classes count as loaded on a dedicated server
**Root cause:** The game test launch came with 1.17; Main reads the EULA before Bootstrap and ServerModLoader; the mappings of the time name some common classes under net.minecraft.client
**Fix:** A selftest mixin at the head of net.minecraft.server.Main loads the mods itself and halts before eula.txt is read; ClassLoader.classes replaces the class load log; the four shared classes are listed by name
**Prevention:** On the Java 8 line prove the server distribution from Main HEAD and never accept the EULA; world and packet proofs come from the client run

## [2026-11-06 15:32] Selftest shift craft check flaky under machine load
**Context:** forge-1.16.5 client selftest with many other JVMs running, server 11 s behind
**Error:** RSP-SELFTEST FAIL crafting.shift_craft_full_stack: timed out waiting for the result, while the next check on the same selection passed
**Root cause:** Most likely a race in the test: clicks read the client copy of the inventory right after the server count matched, and the wait was 20 ticks. Inferred from the log, not reproduced in isolation
**Fix:** Wait for the client copy and for the first stack in the matrix before the next click, and 100 ticks for the result. The next run gave fail=0
**Prevention:** A selftest click must wait on the client state it reads, never only on the server state

## [2026-11-06 16:06] Forge 1.12.2 mod lang files ignored without pack.mcmeta
**Context:** First selftest screenshot of the forge-1.12.2 target
**Error:** Tutorial card shows raw keys such as rspolymorph.tutorial.title
**Root cause:** FML treats a mod with no pack.mcmeta as pack format 2 and wraps it in LegacyV2Adapter, which looks for en_US.lang rather than en_us.lang
**Fix:** Added pack.mcmeta with pack_format 3 to common/1.12.2/src/main/resources and a selftest check of both languages
**Prevention:** Any 1.11 or 1.12 target with lowercase lang files ships a pack.mcmeta of format 3

## [2026-11-06 16:06] RS re-inits GuiGrid with no Forge event and drops the side button
**Context:** Side button added from InitGuiEvent.Post on the 1.12.2 grid screen
**Error:** Selftest: crafting.button_opens_popup closed, and the button missing from the popup screenshot though visible was true
**Root cause:** TileGrid parameters call GuiBase.initGui through executeLater directly, which clears buttonList without firing InitGuiEvent
**Fix:** ClientEvents re-attaches the button when the last frame did not draw it
**Prevention:** Do not assume a button added from InitGuiEvent stays on an RS screen; check the real button list in the selftest, not only a flag

## [2026-11-06 16:06] RetroFuturaGradle 2.x needs a Java 25 Gradle JVM
**Context:** forge-1.12.2 toolchain with RFG 2.0.6 and 2.0.3 on JDK 21
**Error:** UnsupportedClassVersionError: UserDevPlugin class file version 69.0
**Root cause:** RFG 2.0.x is compiled for Java 25
**Fix:** Pinned RFG 1.4.9 on Gradle 8.14.4, which runs on JDK 21 and still compiles for Java 8
**Prevention:** Pin RFG 1.4.9 unless the daemon runs on Java 25

## [2026-11-06 16:10] Selftest reflected on development names, unusable on a production client
**Context:** Running the forge-1.16.5 selftest jar in a Forge client installed by its installer, on SRG names
**Error:** Fields hoveredSlot, xpos, ypos and the method getValue exist only under development names
**Root cause:** Reobfuscation rewrites code references but not the strings given to reflection
**Fix:** ObfuscationReflectionHelper with SRG names for the fields, a plain cast for the search box
**Prevention:** A selftest meant to prove the released jar reflects only on the mod's own names or through SRG names

## [2026-11-06 16:18] Forge 1.18.1 selftest server hook
**Context:** Porting MixinGameTestServerSelftest to forge-1.18.1
**Error:** IllegalArgumentException: No test batches were given, then Redirector failed injection check (0/1), scanned 1 target
**Root cause:** 1.18.1 has no GameTestServer.create and its private constructor throws on an empty list before initServer; method <init> matched only the first constructor
**Fix:** A 1.18.1 fork redirects Collection.isEmpty in method <init>* and starts the selftest there
**Prevention:** Read the constructors of the target when a mixin hook must run before them; use <init>* when a class has several

## [2026-11-06 16:18] Sync task keeps stale filtered sources
**Context:** Changing adaptLine in forge-1.19.2/build.gradle
**Error:** javac kept reporting the line the new filter should have rewritten
**Root cause:** Gradle does not track a filter closure as an input, so assembleCommonSources stayed up to date
**Fix:** inputs.file(buildFile) on assembleCommonSources
**Prevention:** A Sync with a filter closure declares the file holding the closure as an input

## [2026-11-06 17:01] fml.coreMods.load poisons the coremod of a jar in the mods folder
**Context:** runObfClient of the forge-1.12.2 target, reobfuscated jar in run/obfuscated/mods
**Error:** Coremod RsPolymorphCoremod: Unable to class load the plugin, ClassNotFoundException, so no hook applied and the grid node has no interface
**Root cause:** The property tries the class before the jar is on the class path, and LaunchClassLoader caches the failure in invalidClasses, so the manifest attempt fails too
**Fix:** build.gradle leaves the property out with -Pobf_run
**Prevention:** Never pass fml.coreMods.load to a run that loads the coremod from a mods folder

## [2026-11-06 17:01] Leaving a world from a scheduled client task deadlocks on 1.12.2
**Context:** Client selftest calling Minecraft.loadWorld(null) inside addScheduledTask
**Error:** Selftest hung, client thread parked in IntegratedServer.initiateShutdown, driver blocked in addScheduledTask
**Root cause:** Scheduled tasks run holding the lock of the task queue while initiateShutdown waits on the server, which needs that queue
**Fix:** The selftest leaves the world from a ClientTickEvent
**Prevention:** Run world changes from a client tick, not from addScheduledTask

## [2026-11-06 18:09] ForgeGradle setup fails in a reused Gradle daemon
**Context:** First build of forge-1.16.4 right after a forge-1.16.5 run
**Error:** Could not find net.minecraftforge:forge:1.16.4-35.1.37_mapped_official_1.16.4, caused by IllegalStateException: project services has been closed
**Root cause:** ForgeGradle 6 keeps project state statically, and a daemon reused from another target holds a closed project
**Fix:** org.gradle.daemon=false in the gradle.properties of the new targets
**Prevention:** Give each ForgeGradle target a single-use daemon when several targets share one Gradle version

## [2026-11-06 18:09] Mixin processor 0.8.2 cannot read TSRG v2
**Context:** Matching the annotation processor to the Mixin that Forge 35 ships
**Error:** Error parsing TSRG file, found inline member before class mapping: tsrg2 left right; No obfuscation mapping for @Inject target
**Root cause:** ForgeGradle 6 writes TSRG v2, which the 0.8.2 processor does not read
**Fix:** Keep processor 0.8.4 at compile time; its refmap runs on the older Mixin
**Prevention:** Do not lower the Mixin processor below 0.8.4 under ForgeGradle 6

## [2026-11-06 18:09] ModLauncher 8.0.x dies on recent Java 8
**Context:** Selftest of Forge 35.1.37 and 34.1.42 on Temurin 8u504
**Error:** NoSuchMethodError: sun.security.util.ManifestEntryVerifier.<init>(Ljava/util/jar/Manifest;)V
**Root cause:** ModLauncher 8.0.6 and 8.0.9 call a JDK constructor removed by later Java 8 updates
**Fix:** Force ModLauncher 8.1.3 in selftest builds of forge-1.16.4 and forge-1.16.3
**Prevention:** Those proofs do not run the stock launcher of those Forge versions: a production launch must use an older Java 8

## [2026-11-06 18:09] Duplicate Widget.getHeight in Forge 1.16.1 development
**Context:** Client selftest and reobfJar of forge-1.16.1 with official mappings
**Error:** ClassFormatError: Duplicate method name getHeight; reobfJar: Duplicate key Widget/getHeight()I
**Root cause:** Forge 32 adds getHeight to Widget, and the official name of func_238483_d_ is the same
**Fix:** A Gradle task copies the mapped game without the second method, for dev client runs and reobfJar libraries
**Prevention:** Check that reobfJar passed, not only that a jar exists: a failed reobf leaves an unmapped jar in build/libs

## [2026-11-06 18:09] Popup counts lost on 1.15.2 and stale assembled sources
**Context:** Forking Canvas for 1.15.2, seen on the popup_open screenshot while the selftest passed
**Error:** Item counts missing in the recipe popup, with pass=64 fail=0
**Root cause:** The global matrix raises items as well, so the item renderer offset on top pushed the counts past the GUI far plane
**Fix:** Do not set blitOffset in the 1.15.2 Canvas; add inputs.file(buildFile) to the Sync task so filter changes apply
**Prevention:** Always view popup_open on a new render path: the selftest does not check how counts are drawn

## [2026-11-06 18:29] Crafting result selection never reached the client before RS 1.6
**Context:** Selftest of forge-1.12 on RS 1.5.28
**Error:** Timed out waiting for selected result on the client
**Root cause:** The client grid recomputes the result from its matrix and vanilla sends no slot updates for SlotCrafting
**Fix:** SelectionSync sends the selection to the client on open and on change
**Prevention:** Before RS 1.6 sync any server grid state the client result depends on

## [2026-11-06 18:29] Stray processing stack in the crafting matrix after reload on RS 1.5.28
**Context:** Selftest persist check of the pattern grid on forge-1.12
**Error:** Pattern result after reload timed out, crafting matrix slot 0 held the processing matrix stack
**Root cause:** Not found; emptying the processing matrix first did not help and no mod code writes the matrix
**Fix:** The reload check takes a new pattern grid
**Prevention:** Do not share a grid between processing checks and reload checks on RS 1.5.28

## [2026-11-06 18:29] Dedicated server selftest prints nothing under ForgeGradle 2
**Context:** runServerSelftest of forge-1.12
**Error:** Exit 0 and no RSP-SELFTEST lines
**Root cause:** The server log4j console appender needs a class missing from the dev class path, so redirected stdout is lost
**Fix:** The legacy Sync filter prints straight to FileDescriptor.out
**Prevention:** A run with exit 0 and no DONE line is no verdict

## [2026-11-06 18:29] ForgeGradle 2 jar fails on duplicate resources
**Context:** Pointing the resources output at the classes folder for FML dev runs
**Error:** reobfJar ZipException duplicate entry assets/rspolymorph/lang/en_us.lang
**Root cause:** The source set output lists the folder twice
**Fix:** jar duplicatesStrategy EXCLUDE and includeEmptyDirs false
**Prevention:** Build release jars after removing build/classes: a selftest build leaves stale folders

## [2026-11-06 18:33] Refined Storage 1.8 does not load on Forge 30.0.48 and later
**Context:** Adding forge-1.15.1 on the newest Forge in the maven metadata, 30.0.51
**Error:** NoSuchMethodError: net.minecraft.item.Item$Properties.setTEISR at RS PatternItem.<init>, during load_registries
**Root cause:** Forge renamed setTEISR to setISTER between 30.0.43 and 30.0.48, and the only RS build for 1.15.1 was compiled against 30.0.41
**Fix:** Pin forge_version to 30.0.43 and limit the metadata range to [30.0.43,30.0.48)
**Prevention:** On a beta RS line, boot the RS jar on the chosen Forge before anything else; the newest Forge of a version is not always the one its mods run on

## [2026-11-06 18:33] A coremod script cannot reach the java global
**Context:** Marker field added by a Forge JS coremod on Forge 30.0.x
**Error:** IllegalArgumentException: value [JavaPackage java.lang.Boolean.TRUE] from ASM SymbolTable.addConstant when the class is written
**Root cause:** The coremod engine filters classes: java.lang.Boolean.TRUE resolves to a JavaPackage object, not a value, and only fails when ASM writes the field
**Fix:** Pass the plain JS value true to FieldNode
**Prevention:** In a coremod use only Java.type on the allowed classes and plain JS values

## [2026-11-06 19:07] Refined Storage calls init() directly, past Forge's init event
**Context:** Attaching the side button from GuiScreenEvent.InitGuiEvent.Post on forge-1.15.1, which has no Mixin
**Error:** Selftest: 0 side buttons on the screen, 22 checks failed, while the widget existed
**Root cause:** RS re-inits the screen by calling init() itself (tabs, grid size), which clears its buttons without firing the event; only the final init(Minecraft,int,int) fires it
**Fix:** A coremod hook at the end of GridScreen.onPostInit, RS's own method, attaches the button
**Prevention:** Attach anything that lives in a screen's button list from the screen's own post init, not from the Forge init event

## [2026-11-06 19:07] Item lighting darkens overlays on Minecraft 1.14.4
**Context:** Popup screenshot on forge-1.14.4 using the 1.15.2 Canvas with GlStateManager
**Error:** Popup title, frame and icons drawn too dark, only visible on a screenshot; no check fails
**Root cause:** 1.14.4's fixed pipeline keeps the lighting state on after the screen and after item decorations; 1.15 draws without it
**Fix:** RenderHelper.turnOff when an overlay layer opens and after each item, turnOnGui before each item
**Prevention:** Look at a popup screenshot on every Minecraft below 1.15

## [2026-11-06 19:30] Stray stack after reload on RS 1.5.28 is plain RS behaviour
**Context:** Finding the cause of the crafting matrix slot 0 stack seen by the forge-1.12 selftest after a reload
**Error:** After a reload slot 0 held the input of the processing pattern and slot 1 was empty
**Root cause:** The onContentsChanged of the patterns handler in RS 1.5.28 copies a pattern in output slot 1 to the matrix when the grid is not in processing mode, and read fires it after the matrix was read. Same result with the coremod off
**Fix:** The reload check keeps its grid and empties the output slot, the kept pattern case is reported as SKIP, PlainRsProbe reproduces it
**Prevention:** Compare with the transformers off before changing a test to avoid a symptom

## [2026-11-06 19:30] Removing a coremod from fml.coreMods.load does not disable it in a ForgeGradle 2.3 dev run
**Context:** Running forge-1.12 without the transformers of the mod
**Error:** The probe run with the flag still printed node_patched=true
**Root cause:** GradleStart also reads FMLCorePlugin from the manifest of the mod jar on the class path and adds the coremod back
**Fix:** The plain_rs property also drops that manifest attribute
**Prevention:** Print the applied transformers in any run that claims to be without them

## [2026-11-06 19:30] A Java 8 JAVA_HOME breaks the forge-1.12.2 Gradle build
**Context:** Running the selftests of forge-1.12.2 with the script made for the ForgeGradle 2.3 targets
**Error:** Could not resolve org.gradle.toolchains:foojay-resolver:1.0.0
**Root cause:** forge-1.12.2 builds with RetroFuturaGradle on a newer Gradle, only forge-1.12 and below need Java 8
**Fix:** Run forge-1.12.2 without that JAVA_HOME
**Prevention:** Set the Java 8 JAVA_HOME only for forge-1.12 and below

## [2026-11-06 20:24] A commit with a pathspec drops the exec bit when core.filemode is false
**Context:** Fixing gradlew modes with git update-index --chmod=+x before a commit limited to explicit paths
**Error:** CI: ./gradlew: Permission denied, exit code 126, on every target that had mode 100644
**Root cause:** git commit -- paths rebuilds those entries from the working tree in a temporary index, and core.filemode=false on Windows keeps the mode of HEAD
**Fix:** Committed the index with no pathspec after update-index --chmod=+x, and checked git ls-tree HEAD
**Prevention:** After a mode change, commit without a pathspec and check git ls-tree HEAD before pushing

## [2026-11-06 20:57] Refined Storage 1.2.26 does not load without MCMultiPart
**Context:** First client run of the Forge 1.10.2 target
**Error:** The mod refinedstorage requires mods [mcmultipart] to be available; the game stops at the title screen and the selftest never starts, with no RSP-SELFTEST line
**Root cause:** RS 1.2.26 declares required-after:mcmultipart@[1.2.1,) and the earlier stub never ran the game
**Fix:** deobfCompile and obfMods on curse.maven:mcmultipart-239431:2340729 in forge-1.10.2
**Prevention:** Read the dependencies string of the RS tag before the first run; no RSP-SELFTEST line at all means the mods did not load

## [2026-11-06 20:57] ForgeGradle 2.x asset download gets HTTP 400 on old indexes
**Context:** getAssets of the 1.10 and 1.9 asset indexes
**Error:** Server returned HTTP response code: 400 for URL: http://resources.download.minecraft.net/..., five tries per object, about four minutes per run
**Root cause:** ForgeGradle asks over http, and the CDN refuses it for objects not cached yet
**Fix:** Download the missing objects of the index over https into ~/.gradle/caches/minecraft/assets/objects once; the game also runs without them, only sounds are missing
**Prevention:** Prefill the assets over https before the first run of a target on a new asset index; 1.10.2 uses index 1.10 and 1.9.4 uses index 1.9, which runObfClient must name

## [2026-11-06 20:57] A second init of an RS 0.x grid screen made the side button toggle twice
**Context:** Popup checks of the Forge 1.10 target on RS 0.8.10
**Error:** crafting.button_opens_popup: closed, popup_lists_both_outputs: []
**Root cause:** An init of the screen without a resize keeps buttonList and restarts the ids, so the old plain button of the side button fires with the same id as the new one
**Fix:** RecipeSelectionSideButton.detach removes the old plain button before the widget attaches a new one
**Prevention:** RS 0.x side buttons are not widgets: treat the plain button with the same id as owned by the mod's button

## [2026-11-06 20:57] containsVersion throws on an unlabelled version on Forge 1.10 and older
**Context:** metadata.requires_refinedstorage_floor on the Forge 1.10 target
**Error:** NullPointerException at DefaultArtifactVersion.containsVersion
**Root cause:** This Forge compares the labels first, and new DefaultArtifactVersion(version) has none
**Fix:** The selftest asks with new DefaultArtifactVersion(refinedstorage, version) from the forge-1.10 line down; the check itself is unchanged
**Prevention:** Use a labelled version whenever a dependency range is asked about

## [2026-11-06 20:57] A shift click on the RS 0.6.15 result slot is not a window click
**Context:** crafting.shift_craft_full_stack on the Forge 1.9 target
**Error:** selected=0 default=0
**Root cause:** ContainerGrid sends MessageGridCraftingShift when the Shift key is down, and transferStackInSlot does nothing, so the window click of the selftest could not craft
**Fix:** On forge-1.9 the selftest sends that message, which is what a real shift click sends; the expected 15 selected items and no default are unchanged
**Prevention:** Read slotClick of the target's container before saying a shift craft is broken

## [2026-11-06 21:19] Selftest reflection used development names in real Forge installs
**Context:** Selftest jar in official Forge 1.20.1 installs
**Error:** NoSuchMethodException SearchWidget.getValue and NoSuchFieldException hoveredSlot and xpos
**Root cause:** Reflection strings are not remapped by reobf; SRG names apply in production
**Fix:** Cast to EditBox and look up the SRG field names first
**Prevention:** Never reflect on Minecraft members by development name in code that runs in production

## [2026-11-06 22:18] Forge 1.20.1 multiplayer login stall not explained
**Context:** Real install, dedicated server and client, selftest driver, three fresh tries
**Error:** Client stays on Connecting with no handshake line; server logs lost connection: Disconnected 30 s later; 2 of 3 tries
**Root cause:** Unknown. Not reproduced in 3 connect-only tries of the same jars; no thread dump was caught during a stall
**Fix:** None yet. Fabric selftest reflection was fixed separately with intermediary names and a cast
**Prevention:** Take jstack of both sides 20 s after Connecting; a fresh game folder needs onboardAccessibility:false, and --server did not connect on 1.20.1 in the scratch launcher

## [2026-12-30 00:45] Picking a recipe also takes the item under the popup on 26.1.2
**Context:** Recipe popup open over the storage area of a grid, Refined Storage 3.6.1
**Error:** overlay.pick_over_storage_takes_nothing: the click also took 1 minecraft:blue_candle
**Root cause:** RS 3.x extracts on mouse release, from the cell under the cursor, and never looks at the press. The popup consumed the press only
**Fix:** The widget remembers that it consumed a press and the release is cancelled (MixinAbstractGridScreen on 26.1.2, MixinAbstractStretchingScreen on 1.21.1)
**Prevention:** An overlay that takes a press takes its release too

## [2026-12-30 00:58] A selftest click on a side button does nothing on RS 2.x
**Context:** overlay.escape_closes_popup_first on NeoForge 1.21.1, right after a scene that left the pointer over a stored item
**Error:** 0 recipes in the popup, not 40
**Root cause:** AbstractGridScreen.mouseClicked asks for the resource under the real pointer, whatever the coordinates of the click, and takes the click for it
**Fix:** The selftest moves the pointer away after that scene
**Prevention:** Call SelftestCompat.movePointer(mc, 0, 0) after any check that hovers the storage area

## [2026-12-30 00:42] The 26.1.2 selftest did not compile
**Context:** runClientSelftest -Pselftest on neoforge-26.1.2, main at 1.3.0
**Error:** cannot find symbol: variable INTERMEDIARY, class SelftestCompat
**Root cause:** The constant was added to the 1.21.1 SelftestCompat only, and a default build does not compile the selftest
**Fix:** Same constant in the 26.1.2 fork, always false there
**Prevention:** After a change in a SelftestCompat, compile every fork with -Pselftest

## [2026-12-30 01:37] Minecraft 1.12.2 crashes at start on a virtual screen
**Context:** forge-1.12.2 runClient under xvfb, on a machine without xrandr
**Error:** ArrayIndexOutOfBoundsException: 0 in Minecraft.setWindowIcon
**Root cause:** LWJGL 2 reads the screen modes from the output of the xrandr program and expects at least one
**Fix:** Run it with xrandr on the PATH; a script that prints one 1920x1080 mode is enough
**Prevention:** Install xrandr before running a client of 1.12.2 or older without a screen

## [2026-12-30 01:22] The 1.16.5 pattern section timed out on a busy machine
**Context:** pattern section of the forge-1.16.5 selftest, load 11 on 4 cores
**Error:** timed out waiting for the pattern to leave the output slot
**Root cause:** The click left before the client had the printed pattern, and the server ignores clicks from a client that disagrees with it
**Fix:** takePatternOutput waits until the client sees the same pattern as the server
**Prevention:** Wait for the client's copy of a slot before clicking it

## [2026-12-30 11:16] Release build of the 1.9 to 1.12 targets on Java 21
**Context:** collect_jars.sh --build called by the release script, JAVA8_HOME not set
**Error:** Could not determine java version from '21.0.10'.
**Root cause:** Gradle 2.14 to 4.10 start on Java 8 only, and the script falls back on the default JDK
**Fix:** Set JAVA8_HOME to a JDK 8 (Gradle keeps one in its jdks folder) and run the release again
**Prevention:** Set JAVA8_HOME before any build of all the targets

## [2026-12-30 11:16] A green build shipped a forge-1.11.2 jar without its screen classes
**Context:** forge-1.11.2 built twice at the same time in one folder, then rebuilt on the same Gradle daemon
**Error:** retromapReplacedMain: Index: 1, Size: 1, then BUILD SUCCESSFUL with 21 classes instead of 27
**Root cause:** Not proven: the state left by the two builds, in .gradle or in the daemon, made the next compile incomplete
**Fix:** Moved .gradle aside, deleted the outputs of build and built with --no-daemon: 27 classes
**Prevention:** Never build one target twice at once; compare the class list of each jar with the previous release before publishing
