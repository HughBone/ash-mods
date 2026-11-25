# Centered Plants

Hold **sneak** while right-clicking to place a plant, and it goes exactly in the middle of the block, not at the usual random offset.

Works on any block that vanilla nudges around: flowers, short/tall grass, ferns, bamboo, tall flowers (both halves), mangrove propagules, pointed dripstone, and others. Place normally (not sneaking) and you get vanilla behavior.

A block added to an existing bamboo stalk or dripstone always lines up with it, sneaking or not. Centered plants stay centered when they grow or change: bamboo, bone-mealed grass and ferns, dripstone, opening and closing eyeblossoms.

## Compatibility

- **Saves:** centered plants stay centered across restarts. Plants from before the mod was installed don't move.
- **Removing the mod:** safe. No plants are lost, they go back to vanilla's random offset. If you add the mod back later, plants in areas that were saved without it stay at the random offset.
- **Multiplayer:** a server with the mod needs it on every client; others get a message saying so when they join. A client with the mod can join any server without it, where it does nothing.
- **Other mods:** plants from other mods work too. Client and server need the same block-adding mods; otherwise you get a message when joining.

Requires Fabric API.

## How it works

Every block with a vanilla random offset gets one extra block-state property, `offset` (default `true`). Sneak-placing sets it to `false`, and those states return a zero offset, so the model, outline and collision box are all centered. The extra states are numbered after all others, so the ids of vanilla states don't change.

## Testing

- `./gradlew runGameTest`: placement, growth, saving, ids, other mods' blocks.
- `./gradlew build runGameTest && python3 scripts/world_test.py --client`: real servers and a real client. Restarts the world, removes the mod (vanilla server), adds it back, joins with and without the mod, and compares every block state id with vanilla. Needs a display or `xvfb-run`, and accepts the Minecraft EULA.
