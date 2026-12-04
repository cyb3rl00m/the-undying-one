package dev.cyb3rl00m.undying.network;

import dev.cyb3rl00m.undying.astral.AstralProjection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server: the astral projection key was pressed. The server checks everything itself. */
public record AstralProjectPacket() {

    public void encode(FriendlyByteBuf buf) {
    }

    public static AstralProjectPacket decode(FriendlyByteBuf buf) {
        return new AstralProjectPacket();
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        if (sender != null) {
            AstralProjection.tryProject(sender);
        }
    }
}
