# Bring the recent fake-player updates to Carpet for MITE


This living ExecPlan follows the user-supplied planning rules at `A:/MITE-Work/YesSteveModel-Unofficial/.agent/PLANS.md`. Progress, discoveries, decisions and outcomes must remain current. The change target is `A:/MITE-Work/Carpet-FML3.4.2`; `A:/BTW-Work/Carpet-BTW` and other MITE projects are read-only references.

## Purpose / Big Picture


Players should be able to summon a fake player facing the same direction, adjust its direction with `/player look`, and right-click it to edit its equipment and full inventory. Fake players that were online should return when the save restarts. Ordinary players may manage only their own fake players and obey a configurable spawn switch and online limit; operators and the integrated-save owner bypass those restrictions. The inventory interface must predict clicks identically on the client and server, and initial head rotation must not take over another mod's positioning call.

## Progress


- [x] (2026-12-05) Read both implementations, target configuration/network entrypoints and repository state; preserve the user's existing Gradle Wrapper edit.
- [x] (2026-12-05) Verified mapped MITE APIs and implemented persistence, ownership, direction copying and lifecycle handling while retaining existing public API signatures.
- [x] (2026-12-05) Implemented shared inventory rules, RIC opening packet, native MITE window IDs/slot locks and non-exclusive client head initialization.
- [x] (2026-12-05) Updated command completion, configuration, English/Chinese localization and usage documentation.
- [x] (2026-12-05) Built successfully; actual FML client transformation and server class loading passed. Isolated server checks verified live permissions, inventory and removal/resummon. A second process restored items/NBT, direction, ownership and invincibility while leaving inactive fakes offline.
- [x] (2026-12-05) Final build and Maven Local publication succeeded at `org.moddedmite:carpet:1.0.4`; external temporary source, classes, test mod and launch script were removed. Production artifacts exclude the validation code.

## Surprises & Discoveries


The target uses `net.minecraft.ServerPlayer`, native MITE inventory rules and RustedIronCore (RIC) networking, rather than BTW's `EntityPlayerMP` and EMI networking. Existing MITE AutoFishing calls the public `FakePlayerController.isKnownFakeName`, so that method and other released return contracts must remain available. The only initial Git change is `gradle/wrapper/gradle-wrapper.properties`, which is outside this task.

MITE's `ContainerChest` takes the viewing player, not its inventory. Its slots require `setContainer` for native lock/unlock behavior, and its base merge helper does not enforce armor stack limits. The custom merge loop retains MITE stack/NBT comparison, validity and locks while enforcing destination limits. `IInventory` also requires `destroyInventory` and uses `getCustomNameOrUnlocalized`/`hasCustomName`.

Native armor validation also depends on the owner's cannot-wear-armor curse. The opening packet therefore includes the owner's eligibility, rather than applying the viewing player's curse to client predictions. The server still delegates armor acceptance to the real owner's native armor slots; the snapshot uses MITE's native armor type/pumpkin/skull rules. Other mods introducing additional dynamic armor rules may still need their own integration; server validation remains authoritative.

MITE's normal logout defers removal of the dead player from the chunk until the next world tick. Removing and immediately re-summoning within the same tick produced duplicate-UUID chunk diagnostics in the initial fixture. The controller now finishes logout with MITE's native immediate player-removal method, scoped to the fake only. Repeating both runtime phases passed without the duplicate diagnostics.

## Decision Log


Decision: Port only the fake-player feature set and its necessary lifecycle, inventory and networking support. Preserve MITE tick control, project coordinates/version, existing public methods, and RIC integration. Rationale: this avoids an unrelated rewrite or copying incompatible BTW APIs. Date/author: 2026-12-05, Codex.

Decision: Store a versioned roster in the overworld's `WorldSavedData`; keep items and normal player state in native player files. Rationale: native saves already persist inventories, while the roster needs active status, owner, invincibility and respawn location. Removing a fake marks it inactive rather than deleting its items. Date/author: 2026-12-05, Codex.

Decision: Retain the vanilla chest appearance but use the same custom container on both sides, opened by the existing RIC packet system. Initialize client head/body defaults when the remote-player local variable is first stored, using `@ModifyVariable`, not an exclusive `@Redirect`. Rationale: this carries over the fixes for click prediction and positioning-call compatibility. Date/author: 2026-12-05, Codex.

## Outcomes & Retrospective


The requested behaviors are implemented and CLI checks have passed, including a real isolated MITE server shutdown/restart. Client verification loaded the actual FML-transformed `NetClientHandler` without launching the game's main method and confirmed default initialization precedes native positioning/world insertion. The existing public API and version 1.0.4 are retained, and the normal artifacts have been published to Maven Local. No game window was opened; in-game visual QA and arbitrary third-party armor-rule compatibility remain unverified. Temporary validation code has been removed; generated worlds/logs remain only under ignored `build/validation`.

## Context and Orientation


Production sources are under `src/main/java/com/inf1nlty/carpet`. `util/FakePlayerController.java` creates fake players with a dummy network connection; `util/FakePlayerTickListener.java` advances them through RIC's server tick callback. `command/CommandPlayer.java` handles `/player`. `config/CarpetConfig.java` uses ManyLib's existing `config/Carpet.json`. `network/CarpetPacketHandler.java` registers RIC packets. Mixins are configured by `src/main/resources/carpet.mixins.json`, and translations are in `assets/carpet/lang/en_US.lang` and `zh_CN.lang`. A Mixin adds callbacks to an existing Minecraft method; its target signatures must be verified against the actual mapped development JAR.

