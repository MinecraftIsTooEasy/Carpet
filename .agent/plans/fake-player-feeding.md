# Add per-fake automatic eating and a safe settings menu to both Carpet ports


This living ExecPlan follows `A:/MITE-Work/YesSteveModel-Unofficial/.agent/PLANS.md`. Targets are `A:/MITE-Work/Carpet-FML3.4.2` and `A:/BTW-Work/Carpet-BTW`. Game sources, RIC, ManyLib and AutoFishing projects are read-only references. Preserve all prior fake-player work and unrelated existing edits, especially MITE's Gradle Wrapper change.

## Purpose / Big Picture


Normal right-click keeps opening the fake player's real inventory. Sneak-right-click opens a plugin-style chest settings menu, where the summoner or an administrator can enable automatic eating and maintain a food whitelist or blacklist. Displayed buttons and filter samples are only icons: clicking the viewer's food adds/removes a sample without consuming or transferring it. Eating is disabled by default. An empty blacklist permits native edible foods; an empty whitelist permits none. Settings survive restart with each fake's existing roster record.

## Progress


- [x] (2026-12-05) User explicitly selected both ports. Read both skills, GUI guidance and native interaction/food/container paths.
- [x] (2026-12-05) Implemented bounded per-fake food settings, save-owned cache and native eating state with removal/death/shutdown cleanup.
- [x] (2026-12-05) Added read-only menu containers, chest-derived screens and existing-network open/click packets; native item transactions are blocked for settings menus.
- [x] (2026-12-05) Integrated sneak interaction, persistence and matching English/Chinese tooltip/help documentation in both ports.
- [x] (2026-12-05) Both isolated server first-phase and process-restart checks passed, as did client screen loading without a game window. Covered forged/stale menu requests, all seven native click modes, filter limits, active-filter cancellation, food/bowl conservation and native nutrition.
- [x] (2026-12-05) Final source/localization/artifact audit passed; both production builds and existing-version Maven Local publications succeeded. Removed all external temporary sources, init scripts, class files and validation JARs.

## Context and Orientation


BTW sources are under `src/main/java/carpet`, use `net.minecraft.src.EntityPlayerMP` and bundled EMI networking. MITE sources are under `src/main/java/com/inf1nlty/carpet`, use `net.minecraft.ServerPlayer` and RIC networking. Both already have `FakePlayerController`, versioned `FakePlayerSavedData`, a real-inventory `FakePlayerContainer`, and a client opening helper. The new menu is separate from the real-inventory view. A ghost filter entry identifies an item type and subtype, not an inventory stack; it never contains a transferable item.

## Plan of Work


Milestone one adds a bounded item/subtype food-filter record, mutable per-fake settings, and an eating controller. Store the optional settings section in the existing version-one roster NBT without changing unrelated keys or breaking old saves. Cache settings within that save only. Keep at most one transient eating controller per online fake and clear it on removal, death/respawn and server reset. Check food periodically, honor native hunger/eligibility and use duration, and retain native food effects and returned containers. Do not eat while a fishing hook exists or another item is in use. Move food to a non-selected hotbar slot if necessary while preserving the displaced item; restore only the previous selected index after eating, never overwrite user-edited inventory slots.

Milestone two adds `FakePlayerSettingsContainer` and non-takeable slots using the normal chest layout. The top row has eating toggle, whitelist/blacklist toggle, clear filters, instructions and return-to-inventory; two more rows show up to 18 filter samples. The bottom shows the viewer's actual inventory as clickable, read-only food samples. A chest-derived screen overrides click dispatch only; native chest/item drawing remains responsible for OpenGL state. The screen sends a window-ID/slot intent through existing EMI or RIC, and never invokes normal item-transfer prediction. Block native window-click handling while this menu is active, including shift, drag, drop, number-key and creative-clone attempts, so no display icon can enter real inventories. Validate the active container, window ID, alive/range state and management permission on every settings action; never trust item NBT from the client.

Milestone three registers the new packets on their correct side, uses sneak interaction to choose the settings menu, and adds matching English/Chinese tooltip/help keys. Localize icons in client tooltips from a server-authored translation marker; do not treat those markers as authorization. Keep normal right-click inventory access unrestricted and preserve existing mod IDs, versions, dependencies and publication style.

Milestone four builds each port with JDK 17 and the existing `A:/gradle_cache/.gradle` cache, checks final artifacts and runs external temporary programs against isolated directories under `build/validation`. No graphical game client or user application may be opened. Test actual native use completion and remaining food/bowl behavior, blacklist/whitelist persistence, no food loss on full inventory, and menu packet forgery/slot leakage. Clean up temporary source/classes/test mods and publish only to Maven Local.

## Concrete Steps


Run `./gradlew.bat build --console=plain` independently in each project after native API adaptation. For validation, place any init script or harness outside the projects and set an explicit isolated working directory; do not use `run/` saves or config. After checks, run the existing `publishToMavenLocal` task, never remote `publish`. Inspect JAR contents for the new production types and absence of validation code.

## Validation and Acceptance


With eating off, fake behavior is unchanged. Sneak-right-click by a non-owner does not permit settings changes, while the owner and OP/save owner can manage them. Selecting food from the viewer's inventory changes only the bounded filter, not counts/NBT/cursor. No menu action or forged native window click can extract icons. Enabled hungry fakes consume permitted food using the native duration/effects, preserve displaced items and empty containers, and yield to active rods/items. After restart, the toggle, filter mode and entries are retained; old records default to off/empty blacklist. Report headless results separately from visual verification and arbitrary third-party consumable compatibility.

