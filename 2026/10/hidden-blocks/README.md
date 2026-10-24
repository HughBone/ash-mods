# Hidden Blocks

A Fabric mod for Minecraft 26.3. Every block in the world is invisible until you start mining it.
Once you hit a block it shows up and stays visible.

## Setup

Drop the jar and [Fabric API](https://modrinth.com/mod/fabric-api) into your `mods` folder.
It's client-only, so the server doesn't need it.

## Notes

- Entities, the block outline, and the mining cracks still show, so you can tell where things are.
- Fluids are hidden too, and since you can't mine them they stay hidden.
- Blocks you place are hidden unless something was already mined at that spot.
- Revealed blocks are forgotten when you leave the world.
