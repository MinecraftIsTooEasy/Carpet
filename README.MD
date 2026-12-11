# Carpet Mod for MITE (FML-3.X)

Requires ManyLib 2.3.0+ and RustedIronCore 1.6.0+.

## Features

* Use `/tick warp` to test hours of farm activity in minutes.
* Spawn and manage fake players.

## Usage

* `/tick rate <rate>`: set the tick rate.
* `/tick warp <ticks>`: advance the world as fast as possible.
* `/player list`: list online fake players.
* `/player <name> spawn [at <x> <y> <z> [facing <yaw> <pitch>]] [in <dimension>] [in <gamemode>]`: summon a fake player. The shorter `spawn <x> <y> <z>` form also works. Dimensions accept IDs or `overworld`, `nether`, `end`, `underworld`; only administrators can choose `survival`, `creative` or `adventure`.
* `/player <name> shadow`: replace a real player with a fake carrying their current state. Players may shadow themselves; administrators may shadow others. Reconnecting takes the name back and restores the latest items. The single-player host cannot be shadowed.
* `/player <name> look`: copy your current view direction to a fake player.
* `/player <name> remove`: take a fake player offline.
* `/distance from [x y z]` and `/distance to [x y z]`: measure straight, horizontal and Manhattan distances. Omit coordinates to use your position, or use `/distance from <x> <y> <z> to <x> <y> <z>` directly.
* `/info block <x> <y> <z> [grep <regex>]`: inspect a loaded block's properties, light, power and wandering estimates; optionally filter the output.

Coordinates accept `~` offsets.

Use `all` or `*` as the target for `kill`, `remove`, `pos` and `invincible`.

## Player actions

* `/player <name> attack [once|continuous|interval <ticks>]`: attack or mine the target in view. Use `continuous` for mining and `interval` for repeated entity attacks.
* `/player <name> use [once|continuous|interval <ticks>]`: right-click the target or use the held item.
* `/player <name> jump [once|continuous|interval <ticks>]`: jump.
* `/player <name> drop [once|continuous|interval <ticks>]`: drop one held item; use `dropStack` to drop the whole stack.
* `/player <name> drop|dropStack <all|mainhand|slot>`: drop one item or whole stacks from the selected slots. Slots 0-35 are the inventory (0-8 are the hotbar); 36-39 are boots, leggings, chestplate and helmet.
* `/player <name> stop`: stop commanded actions and movement, and close the fake's open container.
* `/player <name> hotbar <1-9>`: select a hotbar slot.
* `/player <name> move [forward|backward|left|right|stop]`: control movement relative to the fake's view direction. Omit the direction to stop movement and clear sneaking/sprinting while keeping other actions.
* `/player <name> sneak|unsneak|sprint|unsprint`: control posture.
* `/player <name> mount [anything]` and `/player <name> dismount`: mount a nearby entity or dismount.
* `/player <name> look <north|south|east|west|up|down>`, `/player <name> look <yaw> <pitch>`, or `/player <name> look at <x> <y> <z>`: set the view direction. Angles and coordinates accept `~` offsets relative to the fake.
* `/player <name> turn <left|right|back>` or `/player <name> turn <yaw> <pitch>`: turn relative to the current direction.

Actions default to `once`. Intervals are measured in world ticks. Commands retain the summoner's management permissions. Actions pause while the inventory is being viewed or the fake is automatically eating; removal, death and restarting clear them. Commanded actions take priority over the matching AutoFishing build.

Automatic mining and attacks pause before they would break the held tool. Repair it or select another tool to resume; tools are not switched automatically.

## Diagnostics

* `/profile [health|entities] [ticks]`: sample server sections or the ten busiest entity and block-entity types. Default 100 ticks; range 20-24000.
* `/spawn mobcaps [dimension]`: show native mob counts and caps. MITE tracks hostile mobs below Y=60 separately from those at Y=60 or higher; `?` means no spawning round has supplied a cap yet.
* `/spawn list <x> <y> <z>`: inspect spawn entries, weights, group sizes, available space and sampled success rates using MITE's native selection and spawn checks.
* `/spawn mocking <true|false>`: count natural spawns without adding mobs; default `false`.
* `/spawn rates [reset|<type> <rounds>]`: inspect or change attempts per native spawning opportunity. Default `1`; `0` disables a group. MITE's time, weather and moon gates remain in effect.
* `/spawn mobcaps set <1-1400>`: change the base hostile cap and scale other groups proportionally. Native depth and eligible-chunk modifiers remain in effect.
* `/spawn tracking start [x1 y1 z1 x2 y2 z2]`: track natural spawns, optionally within a box in your dimension. `/spawn tracking` reports counts, hourly rates and successful/failed/cap-blocked rounds; `stop` reports and stops. `/spawn tracking <monster|animal|ambient|aquatic>` lists recent spawns.
* `/spawn entities <type> [all]`: list loaded mobs; `all` includes persistent mobs.
* `/spawn test [ticks [counter-color]]`: reset tracking and the selected counters, then tick-warp for the requested duration (default 72000). Tracking continues until stopped.
* `/perimeterinfo [x y z [mob]]`: count spawning spaces 24-128 blocks from the center, optionally checking a particular mob and listing sample positions. The scan may load surrounding chunks.
* `/track villager <iron_golem_spawning|breeding|clear>`: display native village diagnostics above villagers. `G`, `V` and `D` mean golems, villagers and doors. During breeding tracking, right-click with an emerald to mark the village center or a wooden door to show registered doors. Clear tracking before trading; original names are preserved.