## Surprises & Discoveries


MITE's `Container.slotClick` is final and has native slot-lock behavior. A common override would therefore be inappropriate. Both ports will instead use the same read-only menu concept and their own native chest screen plus explicit small click-intent packet.

MITE separates ingesting food from item right-click actions: its native `setHeldItemInUse()` path is needed for soups, otherwise a bowl right-click can pour/place instead. Food eligibility includes nutritious EAT and DRINK actions and retains `canIngest` checks. BTW uses its native item manager instead. Both completed native timed consumption and returned an empty bowl during validation.

Reusing an already-saved validation world correctly retained its enabled whitelist and therefore invalidated the fixture's new-player-default assertion. Fresh, explicitly isolated fixture directories restored the intended first-phase precondition; second-phase checks deliberately reused each fixture to prove persistence.

## Decision Log


Decision: keep defaults off and settings owner/admin-only, while leaving the existing real inventory unrestricted. Rationale: new automation must not silently change existing saves, and other players should not reconfigure someone else's bot. Date/author: 2026-12-05, Codex.

Decision: use existing EMI/RIC transport for two small menu messages, retaining native container snapshots for icon display. Rationale: no new network framework or client-supplied item-stack authority is needed. Date/author: 2026-12-05, Codex.

## Idempotence and Recovery


All persistence is an optional additive section in each fake's existing roster record. Existing inventories/player files and unknown roster fields remain intact. Controllers are transient and bounded by online fakes, with no threads, timers or static references retained after reset. Every inventory move is a count-preserving swap, and menu icons live only in the separate display inventory. Keep original save data recoverable and never delete a user world or dependency cache for validation.

## Interfaces and Dependencies


Use top-level production types for food filter/settings/controller and menu/slot/screen. Common code must not load GUI classes on a dedicated server; open packets call an isolated client helper only on the client. Use server-owned integer window/slot fields for clicks, native food eligibility/actions and native NBT. Keep BTW at 1.0.0 and MITE at 1.0.4. No new library or persistent test module is required.

## Artifacts and Notes


External validation programs under `C:/Users/Eternity/AppData/Local/Temp/carpet-eating-bc608166c8` used server tick callbacks in isolated `build/validation/eating-bc608166c8-v2` directories, never `run/`. The client check initialized the actual loader and loaded the native chest-derived screen, but never invoked game main or opened a window. These temporary programs will be removed after the final checks.

Final status: that external temporary directory and all its files have been removed. BTW's final check used the fresh `build/validation/eating-bc608166c8-v3` fixture after deleting an unused new helper argument; its first-phase, client load and second-phase checks also passed. Generated isolated worlds remain only under ignored `build/validation`; normal saves were never used.

Observed output for both ports:

    EATING_CHECK_PASS btw first
    EATING_CLIENT_CHECK_PASS btw: chest screen loaded; click intents do not perform vanilla item movement; no game window.
    EATING_CHECK_PASS btw second
    EATING_CHECK_PASS mite first
    EATING_CLIENT_CHECK_PASS mite: chest screen loaded; click intents do not perform vanilla item movement; no game window.
    EATING_CHECK_PASS mite second

Pre-existing ManyLib server-side client-Mixin warnings on BTW and ModernMite optional TextFieldWidget warnings on MITE did not prevent native startup, transactions, save or restart. Native socket-close messages occur during fixture shutdown.

Both builds reported `BUILD SUCCESSFUL` for `build publishToMavenLocal`. All 19 feeding locale keys are aligned in both languages, including tooltip hints, without duplicates. MITE's `git diff --check` passed (line-ending notices only). Both final JARs contain all eight new production types and no harness or `.agent` content, and their SHA-256 hashes match Maven Local. BTW's named `dev` JAR also matches its local publication.

Installable outputs are `A:/BTW-Work/Carpet-BTW/build/libs/carpet-1.0.0.jar` and `A:/MITE-Work/Carpet-FML3.4.2/build/libs/[地毯]carpet-1.0.4.jar`. Existing coordinates remain `org.moddedbtw:carpet:1.0.0` (with `dev` for named development use) and `org.moddedmite:carpet:1.0.4`. No remote publication or version change occurred.

## Outcomes & Retrospective


Both ports implement the requested controls and passed isolated native server/runtime and restart checks, native menu transaction rejection and client screen loading. Settings remain per fake and save-owned; display samples never become real items, native food timing/effects/container remainders are retained, and reset/removal/death/shutdown release transient eating state. Both production artifacts are built and published to Maven Local at the unchanged versions. All external temporary validation programs were deleted. No graphical or arbitrary third-party consumable compatibility claim is made. The additive roster format and unrelated Wrapper edits were preserved.

Revision note: created after both targets were confirmed, with a read-only menu design that works around MITE's final click method and prevents real-item/icon mixing.

Revision note: recorded native ingestion differences, passing end-to-end server/restart and headless client loading evidence, and the non-idempotent first-phase fixture discovery so future validation does not mistake persistent settings for a default-value regression.

Revision note: completed artifact/localization audits and local publication, recorded the final fresh BTW fixture and named-development artifact hash, and documented removal of the entire external validation directory. All required implementation milestones are now complete; visual QA remains explicitly unclaimed.
