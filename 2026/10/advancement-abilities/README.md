# Advancement Abilities Random

A Fabric mod for Minecraft 26.3. It plays like a roguelike: you start the run missing a bunch of everyday abilities, and every advancement you complete rolls a random one. Sometimes you get Sprinting back. Sometimes you get Phantom Wings.

## Install

Put the mod jar and [Fabric API](https://modrinth.com/mod/fabric-api) in your `mods` folder, on both the client and the server.

## Getting started

1. You can walk, jump, mine, build, craft, eat and fight. Everything under **Restored** below starts locked.
2. **Press `E` to open your inventory.** That earns *Taking Inventory*, which gives you your first roll.
3. From there, earn advancements as usual. Each one spins the slot machine and lands on a random ability from the pool.

- A red message above the hotbar names any ability you haven't unlocked yet.
- Type `/abilities` to see what's still locked, what you've rolled, and how many abilities are left in the pool. Hover over a name to see what it does.
- Recipe unlocks don't count. Only advancements that show up in the advancements screen do.

## The pool

Better rarities only start showing up after enough advancements, so the strongest boons come later in the run.

### Restored (you start without these)

| Ability | What it gives back |
|---|---|
| Sprinting | Sprinting |
| Crouching | Sneaking (shift still gets you out of boats and off mounts) |
| Swimming | Swimming. Until then you sink, but can walk along the bottom |
| Climbing | Ladders, vines and scaffolding |
| Sleeping | Beds and respawn anchors |
| Using Tools | Hoes, stripping logs, flint & steel, bone meal |
| Interacting with Mobs | Breeding, taming, shearing, leashing, milking |
| Using Items | Bows, shields, buckets, ender pearls, fishing rods |
| Trading | Villagers |
| Riding | Boats, minecarts, horses, pigs |
| Workstations | Enchanting tables, anvils, brewing stands, smithing tables, grindstones, beacons |

### Common (from the start)

| Boon | Effect |
|---|---|
| Quick Hands | Mine 30% faster |
| Long Arms | Reach 2 blocks further |
| Mountain Goat | Walk up full blocks without jumping |
| Heart Container | +1 max heart. Can be rolled up to 5 times |
| Iron Stomach | Get hungry half as fast |
| Cat Eyes | Permanent night vision |
| Brawler | Hit 1 heart harder |
| Thick Skin | +4 armor, always |

### Rare (after 3 advancements)

| Boon | Effect |
|---|---|
| Gills | Breathe underwater |
| Merfolk | Move and mine underwater at full speed |
| Moon Boots | Lower gravity: jump higher, fall slower |
| Frost Walker | Water freezes under your feet |
| Magnet | Items within 7 blocks fly to you (not ones you threw) |
| Fireproof | Fire and lava can't hurt you |
| Sixth Sense | Monsters within 24 blocks glow through walls |

### Epic (after 8 advancements)

| Boon | Effect |
|---|---|
| Spider Climb | Walk into any wall to climb it |
| Double Jump | Press jump again in mid-air |
| Molten Touch | Ores drop already smelted |
| Timber! | Chop one log to fell the whole tree (only real trees, not log cabins) |
| Vein Miner | Mine one ore to mine the whole vein, if your tool can harvest it |
| Vampire | Heal 1 heart for every kill |
| Cat's Landing | Never take fall damage |

### Legendary (after 15 advancements)

| Boon | Effect |
|---|---|
| Phantom Wings | Glide without an elytra. Fireworks boost you like normal |
| Extra Life | Survive a killing blow, once every 10 minutes |

## Tips

- Your roll order is fixed for each player in each world, so restarting the server won't reroll it.
- Revoking advancements with `/advancement revoke` takes back your most recent rolls.
- Crouch to break a single log or ore when you have Timber! or Vein Miner. You need Crouching unlocked for that.
- With both Double Jump and Phantom Wings, the first mid-air jump is the double jump and the second starts gliding.
- Creative and spectator players have every Restored ability, but no boons, so magnets and wall climbing stay out of the way while building.
