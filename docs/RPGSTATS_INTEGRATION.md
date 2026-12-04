# RPGStats ↔ The Undying One integration

This change goes into **RPGStats**. It makes RPGStats pause itself while the player is undead. It is fully optional:

* RPGStats still loads and works without The Undying One.
* The Undying One still loads and works without RPGStats.
* Neither mod needs the other at compile time.

## The contract

The Undying One keeps one boolean on every player, on both the server and the client:

```java
player.getPersistentData().getBoolean("the_undying_one:rpgstats_suspended")
```

* `true` means the player is a Ghost, Zombie or Skeleton, and RPGStats must be suspended.
* `false` (or missing) means the player is alive, or The Undying One is not installed. Run RPGStats as normal.

Only The Undying One writes this flag. RPGStats only reads it, and never stores or changes its own data because of it.

## Add one helper to RPGStats

```java
package <your.rpgstats.package>.compat;

import net.minecraft.world.entity.player.Player;

/** Optional integration with The Undying One. No compile dependency, no reflection. */
public final class UndyingCompat {
    private static final String KEY = "the_undying_one:rpgstats_suspended";

    private UndyingCompat() {}

    public static boolean isSuspended(Player player) {
        return player != null && player.getPersistentData().getBoolean(KEY);
    }
}
```

## Guard these places

| Where in RPGStats | Add |
|---|---|
| Every place that awards KP (XP gained, kills, mining) | `if (UndyingCompat.isSuspended(player)) return;` |
| RPG level-up / progression | same early return |
| Server handler for the "allocate stat point" packet | `if (UndyingCompat.isSuspended(player)) return;` (reject it, change nothing) |
| Code that applies the stat attribute modifiers | if suspended, **remove** the RPGStats modifiers (keep the stat levels as they are); if not suspended, apply them as usual. Run this check whenever modifiers are refreshed, and at least once a second, so they come back after the Refleshing Apple |
| Mana bonus (Iron's Spells) | same as attribute modifiers |
| HUD overlay `render(...)` | `if (UndyingCompat.isSuspended(mc.player)) return;` |
| Key handler for the character menu (K) | `if (UndyingCompat.isSuspended(mc.player)) return;` |
| Character screen `init()` | `if (UndyingCompat.isSuspended(minecraft.player)) { onClose(); return; }` |

Nothing else changes. The levels, KP, stat points and the five stats stay exactly as they were saved, and everything resumes as soon as the flag goes back to `false`.

## Until the hook is in place

The Undying One already does what it can from its own side, without touching RPGStats data:

* It cancels attribute modifiers whose name contains `rpgstats`. If your modifier names differ, add a token to `rpgStatsModifierTokens` in `the_undying_one-common.toml`.
* It hides GUI overlays registered under the `rpgstats` mod id.
* It swallows presses of key bindings named or categorised with `rpgstats`.
* It blocks screens whose class name contains `rpgstats`.

What it **cannot** do from outside is stop KP rewards, level progression and stat allocation. Those need the guards above.

## Building the compat version

Following the project rules:

1. Keep a backup of the original `RPGStats` jar. Don't overwrite it.
2. Add the helper and the guards above. Change nothing else, and don't touch save data.
3. Build the result as `dist/RPGStats-1.0.1-forge-1.20.1-undying-compat.jar`.
