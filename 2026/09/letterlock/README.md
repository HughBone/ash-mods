# LetterLock

A Fabric mod that slowly takes the alphabet away from you.

Run `/letterlock` and every 10 seconds a new random letter is locked. Any item
whose name begins with a locked letter is out of the game: it can't be placed or
used, it's confiscated from your inventory, and it disappears from the creative
menu. The world keeps closing in until there's nothing left to build with.

## Usage

`/letterlock` — starts the game. Run it again to stop and unlock everything.

Each announcement shows up in chat and as a title on screen. When a letter is
locked, matching items are taken from every player's inventory right away, so
there's no stockpiling ahead of a letter you think is coming.

The game ends on its own once all 26 letters are locked.

## Rules

- **Items are matched by their display name**, which is the name you see in your
  inventory — "Oak Log" locks under **O**, "Diamond Axe" under **D**.
- **Renaming doesn't help.** An item renamed in an anvil is still judged by its
  real name, otherwise renaming would be a free bypass.
- **Locked items can't be used**: no placing, no right-click use, no using them
  on entities, and no attacking with them.
- **Mining still works.** Breaking blocks with a locked pickaxe is deliberately
  allowed — otherwise a single unlucky letter could leave you unable to do
  anything at all.

Enforcement is server-side, so a modified client can't place a locked item. The
locked letters are sent to clients only so they can hide those items from their
own creative menu, and they're re-sent when a player joins.

## Install

Requires Fabric Loader and [Fabric API](https://modrinth.com/mod/fabric-api) on
Minecraft 26.2. Drop the jar in your `mods/` folder.

Works in singleplayer or on a server. On a server only the server needs the mod
for the rules to apply; clients that also have it installed get the creative
menu filtering too.

## Building

```sh
./gradlew build
```

The jar lands in `build/libs/`.
