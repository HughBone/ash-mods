# Vanishing Blocks

Every time you move a set number of blocks, one random block type is deleted from the whole game, and a message just above the hotbar says which one.

## Commands (anyone can use them)

- `/vanishingblocks on` / `off`: start or stop deleting.
- `/vanishingblocks blocks <n>`: how many blocks you have to move per deletion (default 1).
- `/vanishingblocks list`: everything deleted so far.
- `/vanishingblocks`: status.

Settings and the deleted list are saved with the world.

## How it works

- Distance is counted per player (in 3D; spectators and teleports over 10 blocks don't count).
- Loaded chunks are cleaned in the background, the chunk closest to a player first, with at most 4 ms of work per tick. Sections are skipped by checking only their palette, so chunks without the block cost almost nothing. Removal causes no block updates, drops or container spills: the block just stops existing.
- Newly generated chunks have deleted blocks stripped out during generation (right before lighting), so they never show up. Old chunks loaded from disk are queued and cleaned like loaded ones.

## Testing

`./gradlew runGameTest` checks purging of loaded chunks, worldgen filtering and the move counter.
