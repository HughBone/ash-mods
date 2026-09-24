# Build Color Swap

Every 60 seconds (configurable) the allowed build color changes. Your inventory is cleared and
the creative menu only shows blocks of the new color. The same color never comes
up twice in a row.

For Minecraft 26.2 (Fabric). Install on **both the server and the client**.

## Commands

Requires OP (permission level 2).

| Command | Effect |
| --- | --- |
| `/colorswap start` | Start the cycle. |
| `/colorswap stop` | Stop it and unlock every block. |
| `/colorswap skip` | Jump to a new color now. |
| `/colorswap interval` | Show the current interval. |
| `/colorswap interval <seconds>` | Set the swap interval (1-3600 seconds). |

## Notes

- 1052 blocks are sorted into the 16 dye colors. Each block belongs to one color.
- While a color is active the creative menu only shows things you can place.
  Swords, tools, food, enchanted books and spawn eggs are hidden; boats,
  paintings, item frames and other entity-placing items stay.
- Each swap shows the new color as a title across the middle of the screen: a
  square in that color, then its name.
- The interval survives until it is changed again; shortening it takes effect
  on the round already in progress.
- Join mid-round and you get the current color right away, without the title.

## Regenerating the color list

The block-to-color list is generated from the Minecraft jar. Needs Pillow
(`sudo apt install python3-pil`):

```bash
python3 tools/generate_block_colors.py src/main/resources/assets/colorswap/block_colors.json
```

Point it at another version with
`MC_CLIENT_JAR=~/.gradle/caches/fabric-loom/<version>/minecraft-client.jar`.