Profiling and spawning diagnostics require an operator or the save owner.

## Building and rules

* `/draw <sphere|ball|diamond> x y z radius block [replace filter]`
* `/draw <pyramid|cone> x y z radius height <up|down> <x|y|z> block [replace filter]`
* `/draw <cylinder|cuboid> x y z radius height <x|y|z> block [replace filter]`

`sphere` is hollow and `ball` is solid. Blocks accept native names or numeric IDs, optional `:metadata`, and block-entity NBT, for example `chest{CustomName:"Store"}`. A replacement filter without metadata matches all metadata values; NBT filters use subset matching. Building commands require an operator or the save owner.

`/carpet list` lists this port's server rules. `/carpet <rule> [value]` inspects or changes one for the current session. `/carpet setDefault <rule> <value>` saves a startup value to `config/Carpet.json`; `removeDefault <rule>` restores its factory default. `list defaults` shows saved overrides, and `list <category>` filters by `tick`, `fakePlayer` or `creative`. These defaults use the existing ManyLib configuration and apply across saves. Rule changes require an operator or the save owner. `fillUpdates` controls neighbor notifications after `/draw` and defaults to `true`.

## Logs and counters

`/log` lists clickable subscriptions. `/log <channel>` toggles one; `/log <channel> <option>` subscribes with an option. Use `/log <channel> clear` or `/log clear` to unsubscribe. Operators and the save owner may append a player name to manage another player's subscriptions.

* Tab list: `tps`, `packets`, `mobcaps` (`dynamic`, `overworld`, `nether`, `end`, `underworld`) and `counter` (wool color, or comma-separated colors).
* Chat: `tnt`, `projectiles`, `fallingBlocks` and `explosions`, each with `brief` or `full` output. Brief trajectories show per-tick details on hover.
* `pathfinding <milliseconds>`: display nearby paths whose search took at least that long; default 20 ms.

Enable `carpet.hopperCounters` in `config/Carpet.json` to count hopper output into wool. It is off by default. Enabled counters consume the hopper's contents and group totals by wool color. `/counter [color [realtime]]` shows totals and hourly rates; operators and the save owner can use `/counter [color] reset`. Log subscriptions, counters and diagnostic samples reset when the server restarts.

## Fake players

Fake players inherit your view direction when summoned. Right-click one to access its equipment, inventory and hotbar; Shift-click is supported.

Automatic fishing and feeding pause while anyone has the inventory open, and resume after the last viewer closes it.

Online fakes return after restarting the world, keeping their position, direction, items and settings. Removing a fake keeps its saved items; summon the same name to restore them. Automatic respawn uses the saved position and direction, moving upward if blocked.

Regular players can summon and manage their own fakes. Operators and the save owner can manage all fakes and change invincibility. Inventory access is open to everyone.

## Configuration

Fake-player settings are in `config/Carpet.json`:

* `carpet.allowFakePlayerSpawn`: allow regular players to summon fakes; default `true`.
* `carpet.maxFakePlayersPerPlayer`: maximum online fakes per player across all dimensions; default `0` (unlimited).

Operators and the save owner bypass these limits. Changing them does not remove existing fakes or prevent restoration after a restart.

## Automatic feeding

Sneak-right-click a fake to open its feeding settings. Only its summoner, operators and the save owner can edit them. Feeding is off by default, with an empty whitelist and up to 18 food types. An empty whitelist allows no food; an empty blacklist allows all food.

Click food in your inventory to toggle it in the filter, click a listed food to remove it, or use the clear button. Filters distinguish item types and subtypes without moving items. Settings persist across removal and restarts.

Fakes eat permitted food from their own inventory when a full serving fits both hunger counters. During starvation, they may eat a serving that exceeds the deficit. Avoid unwanted food effects with the filter. Eating pauses while fishing, using another item or accessing the fake's own container.

With a compatible AutoFishing build, fakes eat between casts and then resume fishing. Update both mods together.

## Credits

Port of [Carpet](https://github.com/gnembon/fabric-carpet) by gnembon.
