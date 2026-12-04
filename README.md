# The Undying One

A Minecraft Forge 1.20.1 mod. **Mod ID:** `the_undying_one`

When you die, a permanent curse takes hold. You come back as a Ghost. As a Ghost, you can possess a Zombie or a Skeleton. A crafted **Refleshing Apple** gives a possessed body its living flesh back, until your next death.

```
 Normal Living ──die──▶ Ghost ──right-click Zombie──▶ Zombie ──eat Refleshing Apple──▶ Normal Living
       ▲                  │ ──right-click Skeleton─▶ Skeleton ─eat Refleshing Apple─┘
       └──────────── any death, in any form, makes you a Ghost again ◀───────────────┘
```

---

## Compatibility

| | |
|---|---|
| Minecraft | 1.20.1 |
| Loader | Forge 47.x (built against 47.3.0) |
| Runtime Java | 17 (what Forge 1.20.1 ships with; Java 21 also works for running Gradle) |
| Sides | Required on **both** client and server (single player and multiplayer) |
| Ice and Fire | Optional. Any 1.20.1 version that has `textures/models/ghost/ghost_*.png` (2.1.x) |
| RPGStats | Optional. See *RPGStats* below |

## Installation

1. Build the jar (see *Building*). This gives you `dist/TheUndyingOne-1.0.0-forge-1.20.1.jar`.
2. Copy it into your `mods` folder, next to Ice and Fire, Citadel and RPGStats.
3. On a server, put the same jar in the server's `mods` folder too.

Nothing else in your mods folder changes. The mod does not replace Ice and Fire or RPGStats, and it does not modify them.

## Building

You need a JDK (17 or 21) and internet access. The first build downloads Forge, Minecraft, the mappings and, if needed, a Java 17 toolchain.

```bash
cd TheUndyingOne
./gradlew clean build
```

The release jar is copied to **`dist/TheUndyingOne-1.0.0-forge-1.20.1.jar`**. It is the reobfuscated runtime jar, not a source jar or dev jar.

`./gradlew runClient` starts a development client. To test the optional mods there, copy their jars into `run/mods`: Ice and Fire needs Citadel, and RPGStats needs whatever it depends on.

---

## The curse

* The curse is stored in a Forge player capability, saved in the player's NBT. It is **not** a potion effect, so milk, potions, totems, armor, logging out, restarting the server, changing dimension and dying never remove it.
* Your first death activates the curse. From then on, **every** death brings you back as a Ghost, whatever form you died in.
* Only the Refleshing Apple gives you a body back, and only while you are a Zombie or a Skeleton. Even then the curse stays: you just wear living flesh until the next death.
* The server decides every transformation. Clients never send a form, so a modified client cannot change its own form, its health, its collision or its progression.
* The action-bar messages ("You have returned as a Ghost...", "You have possessed a Zombie.", "You have possessed a Skeleton.", "Your flesh has been restored.") are sent only after the server has applied the change.

## Ghost

**Looks like the Ice and Fire ghost.** Other players see the ghost model in place of your skin: hooded robe, bone mask, moving jaw, bony arms reaching forward. It also has Ice and Fire's idle sway, floating bob, forward lean while moving, and the "arms over the head" lunge when you attack.

* **With Ice and Fire installed**, the ghost texture is read from Ice and Fire's own jar while the game runs. Nothing from Ice and Fire is copied into this mod. Pick green, white or blue with `ghostColor`.
* **Without Ice and Fire**, a built-in original texture is used. It has the same layout, so the model looks the same.
* **At night** the ghost uses Ice and Fire's glowing, pulsing spectral blending. **By day** it is a steady, fainter translucent ghost.
* **No armor and no player skin** are drawn over the ghost. Held items are drawn in its hands.
* **In first person** your arms become ghostly sleeves with bony hands. Using items works as normal.

