package com.bromax.exofall.network;

import com.bromax.exofall.Exofall;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;
import java.util.function.Supplier;

public final class ExofallNetwork {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(Exofall.id("main"),
            () -> VERSION, VERSION::equals, VERSION::equals);

    public static void register() {
        CHANNEL.registerMessage(0, CinematicPayload.class, CinematicPayload::encode, CinematicPayload::decode,
                ExofallNetwork::handleCinematic, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    private static void handleCinematic(CinematicPayload payload, Supplier<NetworkEvent.Context> ctx) {
        // The handler body only runs on the client, so the client class is never loaded on a server.
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.bromax.exofall.client.BossCinematic.start(payload)));
        ctx.get().setPacketHandled(true);
    }

    public static void sendToPlayer(ServerPlayer player, Object msg) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), msg);
    }

    private ExofallNetwork() {}
}
