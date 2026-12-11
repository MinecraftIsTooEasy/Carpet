# Carpet

---

# Carpet - v1.0.5

- Added fake-player actions, inventory management, automatic feeding and save restoration.
- Added commands for rules, log subscriptions, hopper counters, spawn diagnostics, profiling and building. See the [original mod's MCMOD page](https://www.mcmod.cn/class/2361.html) for details.
- Improved command completion and chat interactions; added tool durability protection for fake players.
- Now requires RustedIronCore 1.6.0+.

---

# Carpet - v1.0.4

- Added configurable limits for the TPS +/- hotkeys. The defaults are 10 TPS minimum and 200 TPS maximum, and both can be changed in the ManyLib menu.

---

# Carpet - v1.0.3

- The dummy can now automatically respawn, 
- with a default interval of 5 seconds (configurable via the manylib menu).
- It will automatically respawn at the summoned location, and you can enter coordinates to spawn a dummy

---

# Carpet - v1.0.2

- Dummies now support loading chunks

---

# Carpet - v1.0.1

- Added display for Tick Rate multiplier. Disabled by default; it can be enabled via the manylib menu.

---

# Carpet - v1.0.0

- Added some useful commands

* /tick health [ticks] Returns the average time the game spends on various tasks.
* /tick freeze: Stops entity, world time, block updates, and redstone processing.
* /tick step [ticks]: Advances the world by a given number of game ticks while the game is frozen.
* /tick rate [tps]: Changes TPS (ticks per second).
* /tick warp [ticks] [cmd]: Makes the game run as fast as possible within a set time.

* /player spawn [playername]: Summons a dummy.
* /player kill [playername]: Kills a dummy.
* /player remove [playername]: Removes the dummy.
* /player list : Lists all dummy instances.

---
