# Damage Shrink

Every time you take damage, you shrink by 10%.

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) for Minecraft 26.2.
2. Drop [Fabric API](https://modrinth.com/mod/fabric-api) and `damageshrink-1.0.0.jar` into your `mods` folder.

## How it works

- Take a hit, get smaller. Blocked hits don't count.
- You shrink your hitbox, reach and camera too, so small means hard to hit but hard to reach.
- There's no cap on how far you shrink, though Minecraft itself won't render a player
  below 1/16 size, so that's where you bottom out in practice.
- Dying resets you to normal.

## Commands

Requires permission level 2 (gamemaster), so ops in multiplayer and cheats in singleplayer.

| Command | Effect |
| --- | --- |
| `/damageshrink off` | Stop shrinking players on hit. Sizes stay as they are. |
| `/damageshrink on` | Start shrinking again. |
| `/damageshrink reset` | Put every online player back to normal size. |

The on/off setting applies to the whole server and resets to on when the server restarts.

Server-side: only the server needs the mod.
