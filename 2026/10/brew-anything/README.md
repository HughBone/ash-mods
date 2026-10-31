# Brew Anything

A Fabric mod for Minecraft 26.3. Every item and block in the game can go in a brewing stand, and each one makes a potion. A Potion of Bedrock gives you Resistance 10,000,000. A Potion of TNT makes you explode. A Potion of Oak Sapling grows a giant tree under your feet.

## Install

Put the mod jar and [Fabric API](https://modrinth.com/mod/fabric-api) in your `mods` folder, on both the client and the server.

## How to brew

1. Make an **Awkward Potion** (Water Bottle + Nether Wart) or a **Thick Potion** (Water Bottle + Glowstone Dust).
2. Put it in a brewing stand with any item or block as the ingredient.
3. You get a **Potion of _whatever you put in_**. Its tooltip says what it does.

- **Vanilla potions are never replaced.** Every vanilla brewing ingredient (Sugar, Slime Block, Breeze Rod, Cobweb, Stone, Pufferfish, Phantom Membrane, Redstone, Glowstone Dust and the rest) still makes its normal potion and nothing else, from any base. Everything else brews into an Awkward or Thick Potion.
- **Gunpowder** turns any of these potions into a splash potion, and **Dragon's Breath** turns a splash potion into a lingering one. You can also start from a splash or lingering Awkward or Thick Potion. Thrown potions hit every creature they splash, so you can make a zombie explode, put a mob in jail, or give a cow the Final Boss treatment.
- Drinking the same potion again restarts it.

## The potions

### Your body

| Ingredient | Potion |
|---|---|
| Bedrock | **Resistance 10,000,000.** Nothing can hurt you (except `/kill`), nothing can knock you back, and you sink like a rock. 60s |
| Netherite Block | **Heavy.** Triple gravity, no knockback, no fall damage, and any fall of four or more blocks blows a crater where you land. 45s |
| Feather | **Featherweight.** A tenth of normal gravity, huge floaty jumps, and gusts of wind push you around. 60s |
| Apple | **Newton's Revenge.** Gravity is reversed and you fall up into the sky. When it wears off you get Slow Falling. 12s |
| Slime Ball | **Bouncy.** You bounce off every floor, wall and ceiling forever. Sneak to land. 60s |
| Packed Ice | **Greased.** Zero friction. You keep speeding up and you can't stop. 45s |
| Elytra | **Flight.** Creative-style flight. You get a warning 5 seconds before it runs out. 60s |
| Red Mushroom | **Super Mushroom.** You grow three times taller, hit twice as hard, and stomp anything you land on, Mario style. With the power-up jingle. 60s |
| Brown Mushroom | **Mini Mushroom.** You shrink to a fifth of your size and float like Mini Mario. 60s |
| Glass | **Glass Cannon.** You deal 10x damage and you're invisible, but you have exactly one heart and shatter when hit. 60s |
| Golden Apple | **Absorption CCLV.** 1,020 golden hearts, more than fit on your screen. 2 min |
| Enchanted Golden Apple | **Everything good.** Every beneficial effect in the game at level X at once. 60s |
| Totem of Undying | **Nine Lives.** The first nine times you'd die in the next three minutes, you pop a totem instead. |
| Bucket of Pufferfish | **Puffed Up.** You inflate to three times your size, and anything touching you gets poisoned. 30s |
| Cactus | **Cactus Skin.** Whatever hits you takes double the damage back, and brushing past you stings. 60s |
| Cookie | **SUGAR RUSH!!!** Speed X, Haste X and screaming for 30 seconds. Then the crash: Slowness, Mining Fatigue, Weakness. |
| Cinnabar | **Mad Hatter.** Cinnabar is mercury ore. Every three seconds you get a random effect at a random level. 40s |
| Cod / Salmon / Tropical Fish | **Fish Out of Water.** You can only breathe underwater, where you swim like a dolphin. On land you suffocate and flop around. 60s |
| Soul Lantern | **Ghost.** Spectator mode for 15 seconds, so you can fly through walls. You're put back above ground afterwards. |
| Nether Star | **Godhood.** Creative Mode for 30 seconds. |
| Dragon Egg | **Final Boss.** 100 hearts, 1.6x size, extra damage, and every player nearby gets a purple boss bar with your name on it, plus boss music. 2 min |
| Poisonous Potato | **Couch Potato.** You turn into a giant potato. You can't move, but you heal very fast. 45s |
| Milk Bucket | **Lactose Intolerant.** Violent sneezes fling you backwards every couple of seconds. 20s |
| Sponge | **Sponge.** You soak up all the water within 12 blocks and swell up according to how much you drank. |

### Mayhem

| Ingredient | Potion |
|---|---|
| TNT | **You explode.** A four second countdown, flashing and beeping, then a blast bigger than TNT. You are not immune. |
| Fire Charge | **Human Cannonball.** You're fired the way you're looking and explode on impact. You're fine. |
| Firework Rocket | **Blast Off.** You rocket into the sky and burst into fireworks at the top, then drift down with Slow Falling. |
| Wind Charge | **Laser Arrows.** Arrows you shoot (bow or crossbow) have no gravity and fly in a perfectly straight line until they hit something. 60s |
| Dried Ghast | **Gale Force.** Every time you sneak, a wind burst launches you up and forwards and blows everything nearby away. 30s |
| Creeper Head | **Creeper.** Hold sneak for a second and a half and you explode. You survive and can do it again. 60s |
| End Crystal | **Volatile.** You regenerate constantly under a beam of light, but if anything hits you, you explode. 60s |
| Blaze Rod | **Flamethrower.** A constant stream of fireballs out of your face. Fire Resistance included. 15s |
| Dragon Head | **Dragon's Breath.** Spit an Ender Dragon fireball every second. 15s |
| Wither Skeleton Skull | **Wither Storm.** Fire wither skulls rapidly, one in five of them the blue kind. 12s |
| Trident | **Thor.** Lightning strikes wherever you look every three quarters of a second. You're immune. 20s |
| Echo Shard | **Sonic Boom.** Fire a Warden's sonic boom out of your chest every second and a half. 15s |
| Arrow | **Porcupine.** A ring of 16 arrows shoots out of you in every direction, twice a second. 15s |
| Mace | **Home Run.** Everything you hit is launched straight up into the stratosphere. 60s |
| Stick | **Knockback 1000.** Everything you hit flies across the map. 60s |
| Anvil | **Anvil Rain.** Anvils drop out of the sky onto every creature around you. They vanish once they land, so it's not an iron farm. 10s |
| Heavy Core | **Black Hole.** You become a singularity. Mobs, items and the ground itself are torn up and pulled into you from 24 blocks away. 12s |
| Any sword | **Sword Storm.** Four copies of the sword orbit you and slice anything that gets close. 30s |
| Bell | **Alarm Bell.** When you're hit you ring, which knocks everything back and makes every monster within 48 blocks glow. 60s |
| Goat Horn | **Battering Ram.** Sprint into things to launch them, goat style. 60s |
| Ink Sac | **Squid Jet.** Squirt ink that blinds everything nearby, and rocket backwards. |
| Piston | **Force Field.** Everything within five blocks gets shoved away: mobs, arrows, items. 30s |
| Sticky Piston | **Tractor Beam.** Every creature within 20 blocks is dragged towards you. 20s |
| Shield | **Deflector.** Arrows, fireballs and tridents bounce back at whoever fired them. 60s |

### Mobs

| Ingredient | Potion |
|---|---|
| Emerald | **Celebrity.** Every villager within 64 blocks walks over to see you, and you get Hero of the Village V. 60s |
| Wheat | **Love Is in the Air.** Every animal within 32 blocks goes into love mode at once. |
| Bone | **Who Let the Dogs Out.** Six tame wolves appear around you. |
| Honey Bottle / Honeycomb | **Bodyguard Swarm.** Eight bees follow you around and sting whatever attacks you, or any monster nearby. 60s |
| Lead | **Leash Everything.** Every mob within nine blocks is on a leash held by you, creepers included. |
| Name Tag | **Dinnerbone.** Every mob within 32 blocks is renamed Dinnerbone and turns upside down. Some sheep become jeb_ and go rainbow. |
| Saddle | **Ride Anything.** Right-click any mob to climb on: creepers, ghasts, the Warden. 2 min |
| Target | **Bullseye.** Every monster within 48 blocks targets you specifically, and you glow. 30s |
| Observer | **Paranoia.** Every mob within 32 blocks stops what it's doing and stares at you, silently. 45s |
| Spyglass | **Eagle Eye.** Every creature within 128 blocks glows through walls. 60s |
| Carved Pumpkin / Jack o'Lantern | **Happy Halloween.** It turns midnight, every mob nearby puts on a pumpkin, bats swarm out, and the darkness pulses. 60s |
| Cake | **Happy Birthday.** A note block band plays Happy Birthday with fireworks, and then you get a lit candle cake. |
| Spawner | **Monster Spawner.** You are one. A random monster appears near you every two seconds. 30s |
| Sculk Sensor | **Echolocation.** You're blind, but every two seconds you click and see every creature within 48 blocks through the walls. 60s |
| Sculk Shrieker | **Shriek.** You let out a sculk shriek. A Warden answers. |
| Shulker Shell | **Zero-G Zone.** Everything within 16 blocks floats off into the sky. Except you. 30s |
| Gold Block | **Midas Touch.** Mobs you hit turn into solid gold blocks, and the ground under your feet turns gold for a while. All your food turns into gold nuggets. 60s |
| Wither Rose | **Death Aura.** Everything within six blocks withers, and flowers you walk past turn into wither roses. 30s |
| Sulfur | **Stench.** You smell like rotten eggs. Anything within six blocks gets nauseous and poisoned, and runs away. 60s |
| Potent Sulfur | **Toxic Stench.** The same, with a 12 block yellow cloud. 60s |
| Snow Block | **Snow Golem.** You leave a trail of snow and pelt every monster in sight with snowballs. 60s |
| Blue Ice | **Frozone.** Water freezes under your feet, and anything you hit is frozen in a block of ice. 60s |
| Any spawn egg | **Egg Layer.** Every three seconds you lay an egg and a baby of that mob hatches out. Boss eggs only hatch once. |

### Travel

| Ingredient | Potion |
|---|---|
| Ender Pearl | **Teleportitis.** You teleport to a random spot nearby every two seconds. 30s |
| Chorus Fruit | **Body Swap.** Every three seconds you trade places with a random creature within 32 blocks. 30s |
| Eye of Ender | **Eye of Ender.** You *are* the eye. You fly across the sky to the nearest stronghold and land right on top of it. |
| Map | **Lost.** You're dropped somewhere 2,000 to 8,000 blocks away, with Slow Falling. |
| Recovery Compass | **Return to Sender.** You're teleported to where you last died, even in another dimension. |
| Clock | **Time-lapse.** Time runs 72 times faster for 20 seconds, so you watch a whole day go by. |
| Obsidian | **Portal.** A lit Nether portal appears around you, with you already standing in it. |
| End Portal Frame | **Trapdoor to the End.** The floor under you turns into an End portal for five seconds. |
| Scaffolding | **Nerd Pole.** A scaffolding tower shoots up under you and carries you 25 blocks into the air. |
| Any boat | **Ice Road.** You're put in the boat, and blue ice paves itself under you wherever you steer, even on land. 30s |
| Minecart with Furnace | **Choo Choo.** You're a steam locomotive: full speed ahead, no brakes, with a whistle, and anything in your way gets flattened. 20s |
| Heart of the Sea | **Moses.** The sea parts around you. Walk down to the ocean floor and the water closes up behind you. 60s |
| Lily Pad | **Water Walker.** Lily pads appear under your feet, so you can walk across lakes and oceans. 60s |
| String | **Spider-Man.** You climb walls, and sneaking fires a web line that yanks you towards whatever you're looking at. 60s |
| Ender Chest | **Swap Space.** Your inventory and your Ender Chest swap contents. Your hotbar stays put. |

### The world

| Ingredient | Potion |
|---|---|
| Any sapling, propagule or fungus | **Giant Tree.** A colossal tree of that wood, 30 to 40 blocks tall, grows out of the ground right where you stand, and you ride it to the top. Fungi grow giant Nether mushrooms with shroomlights. |
| Any hoe | **Harvest Festival.** The ground around you turns into a field of fully grown crops. |
| Bamboo | **Bamboo Forest.** A dense bamboo jungle shoots up around you in an instant. |
| Poppy | **Flower Power.** Flowers bloom in your footsteps. 60s |
| Bone Meal | **Fertility.** You're walking bone meal. Crops, grass and saplings around you grow like crazy. 30s |
| Sculk Catalyst / Sculk | **Sculk Bloom.** The Deep Dark spreads from your feet. 60s |
| Amethyst Shard | **High Note.** You sing a note so high that every block of glass within 24 blocks shatters. |
| Iron Bars | **Jail.** A cage of iron bars slams down around you. Better as a splash potion. |
| Torch / Glow Berries / Lanterns / Glowstone | **Walking Lightbulb.** You give off real light that lights up caves. 2 min |
| Flint and Steel | **Pyromaniac.** You're fireproof, you leave a trail of fire, and anything you touch catches fire. 20s |
| Water Bucket | **Personal Rain Cloud.** It rains on you and only you. Endermen and blazes nearby don't like it. 60s |
| Hopper | **Vacuum.** Every dropped item and XP orb within 24 blocks flies to you. 30s |
| Furnace / Blast Furnace / Smoker | **Inner Furnace.** Everything in your inventory that can be smelted is smelted. You also catch fire. |
| Enchanted Book / Enchanting Table | **Wild Magic.** Everything you're carrying gets random enchantments up to level X, curses included. Yes, the dirt too. |
| Any ore | **Ore Sense.** Every block of that ore within 32 blocks glows through the walls for a minute. |
| Any pickaxe or shovel | **Excavator.** Every block you mine takes out a cube around it: 3x3x3 for wood and stone, 5x5x5 for iron and diamond, 7x7x7 for gold and netherite. 60s |
| Any axe | **Timber.** Chop one log and the whole tree comes down. 60s |
| Jukebox / any music disc | **Walking Jukebox.** The song plays out of you and every mob nearby dances. The jukebox picks a random disc. |

### Everything else

Everything without a potion of its own still brews:

- **Any other block** makes **Prop Hunt.** You turn into that block for a minute. Stand still and nobody will find you.
- **Any other item** makes **Item Rain.** A personal storm of that item rains down around you for 30 seconds. The items can't be picked up and melt away when they land.

## Testing

`./gradlew runGameTest` brews through a real brewing stand (including checking that vanilla recipes still win), drinks and splashes potions, then runs every potion on a zombie and a player and fails if anything throws.
