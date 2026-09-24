# Pickup Teleport

Every time you pick an item up off the ground, you get teleported to a random spot
within 100,000 blocks. You keep the item.

The destination is always somewhere you can actually stand: on solid ground, not
inside a block, and never on lava. Water is fine. You stay in the same dimension.

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) for Minecraft 26.2.
2. Drop `pickup-teleport-1.0.0.jar` into your `mods` folder.

No Fabric API or config needed. The mod is active as soon as it's loaded.

Only the server side matters — on a multiplayer server, just the server needs it.

## Build

```sh
./gradlew build
```

The jar lands in `build/libs/`.
