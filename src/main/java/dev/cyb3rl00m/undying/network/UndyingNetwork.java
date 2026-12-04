package dev.cyb3rl00m.undying.network;

import dev.cyb3rl00m.undying.UndyingOne;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class UndyingNetwork {
    private static final String VERSION = "2";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(UndyingOne.MODID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private UndyingNetwork() {
    }

    public static void register() {
        int id = 0;
        CHANNEL.messageBuilder(SyncFormPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncFormPacket::encode)
                .decoder(SyncFormPacket::decode)
                .consumerMainThread(SyncFormPacket::handle)
                .add();
        CHANNEL.messageBuilder(SkeletonShootPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SkeletonShootPacket::encode)
                .decoder(SkeletonShootPacket::decode)
                .consumerMainThread(SkeletonShootPacket::handle)
                .add();
        CHANNEL.messageBuilder(AstralProjectPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(AstralProjectPacket::encode)
                .decoder(AstralProjectPacket::decode)
                .consumerMainThread(AstralProjectPacket::handle)
                .add();
    }

    /** Sends this player's form to the player and everyone tracking them. */
    public static void syncToAll(ServerPlayer player) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), SyncFormPacket.of(player));
    }

    public static void syncTo(ServerPlayer receiver, ServerPlayer about) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> receiver), SyncFormPacket.of(about));
    }
}
