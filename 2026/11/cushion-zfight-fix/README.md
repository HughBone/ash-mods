# Cushion Z-Fighting Fix

Cushions no longer flicker against blocks they share space with: walls, slabs, full blocks, and composters, cauldrons and hoppers (vanilla sinks the cushion inside these).

Client-only. It draws the cushion 0.002 blocks narrower on each side (about 1/30 of a pixel, which you can't see). The hitbox, placement and saved data are unchanged.

## Why it happens

A cushion is an entity, and its model is a full block wide. Vanilla 26.3 pulls each side in by only 0.005 model pixels (≈0.0003 blocks). That is too close to tell apart from a block face in the same spot, so the GPU picks the cushion or the block more or less at random, and some sides lose depending on the angle.

## Testing

`./gradlew runClientGameTest` (needs a display; headless: `xvfb-run -a ./gradlew runClientGameTest`)

The test builds 8 scenes: inside stone, planks and a slab, inside cobblestone and mud brick wall arms, and in a composter, cauldron and hopper. In each scene it takes screenshots of all four sides from 3, 12 and 32 blocks away, both head-on and at a 70° grazing angle, from two heights, near spawn and at x=100000. It takes every shot twice, with and without the cushion, and counts changed pixels inside the block face. Results go to `build/run/clientGameTest/cushion-zfight/results.csv`, and screenshots that show bleed are kept next to it.

Modes: `flush` (cushion sides exactly on the block faces) must z-fight, which proves each scene can catch the bug. `fixed` must not. `vanilla` is logged for comparison.

Env knobs: `CUSHIONFIX_SCENES=inside_stone,in_hopper`, `CUSHIONFIX_MODES=vanilla,flush,0.0001,fixed`, `CUSHIONFIX_QUICK=1` (a few shots only, about 1 minute).