## Plan of Work


Milestone one adds `util/FakePlayerSavedData.java`, updates the fake controller, and hooks server start/tick/shutdown and save handling. Verify MITE's native player-data read/write, OP checks, NBT and respawn APIs first. Keep the original `spawnFake` boolean, `removeFake`/`reportFakePosition` integer results and public fake-name predicate. Save ownership and active state, restore active fakes once per server, retain native player files, copy all server rotation fields, and count online owned fakes across dimensions.

Milestone two adds `inventory/FakePlayerInventory.java`, `FakePlayerContainer.java`, `FakePlayerEquipmentSlot.java`, a client-only opening helper and an RIC server-to-client opening packet. Reuse native armor-slot validation and the five-row layout: four equipment slots plus five blocked cells, 27 main slots and nine hotbar slots. Use native window IDs, transaction handling and slot synchronization rather than a new transfer protocol. Add narrowly scoped interaction guards and a client-only `NetClientHandlerMixin` for initial head defaults. Verify MITE's merge helpers instead of assuming BTW's protected methods exist.

Milestone three updates `CommandPlayer`, adds stable IDs `carpet.allowFakePlayerSpawn` (true) and `carpet.maxFakePlayersPerPlayer` (zero means unlimited), and keeps all related translation keys aligned in both languages. Extend `README.MD` to describe behavior and restrictions without changing unrelated build/publication settings or adding release versions.

Milestone four runs the build and inspects the actual output metadata/classes. Use only external temporary validation programs and isolated directories below ignored `build/validation`; never use `run/saves` or user configuration as a fixture. Verify permissions, persistence, inventory counts/NBT, rotation initialization and dedicated-server class separation when practical. Remove temporary code after use.

## Concrete Steps


From `A:/MITE-Work/Carpet-FML3.4.2`, inspect `git status --short` before and after edits. Verify native signatures with the JDK 17 `javap` against the target's mapped game JAR. Set `JAVA_HOME=C:/Program Files/Java/jdk-17` and use the existing Gradle cache `A:/gradle_cache/.gradle` if available; run `./gradlew.bat build --console=plain` and expect `BUILD SUCCESSFUL`. Do not replace or reset the user's Wrapper changes if the toolchain needs diagnosis.

## Validation and Acceptance


An ordinary player can summon a fake and copy the summoner's yaw/pitch, but cannot remove, re-summon or redirect another player's fake. `/player look <name>` changes rotation without moving the fake. Disabling spawn blocks ordinary new summons but not removal or automatic restoration; OPs/save owner bypass it and the zero/unlimited or positive online limit. Right-click inventory access remains unrestricted and closes when the fake becomes invalid. Shift transfers must not briefly place ordinary items into armor/filler slots; armor limits and native MITE restrictions must hold, with no item/NBT loss. An active fake restores inventory, position, view and invincibility after restart; a removed fake remains offline until re-summoned. Client initialization must preserve the original positioning call and allow later mod overrides. Record which of these were exercised versus checked only in source.

## Idempotence and Recovery


Repeated builds and local checks are safe. Never delete native player files or user worlds. The roster has its own version marker and preserves unowned legacy data rather than assigning it to an arbitrary player; administrative intervention is required for unowned or pre-existing player files. Do not overwrite unrelated Git edits or change reference projects. Temporary files may be removed only by their exact known paths.

## Artifacts and Notes


Initial state: only the Gradle Wrapper properties file was modified before this task. Build/runtime evidence will be added as checks complete.

Observed validation results:

    BUILD SUCCESSFUL
    MITE_FAKE_CLIENT_TRANSFORM_PASS
    MITE_FAKE_SERVER_CLASSLOAD_PASS
    MITE_FAKE_RUNTIME_PASS runtime1
    MITE_FAKE_RUNTIME_PASS runtime2

Temporary programs were kept outside the repository at `C:/Users/Eternity/AppData/Local/Temp/mite-carpet-parity-eaabab711e`; generated isolated worlds and logs are under ignored `build/validation/fake-parity-eaabab711e`. The first inventory fixture used a stack count larger than MITE's stone limit; it was corrected to use valid counts and the native maximum before rerunning successfully.

## Interfaces and Dependencies


Keep existing FML 3.4.2, RIC 1.5.0 and ManyLib 2.3.0 coordinates. Add `restoreFakePlayers(MinecraftServer)`, `reset()`, `copyFakeRotation(String, ICommandSender)`, `isAdministrator(ICommandSender)`, `canManageFake(ICommandSender, String)` and `getManageableFakeNames(ICommandSender)` to the controller while retaining its existing public API. Use native `WorldSavedData`/NBT for the roster, RIC `Packet`/`PacketReader`/`Network` for the opening message, and native `ContainerChest` slot synchronization for item transactions. Do not add a new networking framework, test framework or client dependency to common server code.

Revision note: created after the initial comparison to make this multi-part port reproducible and preserve the target's public API and unrelated local changes.

Revision note: updated after successful builds and actual FML checks to record MITE inventory/curse differences and restart verification evidence.

Revision note: completed after fixing and rechecking immediate logout/re-summon cleanup, publishing the existing version locally and removing temporary validation programs.
