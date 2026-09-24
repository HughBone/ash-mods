# Effect Roulette

A Fabric mod for Minecraft 26.2. You get a random potion effect every 60 seconds.

## Setup

Drop the jar and [Fabric API](https://modrinth.com/mod/fabric-api) into your `mods` folder.
On a server, only the server needs it.

## Use

| Command | |
| --- | --- |
| `/roulette start` | Start rolling. You get your first effect right away. |
| `/roulette stop` | Stop rolling. |

Each effect lasts 60 seconds, so a new one takes over as the last runs out. Everyone rolls
separately, and restarting the server stops everyone.

Good and bad effects are both in the mix, but the harmless ones come up more often. Luck and
the omen effects are left out since you'd never notice them.
