# Pickup Mob Spawn Trivia

Two independent pranks that trigger when you pick up an item. Both are off by default.

Needs Fabric and Fabric API. Put the `.jar` in your `mods` folder.

## Mob spawn

Pick up an item, and mobs appear — one per item, anything in the game.

```
/pickupmobspawn on
/pickupmobspawn off
```

## Trivia

Pick up an item, and you are frozen in place until you answer a multiple-choice
question. A small menu pops up in the middle of the screen with the question and four
buttons, A–D. Escape won't close it. Click the right answer to move again. A wrong
answer greys out that button, leaves the question up, and permanently costs you a heart
of max health. Lost hearts stay lost through death and relogging, but you never go below
one heart.

The menu needs the mod installed on the client too. A player joining without it gets
the question in chat instead and types `A`, `B`, `C` or `D` to answer.

No question is asked twice while trivia is on. The pool is shared by everyone on the
server, and once every question has been asked the server is told so and trivia
switches itself off. Turning it back on, or reloading the config, starts a fresh run
through the whole pool.

```
/pickuptrivia on
/pickuptrivia off
/pickuptrivia reload
```

Questions live in `config/pickupmobspawn/trivia.json5`, written with a sample set
the first time the mod runs. Each question needs exactly four choices in A–D order:

```json5
{
  enabledByDefault: false,
  questions: [
    {
      question: "Which block is required to craft a beacon?",
      choices: ["Diamond", "Nether Star", "Emerald", "Echo Shard"],
      answer: "B",
    },
  ],
}
```

Comments and trailing commas are fine. `/pickuptrivia reload` picks up edits without
a restart. A malformed question is skipped rather than breaking the rest of the file.

Both commands need operator permission, and both features turn off again whenever the
world reloads (unless you set `enabledByDefault`).
