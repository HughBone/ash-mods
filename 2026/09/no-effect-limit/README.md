# No Effect Limit

A Fabric mod for Minecraft 26.3. Removes the level 255 cap on potion effects.

## Setup

Drop the jar and [Fabric API](https://modrinth.com/mod/fabric-api) into your `mods` folder.
Put it on the server and on every client. The client keeps its own copy of your effects, so
without the mod it caps them at 255 again, and things it works out itself (like how high Jump
Boost makes you jump) come out wrong.

## Use

`/effect give` takes any amplifier now, not just 0 to 255:

```
/effect give @s minecraft:speed 60 1000
```

Effects from anywhere else (potions, data packs, other mods) aren't capped either, and they
save and load past 255.

Amplifier 0 is level I, so the amplifier is one lower than the level you see.
