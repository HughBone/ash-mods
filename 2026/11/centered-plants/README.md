# Centered Plants

Hold **sneak** while right-clicking to place a plant, and it goes exactly in the middle of the block, not at the usual random offset.

Works on any block that vanilla nudges around: flowers, short/tall grass, ferns, bamboo, tall flowers (both halves), mangrove propagules, pointed dripstone, and others. Place normally (not sneaking) and you get vanilla behavior.

## How it works

Every block with a vanilla random offset gets one extra block-state property, `offset` (default `true`). Sneak-placing sets it to `false`, and those states return a zero offset, so the model, outline and collision box are all centered. Because it lives in the block state, it saves with the world and syncs to clients without any networking code. You need the mod installed on both the server and the client.

## Testing

`./gradlew runGameTest` places plants as a mock player, sneaking and not sneaking, and checks the offsets, the outline, both halves of a tall flower, and a save/load round trip.
