package dev.cyb3rl00m.undying.network;

import dev.cyb3rl00m.undying.undead.SkeletonAbilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server request to fire the skeleton arrow. The server checks form and cooldown itself. */
public record SkeletonShootPacket() {

    public void encode(FriendlyByteBuf buf) {
    }

    public static SkeletonShootPacket decode(FriendlyByteBuf buf) {
        return new SkeletonShootPacket();
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        if (sender != null) {
            SkeletonAbilities.tryShoot(sender);
        }
    }
}
