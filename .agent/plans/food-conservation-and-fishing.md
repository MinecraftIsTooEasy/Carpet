# Conserve food and give eating a deterministic turn before recasting


This living ExecPlan follows `A:/MITE-Work/YesSteveModel-Unofficial/.agent/PLANS.md`. It extends the completed feeding feature described in `.agent/plans/fake-player-feeding.md`, but includes the context needed for this follow-up. Targets are both Carpet ports (`A:/BTW-Work/Carpet-BTW`, `A:/MITE-Work/Carpet-FML3.4.2`) and their existing AutoFishing integrations (`A:/BTW-Work/AutoFishing-BTW`, `A:/MITE-Work/AutoFishing-FML3.4.2`). Game sources and libraries remain read-only. Preserve existing changes, including MITE Carpet's unrelated Wrapper change.

## Purpose / Big Picture


An enabled fake should not eat a large meal for a tiny hunger deficit. It should wait until the actual food values can fit, choose a useful permitted meal, complete the current fishing cast, eat before the next cast, and resume fishing afterward. A missing or excluded food must never stall fishing. No arbitrary remaining-three-points threshold or general low-hunger overflow exception is wanted. The user explicitly approved a least-waste last resort only when the native starvation state is reached. MITE's `nutrition` counter is part of its hunger system, not its separate phytonutrient or protein micronutrient state; avoid calling that field merely “nutrition” in player-facing Chinese.

## Progress


- [x] (2026-12-05) Read both development skills, native food/item paths, the existing optional Carpet integration and all four target build configurations. No target AGENTS files found; MITE AutoFishing starts clean, while MITE Carpet contains prior work.
- [x] (2026-12-05) Implemented native full-fit selection, largest-fit ranking, starvation-only least-overflow fallback and the immediate Carpet pre-fishing operation. Preserved native stack/use/slot-restoration lifecycle.
- [x] (2026-12-05) Coordinated both AutoFishing ports through their existing optional Carpet boundary; MITE development now resolves the current Maven Local artifact. Added native in-use guards and settled MITE borrowed bait before starting a bite.
- [x] (2026-12-05) Built/published both Carpet versions locally and built both consumers. Both isolated native runs passed fit/no-fit, largest fit, least-overflow starvation, active-hook preservation, normal reeling followed by eating, repeated-bite original-slot restoration, actual native meal completion and recasting. Both standalone native checks passed without Carpet.
- [x] (2026-12-05) Audited final artifacts, native APIs and aligned locales, updated all four READMEs, and removed the entire external validation-program directory. No normal run worlds, graphical clients or remote publications were used.

## Context and Orientation


BTW Carpet uses `carpet.util.FakePlayerEatingController`, `FakePlayerController` and the normal 60-unit native `FoodStats`. `ItemFood.getHungerRestored()` is the authoritative restoration API, including `HighResolutionFoodItem` overrides; the older `getHealAmount()` has different units and is unsuitable. The unfinished hook is `BoneCarvingItem`, inherits `ProgressiveCraftingItem`, and declares `EnumAction.miscUse`, not food. Food detection must require genuine positive food value as well as the eat action.

MITE Carpet uses `com.inf1nlty.carpet.util` and `net.minecraft.ServerPlayer`. Each food has player-dependent satiation and nutrition; each gauge has its own current value and experience-dependent maximum. Satiation and nutrition are independent native counters, not a shared 20-unit vanilla gauge. `canIngest` remains authoritative for curses and eligibility. Native `setHeldItemInUse()` starts timed ingestion. A food that restores only one gauge need not create space in the other.

Both eating controllers already preserve stack counts/NBT when moving food to a spare hotbar slot and restore the previous selected index when done. They refuse to start with an active fish hook, another used item, sleeping/dead state or a fake-owned open container. Idle scans have a ten-tick delay. BTW fishing waits only four ticks after reeling; MITE can recast next tick, so these scans cannot guarantee an eating turn.

BTW AutoFishing lives in `com.inf1nlty.autofishing`; MITE lives in `org.moddedmite.autofishing`. Both have `compat.ModCompat` and `compat.carpet.CarpetIntegration` to avoid loading optional Carpet classes when absent. Extend this boundary, not the networking system. BTW resolves `org.moddedbtw:carpet:1.0.0:dev` already. MITE currently references the older GitHub-coordinate Carpet; use its current `org.moddedmite:carpet:1.0.4` named JAR from Maven Local for this new API. Keep versions and all unrelated dependencies unchanged.

## Plan of Work


