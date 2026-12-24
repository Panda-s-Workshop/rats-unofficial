# Rats for Minecraft 26.4.1 / NeoForge 26.4.1.5-beta (unofficial port)

This line carries the unofficial 26.3 port ([PORTING-26.3.md](PORTING-26.3.md)) to Minecraft 26.4.1, with the same content
and behaviour. It is not endorsed by Alexthe666 or GizmoTheMoonPig. Rats is © Alexthe666 and contributors, licensed under
the GNU LGPL v3 (`LICENSE`); the changes here are LGPL v3 too. Like the 26.3 port, it was written with AI.

Checked on 2026-12-23 against MC 26.4.1, NeoForge 26.4.1.5-beta, ModDevGradle 2.0.151, Gradle 9.2.1 and JDK 25. Plain 26.4
was not tested, so the jar asks for 26.4.1.

| | |
|---|---|
| Base | the 26.3 port, 9.0.0-unofficial.1 |
| Jar | `build/libs/Rats-26.4.1-9.0.0-unofficial.2.jar` (`./gradlew build`) |
| Dependency | Citadel `com.github.alexthe666:citadelneoforge:26.4.1-1.0.0-zp5.1`, from the `zp5/26.4` branch of the Citadel-NeoForge fork, bundled in the jar. Build and `publishToMavenLocal` it first |

## What 26.4 changed that matters here

- **Dispenser behaviours are data.** `DispenserBlock.registerBehavior` is gone. The mod registers six behaviour types
  (`RatsDispenserRegistry`), lists them in `data/rats/dispense_behavior/`, and gives the items the `dispense_behavior`
  component.
- **`IItemExtension.getEquipmentSlot` is gone.** The party hat and the Ratlantean Automaton head use the `equippable`
  component to go on the head.
- **Ratlantis.** Noise settings have no `default_block`: a plain stone rule ends the dimension's material rule instead.
  `minecraft:interpolated` became `minecraft:upscale`. The dimension type sets `has_sky_occluder`, to keep the dark disc
  below the horizon that 26.3 always drew.
- **Client registration.** Renderers, screens, particles and item model types are registered through deferred registers
  (`RatsClient`, `RatsClientRegistries`).
- **Post effects.** The Synesthesia shader uses the `minecraft:core/screentriangle` vertex shader.
- **Tags.** `freeze_immune_entity_types` is now `immune_to_freezing`. A reference to a missing tag stops the server from
  loading.
- **Smaller API changes:** `GameRule` argument types, `BlockSetType` and `WoodType` without names, `openMenu` with
  `writeClientSideData`, fluid checks by `Fluid`, a nullable `LookControl.getWantedPosition`, and pack formats (data 129,
  resources 104).

## Removed or behaviour-changed

Nothing was removed or stubbed out.

| What | Why | Effect |
|---|---|---|
| Party hat and Ratlantean Automaton head in a dispenser | They need the `equippable` component now | The dispenser puts them on the player or mob in front of it. The 26.3 port registered this too, but it always failed |
| Gilded rat flute | Its repair tag `rats:repairs/gilded_rat_flute` did not exist, which 26.4 refuses to load | The tag exists, with tangled rat tails as the comment in the code asks, so the flute can be repaired with them |
| Mob filter screen | Drawing a preview mob that has no entity id crashes the game, in 26.3 as well | Preview mobs get an id of their own, so opening the filter no longer crashes |

## Checks

- `./gradlew build` passes.
- `./gradlew runGameTestServer`: all 18 tests pass. New in this version (`RatsPortGameTests`): taming with cheese, orders,
  gathering into a chest, the rat's inventory menu, orders and inventory after a save and reload, the Rat Crafting Table
  menu, spawn eggs, every dispenser behaviour, and that every structure file loads with blocks in it.
- Dedicated server with Rats and Citadel, in new worlds with Ratlantis on and off: no errors from either mod.
  - Ratlantis has stone, bedrock and sea level 63. The Dutchrat's ship and the Baron's runway are found and built, and all
    nine Ratlantis features place.
  - Pet shops and garbage heaps generate in villages.
  - The mod's entities can be summoned and tick. Every loot table rolls; the three ores were mined with a pickaxe.
  - A tamed rat is the same after a server restart.
- A 26.3 world with three tamed rats opens in 26.4.1, and the rats keep their orders, items, colour and health.
- `./gradlew runPortShots` in a client: the entities, every block and item, the mod's screens, party hats, the plague
  hearts, the Synesthesia shader and Ratlantis, looked at as screenshots.

Not checked: the creative combined upgrade's screen (it shares the whitelist upgrade's, which was seen), how the plague shot, the laser and automaton beams and the Rattling Gun's bullets look in flight, boss fights,
portal travel, a server with several players, and Citadel's own book screens and player effects.

Known and the same in 26.3: the Ratlantean Automaton head has no inventory icon, and the Ratlantis portal item's icon can be
blank.

