package dev.cyb3rl00m.undying.api;

import dev.cyb3rl00m.undying.data.UndyingData;
import net.minecraft.world.entity.player.Player;

/**
 * Public, stable entry points for other mods. Works on both logical sides
 * (the client copy is kept in sync by the server).
 *
 * Mods that do not want a compile dependency can read the persistent-data flag instead:
 * {@code player.getPersistentData().getBoolean(UndyingApi.RPG_SUSPENDED_KEY)}.
 */
public final class UndyingApi {
    /** True on server and client while RPG progression must be suspended for this player. */
    public static final String RPG_SUSPENDED_KEY = "the_undying_one:rpgstats_suspended";

    private UndyingApi() {
    }

    public static Form getForm(Player player) {
        return UndyingData.get(player).map(UndyingData::form).orElse(Form.NORMAL);
    }

    public static boolean isUndead(Player player) {
        return getForm(player).isUndead();
    }

    public static boolean isCursed(Player player) {
        return UndyingData.get(player).map(UndyingData::isCursed).orElse(false);
    }

    public static boolean isRpgSuspended(Player player) {
        return player.getPersistentData().getBoolean(RPG_SUSPENDED_KEY);
    }
}