Milestone one adds candidate selection using native restored amounts. Normal selection accepts only foods whose positive restored gauges fit the corresponding missing capacity and chooses the largest fitting total, with stable inventory-order ties. Preserve whitelist/blacklist checks and native eligibility. An oversized meal must not be chosen early just because the player can technically eat. Unknown BTW EAT-action-only non-foods do not supply a measurable restoration and are excluded rather than guessed. Split the controller's normal scan from a boolean start operation that reports whether it actually owns an active bite; do not reserve a turn based merely on hunger.

Milestone two exposes `FakePlayerController.tryEatBeforeFishing(serverPlayer)`, guarded by real fake identity and enabled settings. Add matching forwarding operations to the existing optional compatibility classes. When no hook is active, AutoFishing invokes this operation before equipping or casting a rod; a successful bite yields immediately. Native in-use guards keep fishing from changing slots during the bite. After completion the existing previous-slot restoration returns to the rod and the normal fishing state machine resumes. Do not remove hooks, change bait/durability logic, add packet types or retain pending locks.

Milestone three updates the two Carpet READMEs and both AutoFishing READMEs to explain food-value timing and current paired-version requirements. Build and publish existing Carpet coordinates locally first, then build the consumers. Verify with external temporary server programs in isolated `build/validation` directories; never touch normal `run` worlds or launch a graphical client. Exercise too-small deficits, exact fits, largest-fit selection, filtered food, actual timed consumption, independent MITE gauges, no-fit fishing progress, active-hook preservation, resumed rod selection and disabled settings. Native bowl completion was validated during the earlier feeding feature and its use-completion path is unchanged; this follow-up reruns actual bread ingestion, not a new bowl visual/runtime claim. Check optional Carpet-absent loading as relevant. Delete temporary sources/classes/JARs/init scripts afterward and inspect distributables to exclude all validation files.

## Concrete Steps


For each relevant Gradle invocation set `JAVA_HOME=C:/Program Files/Java/jdk-17` and `GRADLE_USER_HOME=A:/gradle_cache/.gradle`. In each Carpet root run `./gradlew.bat build publishToMavenLocal --console=plain`, then in each AutoFishing root run `./gradlew.bat build --console=plain`. Never invoke remote `publish`. Any temporary validation task is supplied through an external init script and is not checked into any project. Native server fixtures bind loopback on a random port, disable online mode, and use view-distance at least three.

## Validation and Acceptance


A fake with a small deficit and only an oversized food leaves the stack unchanged. With enough room for a whole meal it consumes one through native timing and chooses a larger fitting meal over a smaller fitting meal. A blocked/empty whitelist does not stop a fishing cast. An existing fishing hook remains untouched until normal reeling. Immediately before recast, a fitting permitted meal starts even if the controller's ten-tick scan is not due, fishing cannot switch its selected slot mid-bite, and afterward the fake returns to the rod and can recast. All GUI/persistence behavior stays unchanged. Report native checks separately from visual verification and arbitrary custom-mod food compatibility.

## Idempotence and Recovery


No persistence or version schema changes are needed. New calls are transient and use the existing fake controller lifecycle, with no extra threads, pending reservations or saved state. Build outputs and Maven Local are reproducible at existing versions. Keep isolated fixtures under ignored build output only. Preserve unrelated work and never clear dependency caches or user worlds.

## Surprises & Discoveries


Source and `javap` confirm that the unfinished fish-hook item uses `miscUse`, so it was not misclassified. BTW high-resolution foods demonstrate why using vanilla heal amounts would undercount or overcount restoration. MITE's nutrition can reach zero independently of satiation; strict no-overflow across both gauges can defer a native starvation remedy, so this edge case needs an explicit decision rather than a hidden fixed threshold.

BTW converts some excess food into body-fat saturation rather than discarding all of it; the requested full-fit policy deliberately avoids overeating for fat accumulation. MITE low-level capacity can be below one serving of bread, reinforcing the user-approved native-starvation exception. Native eating can complete before Carpet's end-of-player-tick cleanup; a recast-time call must finish the old controlled bite and restore its original slot before selecting a new bite, otherwise repeated meals can forget the original rod slot.

The external fixture reused a persisted enabled fake, whose existing automatic fishing could cast before setup. Fixture inventory reset now explicitly disposes of fixture-only hooks before each scenario, while the active-hook scenario verifies production never cancels them. Native Minecraft source checkout access modifiers do not always match the mapped target JAR; the MITE harness uses the actual public experience field for its high-capacity fixture, not a source-only level setter.

## Decision Log


Decision: coordinate at the existing AutoFishing-to-Carpet optional boundary through an actual start operation. Rationale: a hunger-only query or arbitrary delay can stall fishing or still lose a race; successfully starting native eating immediately prevents recasting without locks. Date/author: 2026-12-05, Codex.

Decision: preserve the current cast and do not introduce an early-reel safety threshold. Rationale: the user prioritizes conservation and has not asked to discard in-progress catches. Date/author: 2026-12-05, Codex.

