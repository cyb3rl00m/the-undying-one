package dev.cyb3rl00m.undying.network;

import dev.cyb3rl00m.undying.api.Form;
import dev.cyb3rl00m.undying.api.UndyingApi;
import dev.cyb3rl00m.undying.client.ClientPacketHandler;
import dev.cyb3rl00m.undying.data.UndyingData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> client only. The client never sends its own form. */
public record SyncFormPacket(int entityId, Form form, boolean phasing, boolean rpgSuspended, String possessed) {

    public static SyncFormPacket of(Player player) {
        UndyingData data = UndyingData.get(player).orElse(null);
        Form form = data == null ? Form.NORMAL : data.form();
        boolean phasing = data != null && data.isPhasing();
        String possessed = data == null || data.possessed() == null ? "" : data.possessed().toString();
        return new SyncFormPacket(player.getId(), form, phasing,
                player.getPersistentData().getBoolean(UndyingApi.RPG_SUSPENDED_KEY), possessed);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeEnum(form);
        buf.writeBoolean(phasing);
        buf.writeBoolean(rpgSuspended);
        buf.writeUtf(possessed);
    }

    public static SyncFormPacket decode(FriendlyByteBuf buf) {
        return new SyncFormPacket(buf.readVarInt(), buf.readEnum(Form.class), buf.readBoolean(), buf.readBoolean(), buf.readUtf());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.applySync(this));
    }
}
