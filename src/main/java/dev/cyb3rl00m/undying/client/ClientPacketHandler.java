package dev.cyb3rl00m.undying.client;

import dev.cyb3rl00m.undying.api.Form;
import dev.cyb3rl00m.undying.api.FormChangedEvent;
import dev.cyb3rl00m.undying.api.UndyingApi;
import dev.cyb3rl00m.undying.data.UndyingData;
import dev.cyb3rl00m.undying.network.SyncFormPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;

/** Applies server form updates to the client copy of a player. Client only. */
public final class ClientPacketHandler {
    private ClientPacketHandler() {
    }

    public static void applySync(SyncFormPacket msg) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Entity entity = mc.level.getEntity(msg.entityId());
        if (!(entity instanceof Player player)) {
            return;
        }
        UndyingData.get(player).ifPresent(data -> {
            Form previous = data.form();
            data.setForm(msg.form());
            data.setCursed(data.isCursed() || msg.form().isUndead());
            data.setPhasing(msg.phasing());
            data.setPossessed(msg.possessed().isEmpty() ? null : ResourceLocation.tryParse(msg.possessed()));
            player.getPersistentData().putBoolean(UndyingApi.RPG_SUSPENDED_KEY, msg.rpgSuspended());
            if (previous != msg.form()) {
                MinecraftForge.EVENT_BUS.post(new FormChangedEvent(player, previous, msg.form()));
            }
        });
    }
}