**Ghost sight.** Your screen gets a subtle spectral filter: colours drained toward a cold green, a faint breathing haze, and a dark vignette. It fades in over one second when you become a Ghost, and fades out when you possess a body or eat the apple. It is a client-side post-processing pass: it runs after the world is drawn and before the HUD, so HUD, menus and inventories are untouched. It doesn't change world lighting, and other players don't see it. Faint drifting wisps float around you, which you can switch off with `ghostWisps`. If Oculus is installed, or the shader cannot load, a light vignette overlay is used instead.

**Flight.** Creative-style flight (double-tap jump), with no Elytra, no rockets and no game-mode change. It works on dedicated servers. You take no fall damage.

**Phasing.** At night, while flying, you pass through walls, floors and ceilings. By day, block collision is back, but you can still fly.

* Night is day-time `13000` to `23000` by default (`nightStartTick` / `nightEndTick`). The Nether and End have no day cycle, so they count as night, like Ice and Fire ghosts. Change this with `phaseInTimelessDimensions`.
* The server decides when phasing is allowed and tells the client. Vanilla's own movement checks still run on the server: a client that tries to no-clip without permission gets pulled back.
* If dawn finds you inside blocks, you get a countdown (`dawnGraceSeconds`, 10 s by default) to get out. After that, you are moved to the nearest free space. If no free space is found, you keep phasing until one is, so you can never be trapped.
* While phasing, you cannot cross the world border, go below the bottom of the world, or rise above the Nether roof.

**Health.** 6 HP (3 hearts) by default (`ghost.maxHealth`). Health is never refilled each tick.

**Everything else works as normal.** You can mine, build, open chests, craft, pick up and drop items, use tools and weapons, and trade with villagers.

## Zombie (possessed)

As a Ghost, right-click a Zombie to possess it. Husks, Drowned and Zombie Villagers count too. The mob itself is not harmed.

* You get the vanilla Zombie model and texture, armor on the zombie body, and zombie arms held out when your hands are empty.
* 20 HP (`zombie.maxHealth`). Melee hits do **+2** damage (a vanilla zombie hits for 3, a player for 1).
* You burn in direct sunlight. A helmet protects you and slowly wears out, just like a zombie's.
* Undead potion rules: Instant Health harms you, Instant Damage heals you, and Poison and Regeneration have no effect. Smite does extra damage to you, and the Wither ignores you.

## Skeleton (possessed)

As a Ghost, right-click a Skeleton (or a Stray) to possess it.

* You get the vanilla Skeleton model, texture and armor. Held items sit correctly on the thin arms.
* 20 HP (`skeleton.maxHealth`). Sun weakness, helmet protection and undead potion rules work the same as for Zombies.
* **Ranged attack:** right-click air with an **empty main hand** to shoot an arrow. The server checks your form and the cooldown (`arrowCooldownTicks`, default 30 = 1.5 s). Damage is set with `arrowDamage` (default 2.0). These arrows cannot be picked up, so they cannot be farmed. Bows work as normal too.

## Refleshing Apple

Recipe (shaped, crafting table):

| | | |
|---|---|---|
| Gold Ingot | Raw Porkchop | Gold Ingot |
| Raw Porkchop | Apple | Raw Porkchop |
| Gold Ingot | Raw Porkchop | Gold Ingot |

* **As a Zombie or Skeleton:** eating it brings back your living body. Your normal appearance, attributes, abilities and RPGStats all return, and you are healed to your full normal maximum health.
* **As a Ghost:** you cannot eat it. A Ghost has no flesh to restore.
* **When alive:** it is just very good food (6 hunger, 1.2 saturation). It never lifts the curse.
* Eating is decided by the server when you finish eating. One apple restores you once.
* Turn the recipe off with `recipeEnabled`. To change the ingredients, use a datapack that overrides `data/the_undying_one/recipes/refleshing_apple.json`.

## RPGStats

**Rule:** RPGStats is suspended while you are a Ghost, Zombie or Skeleton. Its data is never read, changed, reset or deleted.