Decision: prefer largest full-fit food, and only if none fits and native starvation is active select the lowest-overflow food, breaking equal-overflow ties by usable restoration. MITE starvation foods must actually restore its nutrition hunger counter; satiation-only foods are not a remedy for that state. BTW starvation requires food zero and body-fat saturation at most 0.01, matching its native damage branch. Rationale: user confirmed “仅真正饥饿时兜底”, not an arbitrary three-point early trigger. Date/author: 2026-12-05, Codex.

## Artifacts and Notes


Validation evidence and final output paths will be recorded here as checks finish.

Observed initial native results:

    CONSERVATION_PASS btw: fit selection, starvation exception, active hook, native meal, rod restoration and recast
    CONSERVATION_PASS mite: fit selection, starvation exception, active hook, native meal, rod restoration and recast
    STANDALONE_PASS btw: optional Carpet absent; common fishing classes loaded

Temporary programs are under `C:/Users/Eternity/AppData/Local/Temp/carpet-conservation-9a6d2f1c`. AutoFishing working directories are explicitly `build/validation/conservation-9a6d2f1c` and the corresponding `-standalone` fixture. They do not use normal run worlds. MITE's standalone check is in progress.

Final evidence includes `STANDALONE_PASS mite: optional Carpet absent; common fishing classes loaded`. Subsequent full native checks for both ports also passed the added normal-reel transition, consecutive-bite cleanup and MITE low-level oversized-bread starvation scenario. BTW uses two temporary synthetic standard `ItemFood` subclasses above its total capacity to exercise the otherwise uncommon overflow fallback; body-fat reserve correctly suppresses that fallback. All real ingestion/recast checks use native bread and rods, and verify the displaced item's NBT and remaining stack count.

All four final production builds reported `BUILD SUCCESSFUL`. JAR metadata versions remain Carpet BTW 1.0.0, Carpet MITE 1.0.4, AutoFishing BTW 1.0.0 and AutoFishing MITE 1.0.1. The final JARs contain no validation classes, mixin configuration or plan files. Both Carpet JAR hashes match Maven Local, as does BTW's named dev JAR; `javap` confirms the new `tryEatBeforeFishing` operation in both published APIs. MITE Git whitespace checks passed with existing line-ending notices only. All 19 feeding locale keys remain aligned and duplicate-free.

The complete external temporary directory listed above, including text sources, init scripts, classes and test JARs, was deleted. Isolated generated fixtures remain only under ignored `build/validation`, not in distributables or source. Installable outputs are `A:/BTW-Work/Carpet-BTW/build/libs/carpet-1.0.0.jar`, `A:/BTW-Work/AutoFishing-BTW/build/libs/auto-fishing-1.0.0.jar`, `A:/MITE-Work/Carpet-FML3.4.2/build/libs/[地毯]carpet-1.0.4.jar` and `A:/MITE-Work/AutoFishing-FML3.4.2/build/libs/[自动钓鱼]auto-fishing-1.0.1.jar`. Each pair should be updated together for the new operation. AutoFishing artifacts were built, not remotely published.

## Outcomes & Retrospective


Both requested conservation policies and deterministic fishing coordination are implemented and verified in native isolated server sessions. Normal feeding avoids restoration overflow and uses actual food values rather than item-name lists. Only the user-approved native-starvation exception permits least-overflow eating. Existing hooks are never discarded, meal completion restores the original rod selection even across repeated bites, and unavailable food does not stall a cast. Integration remains optional and uses existing boundaries; no new networking, persistent fields, threads or dependencies were introduced. Both Carpet versions are published to Maven Local and both AutoFishing consumers are rebuilt. Temporary validation programs are removed, all prior work and unrelated edits are preserved, and no graphical or arbitrary third-party consumable compatibility claim is made.

Revision note: created for the user's requested conservation optimization and deterministic fishing coordination; made both AutoFishing ports implementation targets because the handshake belongs at their existing optional integration boundary.

Revision note: recorded the explicit user-approved starvation-only exception and clarified MITE hunger-counter terminology after the user distinguished it from plant nutrients and protein. Also settled MITE bait reservations before starting a bite so later slot restoration cannot disturb active eating.

Revision note: recorded passing native consumption/recasting evidence, BTW body-fat semantics, MITE capacity and mapping-access differences, the fixture-only hook reset and the repeated-bite restoration fix. Production implementation is complete; final checks and cleanup remain.

Revision note: completed native reel-transition, repeated-bite, low-capacity and standalone checks; recorded production artifact/publication/localization evidence, updated pair-install requirements and external-program cleanup. Narrowed the validation description to the actual bread tests rather than implying a new bowl run. All milestones are now complete.
