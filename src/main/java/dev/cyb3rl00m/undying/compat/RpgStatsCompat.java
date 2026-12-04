package dev.cyb3rl00m.undying.compat;

import dev.cyb3rl00m.undying.UndyingConfig;
import dev.cyb3rl00m.undying.api.Form;
import dev.cyb3rl00m.undying.api.UndyingApi;
import net.minecraft.server.level.ServerPlayer;

/**
 * Server side of the RPGStats suspension contract. RPGStats data is never read or written here.
 *
 * 1. A boolean flag in the player's persistent data (mirrored to the client by the sync packet) that
 *    RPGStats checks before awarding KP, levelling, allocating stats, applying bonuses, drawing its HUD
 *    and opening its menu. See docs/RPGSTATS_INTEGRATION.md.
 * 2. Independently of RPGStats, FormAttributes cancels out its attribute modifiers while undead.
 */
public final class RpgStatsCompat {
    private RpgStatsCompat() {
    }

    public static void updateFlag(ServerPlayer player, Form form) {
        boolean suspended = form.isUndead() && UndyingConfig.get(UndyingConfig.COMMON.enableRpgStatsIntegration, true);
        if (player.getPersistentData().getBoolean(UndyingApi.RPG_SUSPENDED_KEY) != suspended) {
            player.getPersistentData().putBoolean(UndyingApi.RPG_SUSPENDED_KEY, suspended);
        }
    }
}