I could not see the RPGStats source when building this mod, so it uses only public, documented mechanisms, and no reflection.

| Requirement | How it is met | Status |
|---|---|---|
| Stat bonuses inactive while undead | Every attribute modifier whose **name** contains `rpgstats` / `rpg_stats` / `rpg stats` (configurable) is cancelled by an exactly opposite modifier from this mod. The RPGStats modifiers stay where they are. The counter-modifiers are removed when you become alive again. | Works if RPGStats names its modifiers that way |
| Undead health is the form's value | Max health is pinned to 6 / 20 / 20, whatever the RPGStats bonuses are | Works |
| HUD hidden | GUI overlays registered under the `rpgstats` namespace are not drawn | Works if RPGStats uses Forge's overlay registration |
| K does not open the menu | Presses of key bindings with `rpgstats` in their name or category are swallowed, and screens whose class name contains `rpgstats` are blocked | Heuristic |
| No KP rewards, no level progress, no stat allocation | **Needs a small check inside RPGStats**: see [`docs/RPGSTATS_INTEGRATION.md`](docs/RPGSTATS_INTEGRATION.md) | **Not done yet**: needs the RPGStats source |
| All data kept, everything back after the apple | Nothing of RPGStats is ever written. All counter-modifiers are removed when you return to Normal Living | Works |

The mod exposes one flag that RPGStats can check, with no compile dependency:

```java
player.getPersistentData().getBoolean("the_undying_one:rpgstats_suspended")
```

It is set on the server and copied to the client.

Switch the whole integration off with `enableRpgStatsIntegration`. The client heuristics are under `[rpgstats]` in the client config.

## Configuration

* `config/the_undying_one-common.toml` holds the gameplay settings, read by the server: Ghost, Zombie, Skeleton, apple recipe, RPGStats, and debug logging.
* `config/the_undying_one-client.toml` holds the visual settings: ghost texture and colour, fallback model, ghost sight mode and strength, wisps, and the RPGStats client heuristics.

`enableTransformations = false` stops *new* transformations (death into Ghost, possession). It never removes an existing curse or form. No setting can cure a player.

## Commands (operators only, permission level 2)

* `/undying info <player>`: shows whether the player is cursed, their form and their phasing state.
* `/undying form <players> <normal|ghost|zombie|skeleton>`: sets a form, for testing.

## For other mods

* `dev.cyb3rl00m.undying.api.UndyingApi`: `getForm`, `isUndead`, `isCursed`, `isRpgSuspended`.
* `dev.cyb3rl00m.undying.api.FormChangedEvent`: posted on `MinecraftForge.EVENT_BUS` on the server after a change, and on the client when the sync packet arrives.

## Known limitations

* **Not compiled or played yet.** The workspace this was written in could not download Forge or Minecraft, so `./gradlew build` was not run there. Every source file passes a Java syntax check, and every JSON file is valid. Every Forge and Minecraft method the mod calls was checked against the Forge 1.20.1 source and Mojang-mapped 1.20.1 code. Any error the first build reports should be small. The included GitHub Actions workflow (`.github/workflows/build.yml`) builds the jar on every push.
* KP, level progression and stat allocation suspension need the hook described in `docs/RPGSTATS_INTEGRATION.md`.
* Phasing works only while flying. Walking without flying would make you sink through the floor.
* The ghost's shadow on the ground is still drawn by vanilla's shadow pass.
* The ghost-sight shader is a vanilla post-processing pass. With Oculus installed, the overlay fallback is used automatically.
* Ghost form itself does not follow undead potion rules. In the spec, only the Zombie and Skeleton bodies do.

## Credits and license

* The ghost model geometry and animation constants are adapted from **Ice and Fire** by Alexthe666 et al. (LGPL-3.0). Ice and Fire's textures are only *referenced* at runtime from the installed mod, never redistributed.
* This mod is licensed under LGPL-3.0-or-later (see `LICENSE`). All textures shipped in this mod are original.
